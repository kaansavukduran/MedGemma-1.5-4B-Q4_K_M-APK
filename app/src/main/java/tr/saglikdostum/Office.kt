package tr.saglikdostum

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipFile

internal object Office {
    const val word="application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val sheet="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    fun read(file:File,type:String):String=ZipFile(file).use { zip ->
        val result=StringBuilder()
        val shared=mutableListOf<String>()
        var budget=6*1024*1024
        fun limit():Nothing=throw AttachmentError("Belge çok büyük. Daha küçük bir bölüm seçin.")
        fun parse(name:String) {
            val entry=zip.getEntry(name) ?: return
            if(entry.size !in 1L..budget.toLong()) limit()
            val bytes=zip.getInputStream(entry).use { input ->
                val b=ByteArray(entry.size.toInt())
                java.io.DataInputStream(input).readFully(b)
                if(input.read()!=-1) limit()
                b
            }
            budget-=bytes.size
            val xml=bytes.decodeToString(throwOnInvalidSequence=true)
            require(!xml.contains("<!DOCTYPE",true) && !xml.contains("<!ENTITY",true))
            val parser=Xml.newPullParser()
            parser.setInput(xml.reader())
            var kind=""
            val value=StringBuilder()
            while(parser.next()!=XmlPullParser.END_DOCUMENT) {
                if(parser.eventType==XmlPullParser.START_TAG) when(parser.name) {
                    "si" -> value.clear()
                    "c" -> { kind=parser.getAttributeValue(null,"t").orEmpty();value.clear() }
                    "t","v" -> if(type==word) result.append(parser.nextText()) else value.append(parser.nextText())
                    "tab" -> result.append('\t')
                    "br" -> result.appendLine()
                } else if(parser.eventType==XmlPullParser.END_TAG) when(parser.name) {
                    "si" -> { if(shared.size>=65536) limit();shared.add(value.toString()) }
                    "p","row" -> result.appendLine()
                    "c" -> {
                        val text=if(kind=="s") shared[value.toString().toInt()] else value.toString()
                        result.append(text).append('\t')
                    }
                }
                if(result.length>131072 || value.length>131072) limit()
            }
        }
        if(type==word) parse("word/document.xml") else {
            parse("xl/sharedStrings.xml")
            val pages=zip.entries().asSequence().map { it.name }.filter {
                it.matches(Regex("xl/worksheets/sheet[0-9]+[.]xml"))
            }.sortedBy { it.substringAfterLast("sheet").substringBefore('.').toInt() }.toList()
            if(pages.size>128) limit()
            for(page in pages) {
                result.appendLine(page.substringAfterLast('/').substringBefore('.'))
                parse(page)
            }
        }
        result.toString().trim().also {
            if(it.toByteArray().size>131072) limit()
            if(it.isBlank()) throw AttachmentError("Belgede okunabilir metin bulunamadı.")
        }
    }
}
