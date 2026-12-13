package tr.saglikdostum

import android.content.Context
import android.content.res.AssetManager
import java.io.*
import java.security.MessageDigest

enum class ChatModel(val label:String, private val weights:Model) {
    MED("MedGemma 1.5 · 4B",Model.MED),
    FAST("Qwen3.5 0,8B · Hızlı",Model.FAST),
    STANDARD("Qwen3.5 2B · Daha büyük",Model.QWEN),
    HUIHUI("Huihui 0,8B · Deneysel",Model.HUIHUI);

    val supportsThinking get()=this!=MED
    fun available(c:Context)=this==MED || (weights.installed(c) && Model.QWEN.installed(c) && Model.VISION.installed(c))
    fun resolve(visual:Boolean)=if(visual && this!=MED) Model.QWEN else weights
    val projector get()=if(this==MED) Model.MEDVISION else Model.VISION

    companion object {
        fun restore(saved:String?,available:List<ChatModel>)=available.firstOrNull { it.name==saved } ?: MED
    }
}

enum class Model(val file:String,val bytes:Long,val sha:String) {
    HUIHUI("huihui.gguf",527503840L,"411e0f945a5d57c63f33bcb5bfa4d5c2711d1ce28cb7635201ac0c311a7dfdf0"),
    MED("medgemma.gguf",2489894976L,"b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd"),
    MEDVISION("medvision.gguf",851252224L,"f45f0f750587494e8f976d952cb396dfaa3158662120e2f9c224fc11f3882c83"),
    FAST("fast.gguf",532517120L,"bd258782e35f7f458f8aced1adc053e6e92e89bc735ba3be89d38a06121dc517"),
    QWEN("qwen35.gguf",1280835840L,"aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223"),
    VISION("mmproj.gguf",668227264L,"7035e9cb8d7c6a9681d07eef9a364783e86ea4cd73faab2eabb4f43a101830c7"),
    SPEECH("ggml-base.bin",147951465L,"60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe"),
    METIN("metin.onnx",78259392L,"f89d8a62c4274788105badcdbecf170a2a91a308f4cf3774beff550b85c2548c"),
    SES("ses.onnx",247289667L,"35e02cb65cf5b3007d84c0d9e21f8f1d424430521a3f8328c2e8037a5c111eea"),
    DFKI("dfki.onnx",63221984L,"2a1eeca0c95bbd0b941544c78f2e70403c12498f6f19a6b61c3f95aa2fed8e25");

    companion object {
        val required=listOf(MED,MEDVISION,SPEECH,METIN,SES,DFKI)
    }

    fun path(c:Context)=File(c.filesDir,file)
    fun installed(c:Context)=path(c).length()==bytes
    private fun bundled(c:Context):InputStream {
        if(this==SPEECH) return c.assets.open(file,AssetManager.ACCESS_STREAMING)
        val count=((bytes+268435455L)/268435456L).toInt()
        // Open a single APK entry at a time, including beyond the 2 GiB offset.
        return SequenceInputStream(object:java.util.Enumeration<InputStream> {
            private var index=0
            override fun hasMoreElements()=index<count
            override fun nextElement()=c.assets.open("offline/$file.${index++}",AssetManager.ACCESS_STREAMING)
        })
    }
    fun unpack(c:Context, report:(Int)->Unit) {
        val tmp=File(c.filesDir,"$file.part")
        tmp.delete()
        try {
            require(c.filesDir.usableSpace > bytes+64_000_000) { "Telefonda 4 GB yer açıp tekrar deneyin." }
            bundled(c).use { copyVerified(it,tmp,report) }
            check(tmp.renameTo(path(c)))
        } finally { tmp.delete() }
    }
    fun copyVerified(input:InputStream,tmp:File,report:(Int)->Unit) {
        val digest=MessageDigest.getInstance("SHA-256")
        var total=0L
        var last=-1
        val buf=ByteArray(1024*1024)
        val wrong="Paket doğrulanamadı. Sağlık Dostum’u yeniden kurun."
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
