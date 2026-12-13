package tr.saglikdostum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun Archive(s:Session) {
    val date=remember { SimpleDateFormat("d MMMM yyyy · HH:mm",Locale.forLanguageTag("tr")) }
    var deleting by remember { mutableStateOf<Chat?>(null) }
    var confirm by remember { mutableStateOf(false) }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},
        title={ Label(if(deleting==null) "Tüm sohbetler silinsin mi?" else "Bu sohbet silinsin mi?",21,bold=true) },
        text={Label("Silinen mesajlar geri getirilemez.",18,Muted)},
        dismissButton={TextButton(onClick={confirm=false}) { Label("Vazgeç",17,White,true) }},
        confirmButton={TextButton(onClick={confirm=false;s.remove(deleting)}) { Label("Sil",17,Accent,true) }})
    Column(Modifier.fillMaxSize().padding(horizontal=19.dp,vertical=8.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=s::back) { Label("‹ Geri",18,Accent,true) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick=s::forget) { Label("+ Yeni sohbet",18,Accent,true) }
        }
        Label("Geçmiş",26,White,true)
        Label(if(s.keep) "Sohbetler yalnızca bu telefonda saklanır." else "Yeni sohbetleri kaydetme kapalı.",16,Muted)
        if(s.notice.isNotBlank()) Label(s.notice,17,Accent)
        if(s.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=16.dp))
        else if(s.saved.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            Label("Henüz kayıtlı sohbet yok.",20,Muted,center=true)
        } else LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(vertical=16.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            items(s.saved,key={it.id}) { chat ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel),
                    verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable(onClickLabel="Sohbeti aç") { s.restore(chat) }.padding(16.dp)) {
                        Label(date.format(Date(chat.turns.last().time)),15,Muted)
                        Text(chat.turns.first().question,fontSize=20.sp,lineHeight=28.sp,fontFamily=Noto,
                            fontWeight=FontWeight.Bold,color=White,maxLines=3,overflow=TextOverflow.Ellipsis)
                        Label("${chat.turns.size} soru · Aç",16,Accent,true)
                    }
                    TextButton(onClick={deleting=chat;confirm=true},
                        modifier=Modifier.semantics { contentDescription="Sohbeti sil" }) { Label("Sil",17,Muted) }
                }
            }
            item { TextButton(onClick={deleting=null;confirm=true},modifier=Modifier.fillMaxWidth()) {
                Label("Tüm geçmişi sil",17,Accent)
            } }
        }
    }
}
