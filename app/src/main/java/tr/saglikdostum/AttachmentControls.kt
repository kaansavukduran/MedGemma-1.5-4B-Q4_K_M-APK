package tr.saglikdostum

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider

@Composable
internal fun AttachmentButton(s:Session,dismiss:()->Unit) {
    val context=LocalContext.current
    var menu by remember { mutableStateOf(false) }
    fun cameraUri()=FileProvider.getUriForFile(context,context.packageName+".camera",Attachments.capture(context))
    val camera=rememberLauncherForActivityResult(TakePicture()) { ok ->
        s.attach(if(ok) cameraUri() else null,camera=true)
    }
    val gallery=rememberLauncherForActivityResult(PickMultipleVisualMedia(4)) { s.photos(it) }
    val files=rememberLauncherForActivityResult(OpenDocument()) { s.attach(it) }
    fun launch(block:()->Unit) {
        menu=false
        s.picking=true
        try { block() } catch(_:Exception) {
            s.picking=false
            Attachments.capture(context).delete()
            s.notice="Seçici açılamadı. Diğer ekleme seçeneklerini deneyin."
        }
    }
    IconButton(onClick={ dismiss();menu=true },enabled=!s.reading,
        modifier=Modifier.size(52.dp).semantics { contentDescription="Ekle" }) {
        Canvas(Modifier.size(34.dp)) {
            drawCircle(Accent)
            val d=8.dp.toPx()
            drawLine(Ink,center-Offset(d,0f),center+Offset(d,0f),2.6.dp.toPx(),StrokeCap.Round)
            drawLine(Ink,center-Offset(0f,d),center+Offset(0f,d),2.6.dp.toPx(),StrokeCap.Round)
        }
    }
    if(menu) AlertDialog(onDismissRequest={ menu=false },containerColor=Panel,
        title={ Label(if(s.attachment==null) "Ekle" else "Ekle veya değiştir",23,bold=true) },
        text={
            Column(Modifier.verticalScroll(rememberScrollState())) {
                @Composable fun option(label:String,action:()->Unit) {
                    TextButton(onClick={ launch(action) },modifier=Modifier.fillMaxWidth().heightIn(min=60.dp)) {
                        Label(label,19,White,true,modifier=Modifier.fillMaxWidth())
                    }
                }
                option("Fotoğraf çek") {
                    val output=Attachments.capture(context)
                    output.parentFile!!.mkdirs()
                    output.delete()
                    check(output.createNewFile())
                    camera.launch(cameraUri())
                }
                HorizontalDivider(color=Muted.copy(alpha=.25f))
                option("Galeriden seç") { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                HorizontalDivider(color=Muted.copy(alpha=.25f))
                option("Dosya seç") { files.launch(arrayOf("application/pdf","text/plain","image/*",Office.word,Office.sheet)) }
                Label("4 fotoğrafa kadar veya tek PDF, TXT, DOCX ya da XLSX. Dosyalar telefonda işlenir.",16,Muted)
            }
        },confirmButton={ TextButton(onClick={ menu=false }) { Label("Vazgeç",18,Accent,true) } })
}

@Composable
internal fun AttachmentPreview(file:Attachment,remove:()->Unit,selectPage:(Int)->Unit,all:(Boolean)->Unit={},drop:(Int)->Unit={}) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Label(file.label,18,White,true,modifier=Modifier.weight(1f))
        TextButton(onClick=remove) { Label("Kaldır",17,Accent,true) }
    }
    if(file.pictures.size>1) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            file.pictures.forEachIndexed { index,bitmap ->
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    Image(bitmap.asImageBitmap(),"Fotoğraf ${index+1}",Modifier.fillMaxWidth().height(92.dp))
                    IconButton(onClick={drop(index)},modifier=Modifier.semantics { contentDescription="Fotoğraf ${index+1} kaldır" }) {
                        Label("×",25,Accent,true)
                    }
                }
            }
        }
    } else file.picture?.let {
        Image(it.asImageBitmap(),"Eklenecek görsel",Modifier.fillMaxWidth().heightIn(max=240.dp))
    }
    if(file.pdf!=null && file.count>1) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            for(step in listOf(-1,1)) {
                val enabled=file.page+step in 0 until file.count
                TextButton(enabled=enabled,onClick={ selectPage(file.page+step) }) {
                    Label(if(step<0) "Önceki" else "Sonraki",17,if(enabled) Accent else Muted,true)
                }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Label("Tüm sayfaları oku",18,White,true,modifier=Modifier.weight(1f))
            Switch(file.allPages,all,modifier=Modifier.semantics { contentDescription="Tüm sayfaları oku" })
        }
        Label(if(file.allPages) "Önce metin okunur. Taranmış sayfalar daha uzun sürer. Şemalar için tek sayfa seçin." else "Yalnızca bu sayfa okunacak.",16,Muted)
    }
    Label("Sorunuzu yazın veya mikrofonla sorun.",17,Muted,center=true,modifier=Modifier.padding(vertical=10.dp))
    file.text?.let { Label(if(it.length>600) it.take(600)+"… (önizleme)" else it,18,modifier=Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(12.dp)).padding(12.dp)) }
}
