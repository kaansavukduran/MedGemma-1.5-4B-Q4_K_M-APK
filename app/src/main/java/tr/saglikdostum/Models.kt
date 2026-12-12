package tr.saglikdostum

import android.content.Context
import android.net.Uri
import java.io.*
import java.security.MessageDigest

enum class Model(val file:String,val bytes:Long,val sha:String) {
    MED("medgemma.gguf",2489894976L,"b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd"),
    SPEECH("ggml-base.bin",147951465L,"60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe"),
    DFKI("dfki.onnx",63221984L,"2a1eeca0c95bbd0b941544c78f2e70403c12498f6f19a6b61c3f95aa2fed8e25");

    fun path(c:Context)=File(c.filesDir,file)
    fun installed(c:Context)=path(c).length()==bytes
    fun import(c:Context, uri:Uri?, report:(Int)->Unit) {
        val tmp=File(c.filesDir,"$file.part")
        tmp.delete()
        try {
            require(c.filesDir.usableSpace > bytes+32_000_000) { "Depolama alanı yetersiz. Telefonda yer açıp tekrar deneyin." }
            val input=if(this==SPEECH) c.assets.open(file) else
                c.contentResolver.openInputStream(requireNotNull(uri)) ?: throw IOException()
            input.use { copyVerified(it,tmp,report) }
            check(tmp.renameTo(path(c))) { "Dosya taşınamadı." }
        } finally { tmp.delete() }
    }
    fun copyVerified(input:InputStream,tmp:File,report:(Int)->Unit) {
        val digest=MessageDigest.getInstance("SHA-256")
        var total=0L
        var last=-1
        val buf=ByteArray(1024*1024)
        val wrong=if(this==DFKI) "Ses dosyası yanlış. tr_TR-dfki-medium.onnx dosyasını seçin." else
            "Dosya eksik veya farklı. Unsloth MedGemma 1.5 4B IT Q4_K_M dosyasını seçin."
        tmp.outputStream().use { out ->
            while(true) {
                val n=input.read(buf)
                if(n<0) break
                total+=n
                require(total<=bytes) { wrong }
                digest.update(buf,0,n)
                out.write(buf,0,n)
                val pct=(100*total/bytes).toInt()
                if(last!=pct) { last=pct;report(pct) }
            }
            out.fd.sync()
        }
        val sum=digest.digest().joinToString("") { "%02x".format(it) }
        require(total==bytes && sum==sha) { wrong }
    }
}
