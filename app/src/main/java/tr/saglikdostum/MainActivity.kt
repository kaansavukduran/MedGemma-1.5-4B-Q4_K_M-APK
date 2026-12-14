package tr.saglikdostum

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val session by viewModels<Session>()
    private val noisy=object:BroadcastReceiver() {
        override fun onReceive(context:Context,intent:Intent) { session.stop() }
    }
    private fun permitted()=checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
    private var mic by mutableStateOf(false)
    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(this,noisy,IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),ContextCompat.RECEIVER_NOT_EXPORTED)
    }
    override fun onResume() {
        super.onResume()
        mic=permitted()
    }
    override fun onPause() {
        session.stop()
        super.onPause()
    }
    override fun onStop() {
        unregisterReceiver(noisy)
        if(!isChangingConfigurations && !session.picking) session.leave()
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle=SystemBarStyle.dark(0),navigationBarStyle=SystemBarStyle.dark(0))
        val s=session
        setContent {
            val permission=rememberLauncherForActivityResult(RequestPermission()) { ok->
                mic=ok
                s.notice=if(ok) "" else "Mikrofon izni yok. Sorunuzu yazabilirsiniz."
                if(ok && !s.setup) s.begin()
            }
            fun ask() { permission.launch(Manifest.permission.RECORD_AUDIO) }
            val busy=s.active || s.progress>=0
            DisposableEffect(busy) {
                if(busy) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }
            BackHandler(s.archive || s.active || (s.setup && s.hasModel && s.progress<0)) {
                if(s.archive) s.back() else if(s.active) s.stop() else s.save()
            }
            MaterialTheme(colorScheme=palette) {
                Surface(color=Ink,modifier=Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        if(!s.accepted || !s.hasModel || s.setup) {
                            Setup(s,mic,{ ask() },
                                { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) })
                        } else if(s.archive) Archive(s) else TalkScreen(s) {
                            if(permitted()) s.begin() else ask()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Copy(text:String,heading:Boolean=false,color:androidx.compose.ui.graphics.Color=if(heading) White else Muted) {
    Text(text,fontFamily=Noto,color=color,fontSize=if(heading) 21.sp else 17.sp,
        fontWeight=if(heading) FontWeight.Bold else FontWeight.Normal,lineHeight=if(heading) 29.sp else 25.sp)
}

@Composable
private fun Action(label:String,primary:Boolean=false,enabled:Boolean=true,onClick:()->Unit) {
    Button(onClick=onClick,enabled=enabled,shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        modifier=Modifier.fillMaxWidth().heightIn(min=60.dp),
        colors=ButtonDefaults.buttonColors(containerColor=if(primary) Orange else Panel,contentColor=White)) {
        Text(label,fontSize=18.sp,lineHeight=26.sp,fontWeight=FontWeight.Bold,fontFamily=Noto)
    }
}

@Composable
private fun Setup(s:Session,mic:Boolean,request:()->Unit,permissions:()->Unit) {
    val unlocked=s.progress<0 && !s.active
    var extra by remember { mutableStateOf(false) }
    val context=LocalContext.current
    var legal by rememberSaveable { mutableStateOf(false) }
    if(legal) {
        BackHandler { legal=false }
        val terms=remember {
            listOf("Notice.txt","licenses/gemma-terms.txt","licenses/gemma-policy.txt","licenses/qwen35.txt","licenses/dfki.txt","licenses/voice.txt","licenses/vosk.txt","licenses/seslen.txt")
                .joinToString("\n\n") { context.assets.open(it).bufferedReader().use { reader -> reader.readText() } }
        }
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Action("Geri dön") { legal=false }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                for(section in terms.chunked(3000)) Copy(section)
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=26.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Image(androidx.compose.ui.res.painterResource(R.drawable.icon),null,Modifier.size(58.dp))
            Text("Sağlık Dostum",fontFamily=Noto,fontWeight=FontWeight.Bold,color=White,fontSize=27.sp,lineHeight=35.sp)
        }
        Copy("Sorun, yazdırın, çevirtin veya belgelerinizi özetleyin. Her şey telefonda çalışır. Önemli bilgileri kontrol edin.")
        HorizontalDivider(color=Panel)
        if(!s.accepted) {
            Copy("İlk açılış",true)
            Copy("Yapay zekâ ve Türkçe sesler internetsiz çalışır. Sohbetler bu telefonda şifreli kaydedilir. Kaydı ayarlardan kapatabilirsiniz.")
            Copy("Gemma 3 4B genel amaçlı bir yapay zekâdır. Google Gemma koşulları ve 3.2 bölümündeki kullanım kısıtlamaları geçerlidir.")
            Action("Kabul et ve başla",true,onClick=s::accept)
            Action("Kullanım koşulları") { legal=true }
            return@Column
        }
        if(!s.hasModel) {
            if(s.progress>=0) {
                Copy("Hazırlanıyor · %${s.progress}",true)
                LinearProgressIndicator(progress={s.progress/100f},modifier=Modifier.fillMaxWidth())
                Copy("Biraz bekleyin. Bu işlem yalnızca ilk açılışta yapılır.")
            } else {
                Copy(s.notice,color=Accent)
                Action("Tekrar dene",true,onClick=s::prepare)
            }
            return@Column
        }
        if(s.notice.isNotBlank()) Box(Modifier.semantics { liveRegion=LiveRegionMode.Polite }) { Copy(s.notice,color=Accent) }
        if(!mic) {
            Copy("Sizi duyabilmem için mikrofon izni gerekiyor.")
            Action("Mikrofona izin ver",true,unlocked,request)
            Action("Telefon ayarlarını aç",onClick=permissions)
        }
        if(s.mode==Mode.QUIET) Action("Sesi aç",onClick=s::louder)
        Copy("Yapay zekâ modeli",true)
        Column(Modifier.fillMaxWidth().selectableGroup()) {
            for(choice in s.availableModels) {
                val selected=s.chatModel==choice
                Row(Modifier.fillMaxWidth().selectable(selected,enabled=unlocked,role=Role.RadioButton,
                    onClick={ s.chooseModel(choice) }).heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected,null)
                    Spacer(Modifier.width(12.dp))
                    Copy(choice.label,color=if(selected) Accent else White)
                }
            }
        }
        Copy(when(s.chatModel) {
            ChatModel.GEMMA -> "Fotoğraf ve PDF dahil tüm sorular için kullanılır. Yanıtlar daha uzun sürebilir. Düşünme modu yoktur."
            ChatModel.FAST -> "Hızlı yanıt verir. Daha sık hata yapabilir."
            ChatModel.STANDARD -> "Yanıt hazırlamak daha uzun sürebilir."
            ChatModel.HUIHUI -> "Huihui daha az soruyu reddedebilir. Yanıtları hatalı olabilir."
        })
        if(s.chatModel!=ChatModel.GEMMA) Copy("Fotoğraf ve PDF için Qwen3.5 2B kullanılır.")
        var advanced by rememberSaveable { mutableStateOf(false) }
        Action(if(advanced) "Asistan ayarlarını kapat" else "Yanıt, hız ve hafıza") { advanced=!advanced }
        if(advanced) AssistantSettings(s,unlocked)
        Copy("Türkçe yapay ses",true)
        Column(Modifier.fillMaxWidth().selectableGroup()) {
            for(voice in Speaker.entries) {
                Row(Modifier.fillMaxWidth().selectable(s.speaker==voice,enabled=unlocked,role=Role.RadioButton,
                    onClick={ s.speaker=voice;s.notice="" }).heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(s.speaker==voice,null)
                    Spacer(Modifier.width(12.dp))
                    Copy(when(voice) {
                        Speaker.EGE -> "Ege · Sıcak erkek sesi"
                        Speaker.SERDAR -> "Serdar · Olgun erkek sesi"
                        Speaker.AYSE -> "Ayşe · Kadın sesi"
                        Speaker.DFKI -> "DFKI · Önceki ses"
                    },color=if(s.speaker==voice) Accent else White)
                }
            }
        }
        Action(if(s.active) "Durdur" else "Sesi dene",enabled=s.progress<0) {
            if(s.active) s.stop() else s.begin(test=true)
        }
        if(s.hasModel) Action("Konuşma ekranını aç",true,unlocked,s::save)
        TextButton(onClick={extra=!extra},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
            Copy(if(extra)"Ayrıntıları kapat" else "Ses ve diğer ayarlar",color=Accent)
        }
        if(extra) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Copy("Sohbetleri telefonda kaydet") }
                Switch(s.keep,{s.keep=it},enabled=unlocked,modifier=Modifier.semantics { contentDescription="Sohbetleri kaydet" })
            }
            Copy("Önceki kayıtları Geçmiş ekranından silebilirsiniz.")
            Copy("Konuşma hızı · %${s.speed}")
            Slider(s.speed.toFloat(),{s.speed=it.toInt()},valueRange=70f..120f,steps=9,enabled=unlocked,modifier=Modifier.semantics { contentDescription="Konuşma hızı";stateDescription="Yüzde ${s.speed}" })
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Copy("Sustuğumda otomatik gönder") }
                Switch(s.sendOnSilence,{s.sendOnSilence=it},enabled=unlocked,
                    modifier=Modifier.semantics { contentDescription="Sustuğumda otomatik gönder" })
            }
            if(s.sendOnSilence) {
                Copy("Sessizlik süresi · ${s.pause/1000f} saniye")
                Slider(s.pause.toFloat(),{s.pause=it.toInt()},valueRange=1500f..5000f,steps=6,enabled=unlocked,modifier=Modifier.semantics { contentDescription="Sessizlik süresi";stateDescription="${s.pause} milisaniye" })
            } else Copy("Konuşmaya başladıktan sonra 90 saniye içinde Dur’a dokunun. İptal kaydı siler.")
            Action("Yeni sohbet",enabled=unlocked) { s.forget();s.save() }
            if(s.hasModel) Action("Kaydet ve konuş",true,unlocked,s::save)
            Action("Kullanım koşulları") { legal=true }
            Copy("Ayarlara dönmek için Konuş düğmesini basılı tutun.")
            if(s.latency>0) Copy("Son yanıtın hazırlanması · ${s.latency/1000f} saniye")
            val mem=android.app.ActivityManager.MemoryInfo()
            context.getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(mem)
            Copy("Kullanılabilir bellek · ${mem.availMem/1048576} MB")
            Copy("Sürüm ${BuildConfig.VERSION_NAME} · GPL 3.0\nWhisper ve llama.cpp · MIT\neSpeak NG · GPL 3.0+\nNoto Sans · OFL 1.1\nONNX Runtime · MIT\nVosk · Apache 2.0")
            Copy("Gemma 3 4B · Google Gemma. Qwen3.5 ve Huihui · Apache 2.0.")
        }
    }
}

@Composable
private fun AssistantSettings(s:Session,enabled:Boolean) {
    @Composable fun options(labels:List<String>,index:Int,choose:(Int)->Unit) {
        Column(Modifier.fillMaxWidth().selectableGroup()) {
            labels.forEachIndexed { i,title ->
                Row(Modifier.fillMaxWidth().selectable(i==index,enabled=enabled,role=Role.RadioButton,
                    onClick={ choose(i) }).heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(i==index,null)
                    Spacer(Modifier.width(12.dp))
                    Copy(title,color=if(i==index) Accent else White)
                }
            }
        }
    }
    Copy("Yanıt uzunluğu",true)
    options(ReplySize.entries.map { "${it.title} · ${it.tokens} token" },s.length.ordinal) { s.length=ReplySize.entries[it] }
    Copy("Bu üst sınırdır. Uzun yanıtların seslendirmesi daha geç başlar.")
    Copy("Sohbet bağlamı",true)
    options(listOf("8K · Xiaomi 11T için önerilen","16K · Uzun sohbetler"),if(s.window==8192) 0 else 1) {
        s.window=if(it==0) 8192 else 16384
    }
    Copy("16K daha fazla bellek kullanabilir. En son mesajlar önceliklidir.")
    Copy("İşlemci · ${s.cores} iş parçacığı",true)
    Slider(s.cores.toFloat(),{ s.cores=java.lang.Math.round(it) },valueRange=2f..6f,steps=3,enabled=enabled,
        modifier=Modifier.semantics { contentDescription="İşlemci";stateDescription="${s.cores}" })
    Copy("4 ile başlayın. Telefon ısındığında yeni yanıtlar için işlemci kullanımı otomatik azalır.")
    val temp=String.format(java.util.Locale.forLanguageTag("tr"),"%.1f",s.creativity)
    Copy("Yaratıcılık · $temp",true)
    Slider(s.creativity,{ s.creativity=java.lang.Math.round(it*10)/10f },valueRange=0f..1.2f,steps=11,enabled=enabled,
        modifier=Modifier.semantics { contentDescription="Yaratıcılık";stateDescription=temp })
    Copy("Düşük değerler daha tutarlı, yüksek değerler daha çeşitli yanıtlar verir.")
    Action("Xiaomi 11T ayarlarına dön",enabled=enabled) {
        s.window=8192;s.creativity=0.3f;s.cores=4;s.length=ReplySize.NORMAL
    }
    HorizontalDivider(color=Panel)
    Copy("Beni hatırla",true)
    Copy("Yalnızca kaydettiğiniz not tüm sohbetlere eklenir. Bu telefonda şifrelenir. Geçmişi silseniz bile burada kalır.")
    var draft by remember(s.note) { mutableStateOf(s.note) }
    OutlinedTextField(draft,{ draft=it;s.memoryStatus="" },modifier=Modifier.fillMaxWidth(),enabled=enabled && !s.writingNote,
        label={ Text("Kişisel not") },placeholder={ Text("Örneğin, bana Kaan diye hitap et.") },
        supportingText={ Text("${draft.length} / 800") },isError=draft.length>800,maxLines=5)
    if(s.memoryStatus.isNotBlank()) Copy(s.memoryStatus,color=Accent)
    Action("Notu kaydet",enabled=enabled && !s.writingNote && draft.isNotBlank() && draft.length<=800) { s.saveNote(draft) }
    if(s.note.isNotBlank()) Action("Kayıtlı notu sil",enabled=enabled && !s.writingNote) { s.saveNote("") }
    Action("Kaydet ve konuş",true,enabled && !s.writingNote,s::save)
}
