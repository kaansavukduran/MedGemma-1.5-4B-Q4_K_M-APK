package tr.saglikdostum

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.InputStream

internal class Attachment(
    val picture:Bitmap?=null, val text:String?=null,
    val pdf:Uri?=null, val page:Int=0, val count:Int=1,
    val pictures:List<Bitmap> = listOfNotNull(picture),val allPages:Boolean=pdf!=null && count>1
) {
    val label=when {
        allPages -> "PDF · $count sayfa"
        pdf!=null -> "PDF · ${page+1} / $count"
        pictures.size>1 -> "${pictures.size} fotoğraf"
        picture!=null -> "Fotoğraf"
        else -> "Metin dosyası"
    }
    fun pages(all:Boolean)=Attachment(picture,text,pdf,page,count,pictures,all)
    val suggestion=if(pictures.size>1) "Fotoğrafları karşılaştırır mısınız?" else if(pdf==null && picture!=null) "Fotoğrafta ne görüyorsunuz?" else "Bu metni kısaca özetler misiniz?"
    fun image(context:Context,projector:Model,bitmap:Bitmap=checkNotNull(picture)):Llm.Image {
        val w=bitmap.width
        val h=bitmap.height
        val row=IntArray(w)
        val bytes=ByteArray(3*w*h)
        var n=0
        for(y in 0 until h) {
            bitmap.getPixels(row,0,w,0,y,w,1)
            for(c in row) {
                bytes[n++]=(c shr 16).toByte()
                bytes[n++]=(c shr 8).toByte()
                bytes[n++]=c.toByte()
            }
        }
        return Llm.Image(bytes,w,h,projector.path(context).path)
    }
}

internal class AttachmentError(val reason:String):Exception()
internal object Attachments {
    private const val maxBytes=20*1024*1024
    private const val edge=768
    fun capture(context:Context)=File(context.cacheDir,"camera/photo.jpg")
    fun read(context:Context,uri:Uri,page:Int=0,visit:((Int,Bitmap)->Unit)?=null):Attachment {
        if(uri.scheme!="content") throw AttachmentError("Bu dosya açılamadı. Telefonunuzdan bir dosya seçin.")
        val resolver=context.contentResolver
        val type=resolver.getType(uri).orEmpty()
        val temp=File.createTempFile("attach-", ".tmp",context.cacheDir)
        try {
            val txt=type=="text/plain"
            require(type.startsWith("image/") || type=="application/pdf" || txt || type==Office.word || type==Office.sheet)
            resolver.openInputStream(uri)!!.use { input ->
                if(txt) return Attachment(text=readText(input))
                temp.outputStream().use { out ->
                    val buffer=ByteArray(65536)
                    var total=0
                    while(true) {
                        val n=input.read(buffer)
                        if(n<0) break
                        total+=n
                        if(total>maxBytes) throw AttachmentError("En fazla 20 MB boyutunda bir dosya seçin.")
                        out.write(buffer,0,n)
                    }
                }
            }
            if(type==Office.word || type==Office.sheet) return Attachment(text=Office.read(temp,type))
            if(type=="application/pdf") {
                ParcelFileDescriptor.open(temp,ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    PdfRenderer(fd).use { doc ->
                        fun render(index:Int)=doc.openPage(index).use { p ->
                            val (w,h)=dimensions(p.width,p.height,true)
                            val bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            p.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        }
                        if(visit!=null) {
                            PdfText.read(context,temp,doc.pageCount)?.let { return Attachment(text=it) }
                            for(index in 0 until doc.pageCount) {
                                val bitmap=render(index)
                                try { visit(index,bitmap) } finally { bitmap.recycle() }
                            }
                            return Attachment(pdf=uri,count=doc.pageCount)
                        }
                        return Attachment(render(page),pdf=uri,page=page,count=doc.pageCount)
                    }
                }
            }
            // ImageDecoder rotates according to EXIF and downsamples before allocating pixels.
            val mapped=temp.inputStream().use { it.channel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY,0,temp.length()) }
            val decoded=ImageDecoder.decodeBitmap(ImageDecoder.createSource(mapped)) { decoder,info,_ ->
                val (w,h)=dimensions(info.size.width,info.size.height,false)
                decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSize(w,h)
            }
            if(!decoded.hasAlpha()) return Attachment(decoded)
            val flat=Bitmap.createBitmap(decoded.width,decoded.height,Bitmap.Config.ARGB_8888)
            flat.eraseColor(Color.WHITE)
            Canvas(flat).drawBitmap(decoded,0f,0f,null)
            return Attachment(flat)
        } finally { temp.delete() }
    }

    private fun dimensions(w:Int,h:Int,pdf:Boolean):Pair<Int,Int> {
        require(w>0 && h>0 && maxOf(w,h)<=minOf(w,h)*16L && w.toLong()*h<=120_000_000L)
        val scale=(edge.toDouble()/maxOf(w,h)).coerceAtMost(if(pdf) edge.toDouble() else 1.0)
        return maxOf(1,(w*scale).toInt()) to maxOf(1,(h*scale).toInt())
    }
    fun readText(input:InputStream):String {
        val bytes=ByteArray(128*1024+1)
        var n=0
        while(n<bytes.size) {
            val read=input.read(bytes,n,bytes.size-n)
            if(read<0) break
            n+=read
        }
        if(n>=bytes.size) throw AttachmentError("Bu metin uzun. En fazla 128 KB boyutunda bir bir TXT seçin.")
        val text=bytes.decodeToString(0,n,throwOnInvalidSequence=true).removePrefix("\uFEFF").trim()
        require(text.isNotEmpty() && text.none { it.isISOControl() && it !in "\n\t\r" })
        return text
    }
}
