package tr.saglikdostum

import android.app.Application
import android.media.*
import android.net.Uri
import android.os.*
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import java.util.concurrent.Executors
import java.util.concurrent.CancellationException

class Session(private val app:Application):AndroidViewModel(app) {
    private val prefs=app.getSharedPreferences("options",0)
    private val ui=Handler(Looper.getMainLooper())
    private val audio=app.getSystemService(AudioManager::class.java)
    private val focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(Output.attributes).setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener({ if(it<0) stop() },ui).build()
    private val out=Output()
    private val history=ArrayDeque<Pair<String,String>>()
    private var last=""
    // Keep only the previous reply in RAM. A replay never sends another model request.
    private val previousPcm=mutableListOf<ShortArray>()
    private fun clearPcm() {
        previousPcm.forEach { it.fill(0) }
        previousPcm.clear()
    }
    @Volatile private var id=0L
    private var working by mutableStateOf(false)
    var mode by mutableStateOf(Mode.READY)
    var replay by mutableStateOf(false)
    var hasModel by mutableStateOf(Model.MED.installed(app) && Model.SPEECH.installed(app))
    var dfki by mutableStateOf(Model.DFKI.installed(app))
    var setup by mutableStateOf(!hasModel || !prefs.getBoolean("done",false))
    var notice by mutableStateOf("")
    var progress by mutableIntStateOf(-1)
    var speed by mutableIntStateOf(prefs.getInt("speed",90))
    var pause by mutableIntStateOf(prefs.getInt("pause",2500))
    var limit by mutableIntStateOf(prefs.getInt("limit",3))
    var low by mutableStateOf(prefs.getBoolean("low",false))
    var latency by mutableLongStateOf(0)
    val active get()=working
    fun save() {
        prefs.edit().putInt("speed",speed).putInt("pause",pause).putInt("limit",limit)
            .putBoolean("low",low).putBoolean("done",hasModel).apply()
        executor.execute { clearPcm() }
        setup=false; notice="";mode=Mode.READY
    }
    fun openSetup() { stop(); setup=true;notice="" }
    fun forget() {
        stop();replay=false
        executor.execute { last="";clearPcm();history.clear() }
    }
    fun leave() {
        forget()
        executor.execute { runCatching { Llm.close() };runCatching { Voice.close() } }
    }
    fun stop() {
        id++
        if(working) {
            working=false
            out.stop()
            runCatching { Hearing.cancel() }
            runCatching { Llm.cancel() }
            audio.abandonAudioFocusRequest(focus)
        }
        mode=Mode.READY
        if(progress<0) notice=""
    }
    fun install(type:Model,uri:Uri) {
        if(progress>=0) return
        stop()
        notice="Dosya doğrulanıyor"; progress=0
        executor.execute {
            try {
                if(type==Model.MED) {
                    if(!Model.SPEECH.installed(app)) Model.SPEECH.import(app,null) {}
                    runCatching { Llm.close() }
                } else runCatching { Voice.close() }
                type.import(app,uri) { n->ui.post { progress=n } }
                ui.post {
                    hasModel=Model.MED.installed(app) && Model.SPEECH.installed(app)
                    dfki=Model.DFKI.installed(app)
                    notice=if(type==Model.MED) "Model doğrulandı." else "Erkek sesi yüklendi. Sesi deneyin."
                    progress=-1
                }
            } catch(e:Exception) {
                val msg=if(e is IllegalArgumentException && e.message?.length in 5..150) e.message else null
                ui.post { notice=msg ?: "Dosya okunamadı. Boş alanı kontrol edip yerel dosyayı yeniden seçin.";progress=-1 }
            }
        }
    }
    fun basicVoice() {
        stop()
        executor.execute {
            runCatching { Voice.close() }
            Model.DFKI.path(app).delete()
            ui.post { dfki=Model.DFKI.installed(app);notice=if(dfki)"Ses kaldırılamadı." else "Hazır ses seçildi." }
        }
    }
    fun louder() {
        val max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC,maxOf(1,max/3),AudioManager.FLAG_SHOW_UI) }
        mode=Mode.READY
    }
    fun begin(test:Boolean=false,again:Boolean=false) {
        if(working || progress>=0) return
        if(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==0) {
            mode=Mode.QUIET;notice="Medya sesini açın.";return
        }
        if(audio.mode!=AudioManager.MODE_NORMAL ||
            audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            notice="Ses şu anda kullanımda. Daha sonra tekrar deneyin.";mode=Mode.RETRY;return
        }
        val turn=++id
        working=true
        mode=if(test || again) Mode.PLAY else Mode.WAIT
        notice=if(test) "Ses deneniyor…" else ""
        val ratio=speed/100f
        val delayMs=pause
        val sentences=limit
        val threads=if(low) 2 else 4
        fun valid()=turn==id
        fun checkTurn() { if(!valid()) throw CancellationException() }
        fun update(action:()->Unit) { ui.post { if(valid()) action() } }
        fun say(text:String,remember:Boolean=false) {
            val parts=text.split(Regex("(?<=[.!?])\\s+"))
            for((n,part) in parts.withIndex()) {
                checkTurn()
                val pcm=if(remember && n<previousPcm.size) previousPcm[n].copyOf()
                    else Voice.synth(app,part,ratio)
                try {
                    checkTurn()
                    update { mode=Mode.PLAY }
                    if(remember && n==previousPcm.size && previousPcm.sumOf { it.size } + pcm.size <= 22050*60)
                        previousPcm.add(pcm.copyOf())
                    out.play(pcm,::valid)
                } finally { pcm.fill(0) }
                if(n<parts.lastIndex) repeat(10) { checkTurn();Thread.sleep(50) }
            }
        }
        executor.execute {
            var failed=false
            try {
                checkTurn()
                when {
                    test -> say("Merhaba. Ben Sağlık Dostum. Sesimi rahat duyabiliyor musunuz?")
                    again -> say(last,true)
                    else -> {
                        // A brief cue before recording. Never feed the cue into the recognizer.
                        executorBeep()
                        Thread.sleep(180)
                        checkTurn()
                        Hearing.reset()
                        checkTurn()
                        val data=Hearing.listen(delayMs) { update { mode=Mode.RECORD } }
                        checkTurn()
                        val start=SystemClock.elapsedRealtime()
                        update { mode=Mode.THINK }
                        val question=try {
                            if(data.isEmpty()) "" else Hearing.transcribe(Model.SPEECH.path(app).path,data)
                        } finally { data.fill(0f) }
                        checkTurn()
                        val canned=Answers.intercept(question)
                        val answer=canned ?: run {
                            val timer=Runnable {
                                if(valid() && mode==Mode.THINK) executorBeep()
                            }
                            ui.postDelayed(timer,3500)
                            try {
                                check(Llm.load(Model.MED.path(app).path))
                                checkTurn()
                                val raw=Llm.generate(Answers.prompt(question,history,sentences),48+40*sentences,threads)
                                checkTurn()
                                check(raw.isNotBlank())
                                Answers.clean(raw,sentences)
                            } finally { ui.removeCallbacks(timer) }
                        }
                        checkTurn()
                        if(canned==null && answer!=Answers.uncertain) {
                            history.addLast(question to answer)
                            while(history.size>2) history.removeFirst()
                        }
                        val keep=answer!=Answers.retry && question.length<=650
                        if(keep) { clearPcm();last=answer }
                        val elapsed=SystemClock.elapsedRealtime()-start
                        update { latency=elapsed;if(keep) replay=true }
                        say(answer,keep)
                    }
                }
            } catch(_:CancellationException) {
                return@execute
            } catch(t:Throwable) {
                if(t !is Exception && t !is LinkageError && t !is OutOfMemoryError) throw t
                failed=true
                if(valid() && !test) runCatching { say("İşlemi tamamlayamadım. Lütfen tekrar deneyin.") }
            } finally {
                val usedNeural=test && runCatching { Voice.highQuality(app) }.getOrDefault(false)
                update {
                    working=false
                    audio.abandonAudioFocusRequest(focus)
                    mode=if(failed) Mode.RETRY else Mode.READY
                    notice=when {
                        failed -> "Ses veya model açılamadı. Ayarları kontrol edin."
                        test && dfki && !usedNeural -> "Ek ses açılamadı. Hazır ses kullanıldı."
                        test -> "Ses denemesi bitti."
                        else -> ""
                    }
                }
            }
        }
    }
    // A short earcon after a slow inference, never while the microphone is listening.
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
