package tr.saglikdostum

import android.app.Application
import android.media.*
import android.os.*
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import java.util.concurrent.Executors
import java.util.concurrent.CancellationException

class Session(private val app:Application,private val out:SpeechOutput):AndroidViewModel(app) {
    constructor(app:Application):this(app,Output())
    private val prefs=app.getSharedPreferences("options",0)
    private val ui=Handler(Looper.getMainLooper())
    private val audio=app.getSystemService(AudioManager::class.java)
    @Volatile private var focus:AudioFocusRequest?=null

    // Each recording and playback owns its request. Ignore callbacks from a previous turn.
    @Synchronized private fun acquireFocus(turn:Long):Boolean {
        if(turn!=id || audio.mode!=AudioManager.MODE_NORMAL) return false
        if(focus!=null) return true
        lateinit var request:AudioFocusRequest
        request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(Output.attributes).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({ change ->
                if(change<0 && turn==id && focus===request) stop()
            },ui).build()
        if(audio.requestAudioFocus(request)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        focus=request
        return true
    }
    @Synchronized private fun releaseFocus(turn:Long=id) {
        if(turn!=id) return
        val request=focus ?: return
        focus=null
        audio.abandonAudioFocusRequest(request)
    }
    private val history=ArrayDeque<Pair<String,String>>()
    private val store=Chats(java.io.File(app.noBackupFilesDir,"chats-v1"))
    private var thread=java.util.UUID.randomUUID().toString()
    var speaker by mutableStateOf(Speaker.entries.firstOrNull { it.name==prefs.getString("speaker","EGE") } ?: Speaker.EGE)
    var keep by mutableStateOf(prefs.getBoolean("keep",true))
    var stream by mutableStateOf("")
    var archive by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var saved by mutableStateOf(emptyList<Chat>())
    var prior by mutableStateOf(emptyList<Turn>())
    private var current:Turn?=null
    private var last=""

    fun openArchive() {
        stop()
        archive=true
        loading=true
        val request=id
        executor.execute {
            var error=false
            val rows=try { store.all { error=true } } catch(_:Exception) { error=true;emptyList() }
            ui.post {
                if(archive && request==id) {
                    saved=rows
                    loading=false
                    if(error) notice="Bazı sohbetler açılamadı."
                }
            }
        }
    }
    fun back() { archive=false;saved=emptyList();notice="";loading=false }
    fun restore(chat:Chat) {
        back()
        draft="";attachment=null
        thread=chat.id
        prior=chat.turns.dropLast(1)
        val recent=chat.turns.last()
        current=recent
        question=recent.question;answer=recent.answer;replay=true
        executor.execute {
            clearPcm();last=recent.answer;history.clear()
            chat.turns.takeLast(32).forEach { history.addLast(it.question to it.answer) }
        }
    }
    fun remove(chat:Chat?) {
        if(chat==null || chat.id==thread) forget()
        archive=true;loading=true
        executor.execute {
            val success=runCatching { if(chat==null) store.clear() else store.delete(chat.id) }.isSuccess
            ui.post {
                if(archive) {
                    openArchive()
                    if(!success) notice="Silinemedi. Lütfen tekrar deneyin."
                }
            }
        }
    }
    // Keep only the previous reply in RAM. A replay never sends another model request.
    private val previousPcm=mutableListOf<ShortArray>()
    private fun clearPcm() {
        previousPcm.forEach { it.fill(0) }
        previousPcm.clear()
    }
    @Volatile private var id=0L
    private var working by mutableStateOf(false)
    var mode by mutableStateOf(Mode.READY)
    var draft by mutableStateOf("")
    internal var microphone:Microphone=PhoneMicrophone
    private var dictation:Dictation?=null
    fun finishSpeaking() {
        if(!working || (mode!=Mode.RECORD && mode!=Mode.WAIT)) return
        val request=dictation ?: return
        request.finish(preview)
        mode=Mode.DECODE
        level=0f
    }
    var preview by mutableStateOf("")
    var previewFailed by mutableStateOf(false)
    var level by mutableFloatStateOf(0f)
    var question by mutableStateOf("")
    var answer by mutableStateOf("")
    var started by mutableLongStateOf(0L)
    var thinking by mutableStateOf(prefs.getBoolean("thinking",false))
        private set
    fun toggleThinking() {
        if(active) return
        thinking=!thinking
        prefs.edit().putBoolean("thinking",thinking).apply()
    }
    var autoRead by mutableStateOf(prefs.getBoolean("autoRead",true))
        private set
    fun toggleRead() {
        autoRead=!autoRead
        prefs.edit().putBoolean("autoRead",autoRead).apply()
        if(!autoRead && mode in listOf(Mode.PLAY,Mode.SYNTH)) stop()
    }
    internal var attachment by mutableStateOf<Attachment?>(null)
        private set
    var picking=false
    var reading by mutableStateOf(false)
        private set
    fun detach() {
        if(active) return
        attachment=null
        notice=""
    }
    fun allPages(enabled:Boolean) { if(!active) attachment=attachment?.pages(enabled) }
    fun drop(index:Int) {
        if(active) return
        val photos=attachment?.pictures.orEmpty().filterIndexed { i,_ -> i!=index }
        attachment=if(photos.isEmpty()) null else Attachment(photos.first(),pictures=photos)
    }
    fun photos(uris:List<android.net.Uri>) { attach(uris.firstOrNull(),more=uris.drop(1)) }
    fun attach(uri:android.net.Uri?,page:Int=0,camera:Boolean=false,more:List<android.net.Uri> = emptyList()) {
        picking=false
        if(uri==null) {
            if(camera) Attachments.capture(app).delete()
            return
        }
        val request=++id
        val old=attachment
        reading=true
        notice=""
        executor.execute {
            var error="Dosya açılamadı. Fotoğraf, şifresiz PDF, TXT, DOCX ya da XLSX seçin."
            val item=try {
                val first=Attachments.read(app,uri,page)
                when {
                    first.pdf!=null && old?.pdf==uri -> first.pages(old.allPages)
                    first.pdf!=null || first.picture==null -> first
                    else -> {
                        val photos=old?.takeIf { it.pdf==null }?.pictures.orEmpty()+first.picture
                        if(photos.size+more.size>4) throw AttachmentError("En fazla 4 fotoğraf ekleyebilirsiniz.")
                        val all=photos+more.map { checkNotNull(Attachments.read(app,it).picture) }
                        Attachment(all.first(),pictures=all)
                    }
                }
            }
                catch(e:AttachmentError) { error=e.reason;null }
                catch(_:Exception) { null }
                catch(_:OutOfMemoryError) { error="Bellek yetmedi. Daha küçük bir görsel seçin.";null }
                finally { if(camera) Attachments.capture(app).delete() }
            ui.post {
                if(request==id) {
                    reading=false
                    if(item!=null) attachment=item else notice=error
                }
            }
        }
    }
    fun send() {
        if(draft.length>6000 || active) return
        val input=draft.trim().ifEmpty { attachment?.suggestion ?: return }
        begin(typed=input)
    }
    var replay by mutableStateOf(false)
    var accepted by mutableStateOf(prefs.getBoolean("gemma20260401",false))
    var hasModel by mutableStateOf(Model.required.all { it.installed(app) })
    var setup by mutableStateOf(false)
    var notice by mutableStateOf("")
    var progress by mutableIntStateOf(-1)
    var speed by mutableIntStateOf(prefs.getInt("speed",90))
    var sendOnSilence by mutableStateOf(prefs.getBoolean("sendOnSilence",true))
    var pause by mutableIntStateOf(prefs.getInt("pause",2500))
    var window by mutableIntStateOf(if(prefs.getInt("window",8192)==16384) 16384 else 8192)
    var creativity by mutableFloatStateOf(prefs.getFloat("temperature",0.3f).coerceIn(0f,1.2f))
    var cores by mutableIntStateOf(prefs.getInt("cores",if(prefs.getBoolean("low",false)) 2 else 4).coerceIn(2,6))
    var length by mutableStateOf(ReplySize.entries.getOrNull(prefs.getInt("reply",1)) ?: ReplySize.NORMAL)
    var rate by mutableStateOf("")
    var step by mutableStateOf("")
    private val memory=Memory(java.io.File(app.noBackupFilesDir,"assistant-v1"))
    var note by mutableStateOf("")
    var memoryStatus by mutableStateOf("")
    var writingNote by mutableStateOf(false)
    init {
        executor.execute {
            try {
                val value=memory.load()
                ui.post { note=value }
            } catch(_:Exception) { ui.post { memoryStatus="Not açılamadı." } }
        }
    }
    fun saveNote(value:String) {
        if(writingNote || value.length>800) return
        writingNote=true
        executor.execute {
            val ok=runCatching { memory.save(value.trim()) }.isSuccess
            ui.post {
                if(ok) note=value.trim()
                memoryStatus=when { !ok -> "Not kaydedilemedi.";note.isEmpty() -> "Not silindi.";else -> "Not kaydedildi." }
                writingNote=false
            }
        }
    }
    val availableModels get()=ChatModel.entries.filter { it.available(app) }
    var chatModel by mutableStateOf(ChatModel.restore(prefs.getString("modelWithGemma3",null),availableModels))
        private set

    fun chooseModel(choice:ChatModel) {
        if(active || progress>=0 || chatModel==choice || !choice.available(app)) return
        chatModel=choice
        prefs.edit().putString("modelWithGemma3",choice.name).apply()
    }
    var latency by mutableLongStateOf(0)
    val active get()=working || reading
    fun save() {
        prefs.edit().putInt("speed",speed).putInt("pause",pause).putBoolean("sendOnSilence",sendOnSilence).putInt("window",window)
            .putInt("cores",cores).putInt("reply",length.ordinal).putFloat("temperature",creativity)
            .putString("speaker",speaker.name).putBoolean("keep",keep).putBoolean("done",hasModel).apply()
        executor.execute { clearPcm() }
        setup=false; notice="";mode=Mode.READY
    }
    fun openSetup() { stop(); setup=true;notice="" }
    fun forget() {
        stop();back();attachment=null;prior=emptyList();current=null;thread=java.util.UUID.randomUUID().toString();replay=false;question="";answer="";draft=""
        executor.execute { last="";clearPcm();history.clear() }
    }
    fun leave() {
        forget()
        executor.execute { runCatching { Llm.close() };runCatching { Voice.close() } }
    }
    fun stop() {
        id++
        dictation=null
        reading=false
        if(working) {
            working=false
            out.stop()
            runCatching { Hearing.cancel() }
            runCatching { Llm.cancel() }
            releaseFocus()
        }
        stream="";preview="";level=0f;step="";rate=""
        mode=Mode.READY
        if(progress<0 && hasModel) notice=""
    }
    init { if(accepted && !hasModel) prepare() }
    fun accept() {
        prefs.edit().putBoolean("gemma20260401",true).putBoolean("setupAccepted",true).apply()
        accepted=true
        prepare()
    }
    fun prepare() {
        if(!accepted || progress>=0 || hasModel) return
        notice="";progress=0
        executor.execute {
            try {
                val missing=Model.required.filterNot { it.installed(app) }
                val total=missing.sumOf { it.bytes }
                var done=0L
                for(model in missing) {
                    model.unpack(app) { percent ->
                        val n=((done*100+model.bytes*percent)/total).toInt().coerceAtMost(99)
                        ui.post { progress=n }
                    }
                    done+=model.bytes
                }
                check(Model.required.all { it.installed(app) })
                // Reclaim only the obsolete, app-private Beta 10 assets after verification.
                Model.removeReplacedFiles(app.filesDir)
                ui.post { hasModel=true;progress=-1;notice="" }
            } catch(e:Exception) {
                val msg=if(e is IllegalArgumentException) e.message else null
                ui.post { notice=msg ?: "Hazırlık tamamlanamadı. Boş alanı kontrol edip tekrar deneyin.";progress=-1 }
            }
        }
    }
    fun louder() {
        val max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC,maxOf(1,max/3),AudioManager.FLAG_SHOW_UI) }
        mode=Mode.READY
        if(!setup && replay && answer.isNotBlank()) begin(again=true)
    }
    fun begin(test:Boolean=false,again:Boolean=false,typed:String?=null) {
        if(!accepted || !hasModel || active || progress>=0) return
        val voiceInput=!again && !test && typed==null
        val audible=audio.getStreamVolume(AudioManager.STREAM_MUSIC)>0
        if(!audible && (test || again)) {
            mode=Mode.QUIET;notice="Medya sesini açın.";return
        }
        val turn=++id
        if(voiceInput && !acquireFocus(turn)) {
            notice="Mikrofon şu anda meşgul. Sorunuzu yazabilirsiniz."
            mode=Mode.RETRY;return
        }
        val read=autoRead || test || again
        val file=if(test || again) null else attachment
        val choice=chatModel
        val model=choice.resolve(file?.picture!=null)
        working=true
        started=SystemClock.elapsedRealtime()
        preview="";previewFailed=false;level=0f
        mode=when { test || again -> Mode.PLAY; voiceInput -> Mode.WAIT; else -> Mode.THINK }
        if(typed!=null) {
            question=typed;answer="";replay=false
        }
        notice=if(test) "Ses deneniyor…" else ""
        val think=thinking && choice.supportsThinking
        val selected=speaker
        val saveChat=keep
        val chatId=thread
        var saveError=false
        var fallback=false
        var muted=false
        var unavailable=false
        var readyToSpeak=false
        val ratio=speed/100f
        val delayMs=if(sendOnSilence) pause else null
        val recording=if(voiceInput) Dictation() else null
        dictation=recording
        val mic=microphone
        val responseSize=length
        val contextSize=window
        val temperature=creativity
        val requested=cores
        val preference=note
        if(!again && !test) { rate="";step="" }
        fun threads():Int {
            if(Build.VERSION.SDK_INT>=29 && app.getSystemService(PowerManager::class.java).currentThermalStatus>=PowerManager.THERMAL_STATUS_MODERATE) return 2
            return requested
        }
        fun valid()=turn==id
        fun checkTurn() { if(!valid()) throw CancellationException() }
        fun update(action:()->Unit) { ui.post { if(valid()) action() } }
        fun say(text:String,remember:Boolean=false) {
            checkTurn()
            update { mode=Mode.SYNTH }
            if(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==0) { muted=true;return }

            val parts=Answers.speech(text)
            for((n,part) in parts.withIndex()) {
                checkTurn()
                val pcm=if(remember && n<previousPcm.size) previousPcm[n].copyOf()
                    else out.synth(app,part,ratio,selected).also { fallback=fallback || out.fallbackUsed }
                try {
                    checkTurn()
                    // Do not reserve playback for the entire (sometimes long) model run.
                    // Recheck the volume and retry a brief conflict only once PCM is ready.
                    if(n==0) {
                        var attempts=0
                        while(!acquireFocus(turn)) {
                            checkTurn()
                            if(++attempts>=6) { unavailable=true;return }
                            Thread.sleep(200)
                        }
                        checkTurn()
                        if(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==0) { muted=true;return }
                    }
                    update { mode=Mode.PLAY }
                    if(remember && n==previousPcm.size && previousPcm.sumOf { it.size } + pcm.size <= 22050*60)
                        previousPcm.add(pcm.copyOf())
                    out.play(pcm,::valid)
                } finally { pcm.fill(0) }
                if(n<parts.lastIndex) repeat(6) { checkTurn();Thread.sleep(50) }
            }
        }
        executor.execute {
            var failed=false
            var reason:String?=null
            try {
                checkTurn()
                when {
                    test -> say("Merhaba, size nasıl yardımcı olabilirim?")
                    again -> say(last,true)
                    else -> {
                        val question=typed ?: run {
                            if(audible) { executorBeep();Thread.sleep(180) }
                            checkTurn()
                            val request=checkNotNull(recording)
                            val data=try {
                                mic.record(app,delayMs,request,::valid,
                                    { text -> update { if(mode==Mode.RECORD && !request.finished) preview=text } },
                                    { update { if(!request.finished) previewFailed=true } },
                                    { value -> update { if(!request.finished) level=value } },
                                    { update { if(mode==Mode.WAIT && !request.finished) mode=Mode.RECORD } })
                            } finally { releaseFocus(turn) }
                            try {
                                checkTurn()
                                update { mode=Mode.DECODE;level=0f;dictation=null }
                                request.question {
                                    if(data.isEmpty()) "" else Hearing.transcribe(Model.SPEECH.path(app).path,data)
                                }
                            } finally { data.fill(0f) }
                        }
                        checkTurn()
                        val start=SystemClock.elapsedRealtime()
                        val display=if(file==null) question else "[${file.label}]\n$question"
                        val canned=Answers.intercept(question,voiceInput)
                        if(typed==null && canned==Answers.retry) {
                            update { preview="";notice=Answers.retry;mode=Mode.RETRY }
                            if(read) say(Answers.retry)
                            return@execute
                        }
                        update {
                            current?.let { prior=prior+it }
                            current=null
                            this.question=display
                            answer="";preview="";replay=false;mode=Mode.THINK
                        }
                        val answer=canned ?: run {
                            check(Llm.load(model.path(app).path))
                            checkTurn()
                            val assistant=Assistant(app,choice,responseSize,contextSize,temperature,::threads,::checkTurn) { label ->
                                update { step=label }
                            }
                            var first=0L
                            var previous=0L
                            assistant.answer(question,file,history,preference,think) { text,tokens ->
                                checkTurn()
                                val now=SystemClock.elapsedRealtime()
                                if(first==0L || tokens==1) first=now
                                if(now-previous>=120 || tokens<=3) {
                                    previous=now
                                    val partial=Answers.partial(text)
                                    val speed=if(now>first && tokens>1)
                                        String.format(java.util.Locale.forLanguageTag("tr"),"%.1f token/sn",(tokens-1)*1000.0/(now-first)) else ""
                                    update { if(mode==Mode.THINK) { stream=partial;rate=speed } }
                                }
                            }
                        }
                        checkTurn()
                        if(canned==null) {
                            history.addLast(display to answer)
                            while(history.size>32) history.removeFirst()
                        }
                        val completed=Turn(System.currentTimeMillis(),display,answer)
                        if(saveChat) {
                            try { store.append(chatId,completed) } catch(_:Exception) { saveError=true }
                        }
                        clearPcm();last=answer
                        readyToSpeak=true
                        val elapsed=SystemClock.elapsedRealtime()-start
                        update {
                            current=completed;stream=""
                            if(file!=null) attachment=null
                            if(typed!=null) draft=""
                            latency=elapsed;this.answer=answer;replay=true
                            if(read) mode=Mode.SYNTH
                        }
                        if(read) say(answer,true)
                    }
                }
            } catch(_:CancellationException) {
                return@execute
            } catch(t:Throwable) {
                if(t !is Exception && t !is LinkageError && t !is OutOfMemoryError) throw t
                failed=true
                reason=when(t) {
                    is InputError -> t.reason
                    is AttachmentError -> t.reason
                    is OutOfMemoryError -> "Bellek yetmedi. 8K seçin ve diğer uygulamaları kapatın."
                    else -> null
                }
                if(valid() && read && !readyToSpeak && !test && !again) runCatching { say("İşlemi tamamlayamadım. Lütfen tekrar deneyin.") }
            } finally {
                update {
                    stream="";step="";working=false;dictation=null
                    releaseFocus()
                    preview="";level=0f
                    mode=when {
                        muted -> Mode.QUIET
                        failed || notice==Answers.retry -> Mode.RETRY
                        else -> Mode.READY
                    }
                    notice=when {
                        failed && answer.isNotBlank() && !test -> "Ses çalınamadı. Yanıtı ekrandan okuyabilirsiniz."
                        failed -> reason ?: "İşlem tamamlanamadı. Sorunuzu yazıp tekrar deneyin."
                        notice==Answers.retry -> Answers.retry
                        muted -> "Medya sesi kapalı. Dinlemek için sesi açın."
                        unavailable -> "Ses şu an meşgul. Biraz sonra tekrar deneyin."
                        saveError -> "Sohbet kaydedilemedi. Telefonda boş alanı kontrol edin."
                        fallback -> "Seçilen ses zamanında hazırlanamadı. Yedek ses kullanıldı."
                        test -> "Doğal ses denemesi bitti."
                        else -> ""
                    }
                }
            }
        }
    }
    // Signal microphone start only.
    private fun executorBeep() {
        runCatching {
            val tone=ToneGenerator(AudioManager.STREAM_MUSIC,35)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP,90)
            ui.postDelayed({tone.release()},180)
        }
    }
    override fun onCleared() { leave() }
    companion object {
        // All native contexts are process singletons. Never access them from competing workers.
        private val executor=Executors.newSingleThreadExecutor()
    }
}
