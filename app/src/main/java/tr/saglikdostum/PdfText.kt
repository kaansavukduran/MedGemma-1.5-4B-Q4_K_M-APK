package tr.saglikdostum

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.IOException
import java.io.Writer

/** Extract text once, preserving page order. Fall back to rendering for scans or unsupported fonts. */
internal object PdfText {
    fun read(app:Context,file:File,pages:Int):String? {
        if(pages !in 1..2048) return null
        return try {
            PDFBoxResourceLoader.init(app.applicationContext)
            val memory=MemoryUsageSetting.setupMixed(8L shl 20,64L shl 20).setTempDir(app.cacheDir)
            PDDocument.load(file,memory).use { doc ->
                if(doc.isEncrypted || doc.numberOfPages!=pages || !doc.currentAccessPermission.canExtractContent()) return null
                val output=StringBuilder()
                val writer=object:Writer() {
                    override fun flush() {}
                    override fun close() {}
                    override fun write(buffer:CharArray,off:Int,len:Int) {
                        if(output.length+len>131072) throw IOException("limit")
                        output.appendRange(buffer,off,off+len)
                    }
                }
                var complete=0
                val reader=object:PDFTextStripper() {
                    var start=0
                    override fun startPage(page:PDPage) {
                        super.startPage(page)
                        output.appendLine("Sayfa $currentPageNo")
                        start=output.length
                    }
                    override fun endPage(page:PDPage) {
                        super.endPage(page)
                        val body=output.substring(start).trim()
                        if(body.count { it.isLetterOrDigit() }>=6 && '\uFFFD' !in body) complete++
                        output.appendLine()
                    }
                }
                reader.writeText(doc,writer)
                output.toString().takeIf { complete==pages && it.toByteArray().size<=131072 && '\u0000' !in it }
            }
        } catch(_:Exception) { null } catch(_:LinkageError) { null }
    }
}
