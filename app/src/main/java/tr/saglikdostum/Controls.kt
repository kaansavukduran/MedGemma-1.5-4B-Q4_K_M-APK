package tr.saglikdostum

import androidx.compose.foundation.*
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
    THINK("Hazırlıyorum"), PLAY("Durdur"), QUIET("Sesi aç"), RETRY("Tekrar dene")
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TalkScreen(mode:Mode, replay:Boolean, act:()->Unit, repeat:()->Unit, settings:()->Unit) {
    val haptic=LocalHapticFeedback.current
    val processing=mode==Mode.THINK
    val listening=mode==Mode.WAIT || mode==Mode.RECORD
    val busy=processing || listening
    val label=if(busy) mode.label+" · İptal" else mode.label
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=36.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Surface(shape=RoundedCornerShape(20.dp),color=if(processing) Panel else Orange,
            modifier=Modifier.widthIn(max=420.dp).fillMaxWidth()) {
            Column(Modifier.combinedClickable(role=Role.Button,
                onLongClickLabel="Kurulum ve ses ayarları",
                onLongClick=if(mode==Mode.READY || mode==Mode.RETRY) settings else null,
                onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); act() })
                .semantics(mergeDescendants = true) {
                    liveRegion=LiveRegionMode.Polite
                    stateDescription=when(mode) {
                        Mode.WAIT -> "Mikrofon açık"
                        Mode.RECORD -> "Konuşmanızı duyuyorum"
                        else -> "Mikrofon kapalı"
                    }
                }.heightIn(min=250.dp).padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center) {
                if(processing) CircularProgressIndicator(Modifier.size(74.dp),color=Accent,strokeWidth=6.dp)
                else SoundSymbol(mode,Modifier.size(92.dp))
                Spacer(Modifier.height(22.dp))
                Text(label,color=Color.White,fontFamily=Noto,fontSize=if(busy) 25.sp else 32.sp,
                    lineHeight=40.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.heightIn(min=80.dp),contentAlignment=Alignment.Center) {
            if(replay) Button(onClick=repeat,shape=RoundedCornerShape(16.dp),
                colors=ButtonDefaults.buttonColors(containerColor=Panel,contentColor=White),
                border=BorderStroke(1.dp,Color(0xff666a79)),
                modifier=Modifier.widthIn(max=420.dp).fillMaxWidth().heightIn(min=80.dp)) {
                SoundSymbol(Mode.READY,Modifier.size(34.dp),true)
                Spacer(Modifier.width(12.dp))
                Text("Tekrar dinle",fontFamily=Noto,fontWeight=FontWeight.Bold,fontSize=23.sp,lineHeight=32.sp)
            }
        }
    }
}
