package tr.saglikdostum

import java.nio.charset.CharacterCodingException

/** Single on-device model. Run load/generate/close on a worker. cancel() is non-blocking. */
object Llm {
    init {
        System.loadLibrary("sdllm")
    }

    // Use byte arrays instead of JNI modified UTF-8, including for supplementary Unicode.
    fun load(path: String): Boolean = path.isNotBlank() && '\u0000' !in path &&
        nativeLoad(path.toByteArray(Charsets.UTF_8))

    fun interface Sink { fun onBytes(data:ByteArray):Boolean }
    class Image(val rgb:ByteArray,val width:Int,val height:Int,val projector:String)

    fun count(text:String):Int {
        if(text.isEmpty()) return 0
        val bytes=text.toByteArray()
        val size=try { nativeCount(bytes) } finally { bytes.fill(0) }
        if(size<0) throw InputError("Metin çok uzun. Daha küçük bir dosya seçin.")
        return size
    }

    fun runModel(prompt:String, maxTokens:Int, threads:Int, thinking:Boolean, images:List<Image>,
                 context:Int, temperature:Float, partial:((String,Int)->Unit)?):String {
        require(images.size<=4)
        var tokens=0
        val sink=partial?.let { emit -> Sink { data ->
            tokens++
            val text=try { data.decodeToString(throwOnInvalidSequence=true) }
                catch (_:CharacterCodingException) { null }
                finally { data.fill(0) }
            if(text!=null) emit(text,tokens)
            false
        } }
        val input=prompt.toByteArray()
        val projector=images.firstOrNull()?.projector
        val utf8=try { nativeGenerate(input,maxTokens,threads,thinking,sink,
            if(projector==null) null else images.map { it.rgb }.toTypedArray(),
            images.flatMap { listOf(it.width,it.height) }.toIntArray(),projector?.toByteArray(),context,temperature)
        } finally { input.fill(0) } ?: return ""
        return try { utf8.decodeToString().trimEnd('\uFFFD').trim() } finally { utf8.fill(0) }
    }

    private external fun nativeLoad(path:ByteArray):Boolean
    private external fun nativeCount(bytes:ByteArray):Int
    private external fun nativeGenerate(prompt:ByteArray,maxTokens:Int,threads:Int,thinking:Boolean,sink:Sink?,
        rgb:Array<ByteArray>?,dimensions:IntArray?,projector:ByteArray?,context:Int,temperature:Float):ByteArray?
    external fun cancel()
    external fun close()
}
