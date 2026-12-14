package tr.saglikdostum

import androidx.compose.foundation.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

val Ink = Color(0xff15161b)
val Panel = Color(0xff262933)
val White = Color(0xfff7f7fa)
val Muted = Color(0xffc6c8d0)
val Orange = Color(0xffc64a1f)
val Accent = Color(0xffff8955)
val Noto = FontFamily(Font(R.font.noto_regular), Font(R.font.noto_bold, FontWeight.Bold))
val palette = darkColorScheme(primary = Accent, onPrimary = Ink, background = Ink, surface = Ink,
    onSurface = White, onBackground = White, secondaryContainer = Panel)

enum class Mode(val label:String) {
    READY("Konuş"), WAIT("Dinliyorum"), RECORD("Dinliyorum"),
    DECODE("Yazıya çeviriyorum"), THINK("Yanıt hazırlıyorum"), SYNTH("Ses hazırlanıyor"), PLAY("Durdur"), QUIET("Sesi aç"), RETRY("Tekrar dene")
}

@Composable
fun SoundSymbol(mode: Mode, modifier: Modifier, replay: Boolean = false) {
    Canvas(modifier) {
        scale(size.minDimension / 100f, pivot=Offset.Zero) {
            val line = Stroke(6f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            fun bar(x: Float,y: Float,u: Float,v: Float) =
                drawLine(Color.White,Offset(x,y),Offset(u,v),6f,StrokeCap.Round)
            when {
                replay -> {
                    drawArc(White,-125f,300f,false,Offset(15f,15f),Size(70f,70f),style=line)
                    bar(12f,5f,12f,32f); bar(12f,32f,38f,32f)
                }
                mode==Mode.PLAY -> drawRoundRect(Color.White,Offset(17f,17f),Size(66f,66f),CornerRadius(9f))
                mode==Mode.WAIT || mode==Mode.RECORD -> {
                    listOf(12,26,18,37,20,29,12).forEachIndexed { i,n ->
                        val x=8f+i*14
                        bar(x,50f-n,x,50f+n)
                    }
                }
                mode==Mode.QUIET -> {
                    val path=Path().apply { moveTo(10f,36f);lineTo(26f,36f);lineTo(47f,17f)
                        lineTo(47f,83f);lineTo(26f,64f);lineTo(10f,64f);close() }
                    drawPath(path,White,style=line)
                    for (r in listOf(24f,40f)) drawArc(White,-46f,92f,false,Offset(47-r,50-r),Size(2*r,2*r),style=line)
                }
                else -> {
                    drawRoundRect(Color.White,Offset(34f,7f),Size(32f,56f),CornerRadius(16f),style=line)
                    drawArc(Color.White,0f,180f,false,Offset(21f,20f),Size(58f,58f),style=line)
                    bar(50f,78f,50f,93f);bar(36f,93f,64f,93f)
                }
            }
        }
    }
}

@Composable
internal fun Label(value:String, size:Int=18, color:Color=White, bold:Boolean=false, center:Boolean=false, modifier:Modifier=Modifier) {
    Text(value,fontFamily=Noto,fontSize=size.sp,lineHeight=(size+8).sp,color=color,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,
        textAlign=if(center) TextAlign.Center else TextAlign.Start,modifier=modifier)
}

@Composable
private fun Meter(level:Float, idle:Boolean=false) {
    val history=remember { mutableStateListOf<Float>().apply { repeat(23) { add(0f) } } }
    LaunchedEffect(level) {
        history.removeAt(0)
        history.add(kotlin.math.sqrt(level))
    }
    Canvas(Modifier.width(210.dp).height(80.dp)) {
        val motif=listOf(5,8,16,9,20,32,19,12,25,43,31,16,28,37,26,12,21,28,16,10,14,7,4)
        val step=size.width/23
        for(i in motif.indices) {
            val h=if(idle) motif[i]/48f else 0.07f+history[i]*0.93f
            val x=(i+0.5f)*step
            drawLine(if(idle && i !in 5..17) Color(0xffa75437) else Accent,
                Offset(x,center.y*(1-h)),Offset(x,center.y*(1+h)),step*0.54f,StrokeCap.Round)
        }
    }
}

@Composable
private fun Status(s:Session) {
    var seconds by remember(s.started) { mutableLongStateOf(0) }
    LaunchedEffect(s.started) {
        while(true) {
            seconds=((android.os.SystemClock.elapsedRealtime()-s.started)/1000).coerceAtLeast(0)
            delay(1000)
        }
    }
    val label=when(s.mode) {
        Mode.WAIT -> "Dinliyorum"
        Mode.RECORD -> "Sizi duyuyorum"
        Mode.DECODE -> "Yazıya çeviriyorum"
        Mode.THINK -> when {
            s.stream.isNotEmpty() -> "Yazıyorum…"
            s.step.isNotBlank() -> s.step
            s.attachment!=null -> "Eki inceliyorum…"
            s.chatModel.supportsThinking && s.thinking -> "Düşünüyorum…"
            else -> "Yanıt hazırlıyorum"
        }
        Mode.SYNTH -> "Ses hazırlanıyor…"
        Mode.PLAY -> "Sesli okuyorum"
        else -> return
    }
    Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        if(s.mode==Mode.THINK || s.mode==Mode.SYNTH || s.mode==Mode.DECODE)
            CircularProgressIndicator(Modifier.size(21.dp),strokeWidth=3.dp,color=Accent)
        else SoundSymbol(if(s.mode==Mode.PLAY) Mode.QUIET else Mode.RECORD,Modifier.size(26.dp))
        Spacer(Modifier.width(10.dp))
        Label(label,18,Accent,true,modifier=Modifier.weight(1f).semantics { liveRegion=LiveRegionMode.Polite })
        if(s.mode==Mode.THINK && s.rate.isNotEmpty()) Label(s.rate,16,Muted)
        else if(s.started>0) Label("$seconds sn",16,Muted)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TalkScreen(s:Session, listen:()->Unit) {
    val haptic=LocalHapticFeedback.current
    val focus=LocalFocusManager.current
    val keyboard=LocalSoftwareKeyboardController.current
    val request=remember { FocusRequester() }
    val scroll=rememberScrollState()
    var expanded by remember(s.question,s.prior.size) { mutableStateOf(false) }
    LaunchedEffect(s.stream) {
        if(s.stream.isNotBlank()) scroll.scrollTo(scroll.maxValue)
    }
    val listening=s.mode==Mode.RECORD || s.mode==Mode.WAIT
    val transcribing=listening || s.mode==Mode.DECODE
    val busy=transcribing || s.mode==Mode.THINK || s.mode==Mode.SYNTH || s.mode==Mode.PLAY
    val file=s.attachment
    val writing=s.draft.isNotEmpty()
    fun dismiss() { focus.clearFocus();keyboard?.hide() }
    fun send() {
        if((s.draft.isNotBlank() || file!=null) && s.draft.length<=6000 && !s.active) {
            dismiss()
            s.send()
        }
    }
    LaunchedEffect(s.preview,s.question,s.answer,transcribing,file) {
        scroll.scrollTo(if(transcribing && s.preview.isNotEmpty()) scroll.maxValue else 0)
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal=19.dp,vertical=8.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp),verticalAlignment=Alignment.CenterVertically) {
            Image(painterResource(R.drawable.icon),null,Modifier.size(34.dp))
            Spacer(Modifier.width(5.dp))
            Label("Sağlık Dostum",18,White,true,modifier=Modifier.weight(1f))
            TextButton(onClick={ dismiss();s.openArchive() },enabled=!busy && !s.reading) {
                Label("Geçmiş",17,if(busy) Muted else Accent,true)
            }
            IconButton(onClick={ dismiss();s.openSetup() },enabled=!busy && !s.reading,modifier=Modifier.semantics { contentDescription="Ayarlar" }) {
                Canvas(Modifier.size(25.dp)) {
                    val stroke=2.dp.toPx()
                    listOf(0.32f,0.7f,0.43f).forEachIndexed { n,x ->
                        val y=size.height*(n+0.5f)/3f
                        drawLine(Muted,Offset(0f,y),Offset(size.width,y),stroke,StrokeCap.Round)
                        drawCircle(Ink,3.5.dp.toPx(),Offset(x*size.width,y))
                        drawCircle(Muted,3.dp.toPx(),Offset(x*size.width,y),style=Stroke(stroke))
                    }
                }
            }
        }
        HorizontalDivider(color=Color(0xff393b45))
        if(busy) Status(s)
        if(s.notice.isNotBlank()) Label(s.notice,17,Accent,modifier=Modifier.fillMaxWidth().padding(vertical=6.dp).semantics { liveRegion=LiveRegionMode.Polite })
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical=12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=if(transcribing || s.question.isEmpty()) Arrangement.Center else Arrangement.Top) {
            when {
                s.reading -> {
                    CircularProgressIndicator(color=Accent)
                    Label("Ek hazırlanıyor…",18,Muted)
                }
                !busy && file!=null -> AttachmentPreview(file,s::detach,{ s.attach(file.pdf,it) },s::allPages,s::drop)
                transcribing -> {
                    if(listening) Meter(s.level)
                    Spacer(Modifier.height(16.dp))
                    if(s.preview.isNotEmpty()) {
                        Label("Canlı taslak",16,Muted,true)
                        Spacer(Modifier.height(6.dp))
                        Label(s.preview,24,White,true,true)
                    } else Label(when {
                        s.mode==Mode.DECODE || s.previewFailed -> "Konuşmanız bitince metin burada görünecek."
                        s.mode==Mode.RECORD -> "Konuşmaya devam edin."
                        else -> "Şimdi konuşabilirsiniz."
                    },22,White,true,true)
                    if(listening) Label(if(s.sendOnSilence) "Dur’a dokunun veya kısa bir ara verin."
                        else "Göndermek için Dur’a dokunun.\nKayıt süresi en fazla 90 saniye.",
                        17,Muted,center=true,modifier=Modifier.padding(top=12.dp))
                }
                s.question.isNotEmpty() -> {
                    if(s.prior.isNotEmpty() && !busy) {
                        TextButton(onClick={ expanded=!expanded },modifier=Modifier.align(Alignment.Start)) {
                            Label(if(expanded) "Önceki mesajları gizle" else "Önceki mesajları göster (${s.prior.size})",17,Accent,true)
                        }
                        if(expanded) for(turn in s.prior) {
                            Label(turn.question,19,Muted,true,modifier=Modifier.fillMaxWidth())
                            Label(turn.answer,20,modifier=Modifier.fillMaxWidth().padding(vertical=10.dp))
                            HorizontalDivider(Modifier.padding(bottom=16.dp),color=Panel)
                        }
                    }
                    Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(16.dp)).padding(horizontal=16.dp,vertical=12.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Label("Sorunuz",16,Muted,true,modifier=Modifier.weight(1f))
                            if(!writing && !s.question.startsWith("[") && s.question.length<=6000) TextButton(onClick={
                                val original=s.question
                                s.stop()
                                s.draft=original
                            }) { Label("Düzelt",17,Accent,true) }
                        }
                        Label(s.question,20)
                    }
                    Spacer(Modifier.height(18.dp))
                    if(s.mode==Mode.THINK && s.stream.isNotEmpty()) {
                        Label("Taslak · Yanıt henüz tamamlanmadı",16,Accent,true,modifier=Modifier.fillMaxWidth())
                        Label(s.stream,22,modifier=Modifier.fillMaxWidth().padding(top=5.dp))
                    } else if(s.answer.isNotBlank()) {
                        Label(if(s.rate.isEmpty()) "Yanıt" else "Yanıt · ${s.rate}",17,Accent,true,modifier=Modifier.fillMaxWidth())
                        Spacer(Modifier.height(5.dp))
                        Label(s.answer,22,modifier=Modifier.fillMaxWidth())
                        if(!busy && s.replay) TextButton(onClick={ dismiss();s.begin(again=true) },
                            modifier=Modifier.align(Alignment.Start).heightIn(min=52.dp)) {
                            SoundSymbol(Mode.READY,Modifier.size(22.dp),true)
                            Spacer(Modifier.width(10.dp))
                            Label("Tekrar dinle",18,Accent,true)
                        }
                    } else if(!busy) Label("Yanıt hazırlanmadı. Sorunuzu düzenleyip yeniden gönderebilirsiniz.",17,Muted)
                }
                else -> {
                    Meter(0f,true)
                    Spacer(Modifier.height(22.dp))
                    Label("Size nasıl yardımcı\nolabilirim?",28,White,true,true)
                    Spacer(Modifier.height(14.dp))
                    Label("Konuş’a dokunun veya\nsorunuzu aşağıya yazın.",19,Muted,center=true)
                }
            }
        }
        if(!busy) {
            Row(Modifier.fillMaxWidth().padding(bottom=5.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                if(!s.chatModel.supportsThinking) {
                    TextButton(onClick={ dismiss();s.openSetup() },modifier=Modifier.weight(1f).heightIn(min=56.dp)) {
                        Label("Gemma 3 4B",16,Accent,true)
                    }
                } else QuickSwitch("Düşünme",if(s.thinking) "Açık" else "Kapalı",s.thinking,s::toggleThinking)
                QuickSwitch("Sesli oku","Yapay ses · ${s.speaker.label}",s.autoRead,s::toggleRead)
            }
            OutlinedTextField(leadingIcon={ AttachmentButton(s,::dismiss) },value=s.draft,onValueChange={s.draft=it},modifier=Modifier.fillMaxWidth().focusRequester(request),
                textStyle=TextStyle(fontFamily=Noto,fontSize=20.sp,lineHeight=28.sp,color=White),
                placeholder={ Label("Sorunuzu yazın",18,Muted) },maxLines=3,
                keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Sentences,autoCorrectEnabled=false,imeAction=ImeAction.Send),
                keyboardActions=KeyboardActions(onSend={send()}),isError=s.draft.length>6000,
                shape=RoundedCornerShape(15.dp),
                colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=Panel,focusedContainerColor=Panel,unfocusedBorderColor=Color(0xff717581)),
                trailingIcon=if(writing) {{ IconButton(onClick={s.draft=""},modifier=Modifier.semantics{contentDescription="Yazıyı temizle"}) {Label("×",26,White)} }} else if(file!=null) {{
                    IconButton(onClick={ dismiss();listen() },enabled=!s.reading,modifier=Modifier.semantics { contentDescription="Sesle sor" }) {
                        SoundSymbol(Mode.READY,Modifier.size(28.dp))
                    }
                }} else null)
            if(s.draft.length>6000) Label("En fazla 6000 karakter yazabilirsiniz.",16,Accent)
            Spacer(Modifier.height(12.dp))
        }
        val sendMode=(writing || file!=null) && !busy
        val label=when {
            s.mode==Mode.PLAY -> "Durdur"
            busy -> "İptal"
            sendMode -> "Gönder"
            s.mode==Mode.QUIET -> "Sesi aç"
            else -> "Konuş"
        }
        val enabled=!s.reading && (!sendMode || ((s.draft.isNotBlank() || file!=null) && s.draft.length<=6000))
        if(listening) RecordingControls(onCancel=s::stop,onFinish=s::finishSpeaking)
        else Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if(!enabled || busy) Panel else Orange)
            .combinedClickable(enabled=enabled,role=Role.Button,
                onLongClick=if(!busy && !writing) ({ dismiss();s.openSetup() }) else null,
                onLongClickLabel="Ayarlar",
                onClick={
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    dismiss()
                    when {
                        busy -> s.stop()
                        sendMode -> send()
                        s.mode==Mode.QUIET -> s.louder()
                        else -> listen()
                    }
                }).heightIn(min=76.dp).padding(10.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
            if(!sendMode) {
                SoundSymbol(if(busy) Mode.PLAY else s.mode,Modifier.size(34.dp))
                Spacer(Modifier.width(12.dp))
            }
            Label(label,25,if(enabled) White else Muted,true)
        }
        Spacer(Modifier.height(8.dp))
    }
    LaunchedEffect(writing,busy) {
        if(writing && !busy) { request.requestFocus();keyboard?.show() }
    }
}

@Composable
private fun RowScope.QuickSwitch(title:String,detail:String,checked:Boolean,change:()->Unit) {
    Row(Modifier.weight(1f).heightIn(min=56.dp).clip(RoundedCornerShape(10.dp))
        .toggleable(checked,role=Role.Switch,onValueChange={change()})
        .semantics { contentDescription=title;stateDescription=if(checked) "Açık" else "Kapalı" },
        verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clearAndSetSemantics {}) {
            Label(title,16,White,true)
            Label(detail,13,Muted)
        }
        Switch(checked=checked,onCheckedChange=null)
    }
}

@Composable
private fun RecordingControls(onCancel:()->Unit,onFinish:()->Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        @Composable fun RowScope.action(title:String,finish:Boolean,click:()->Unit) {
            val hint=if(finish) "Kaydı bitir ve soruyu gönder" else "Kaydı göndermeden sil"
            Row(Modifier.weight(1f).fillMaxHeight().heightIn(min=76.dp)
                .clip(RoundedCornerShape(16.dp)).background(if(finish) Orange else Panel)
                .clickable(role=Role.Button,onClickLabel=hint,onClick=click).padding(horizontal=6.dp,vertical=10.dp),
                horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                if(finish) SoundSymbol(Mode.PLAY,Modifier.size(28.dp))
                else Canvas(Modifier.size(26.dp)) {
                    val d=size.width*.31f
                    for(sign in listOf(-1f,1f)) {
                        val delta=Offset(d,sign*d)
                        drawLine(White,center-delta,center+delta,2.7.dp.toPx(),StrokeCap.Round)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Label(title,23,White,true,true)
            }
        }
        action("İptal",false,onCancel)
        action("Dur",true,onFinish)
    }
}
