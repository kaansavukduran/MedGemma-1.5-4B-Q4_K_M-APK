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

    /** Empty on cancellation, invalid model/input, or unsuccessful inference. */
    fun generate(prompt: String, maxTokens: Int, threads: Int): String =
        generate(prompt, maxTokens, threads, false, null)

    fun interface Sink { fun onBytes(data: ByteArray):Boolean }

    fun generate(prompt: String, maxTokens: Int, threads: Int, thinking: Boolean, partial: ((String) -> Unit)?): String =
        generate(prompt,maxTokens,threads,thinking,null,partial)

    class Image(val rgb:ByteArray,val width:Int,val height:Int,val projector:String)
    fun generate(prompt:String,maxTokens:Int,threads:Int,thinking:Boolean,image:Image?,partial:((String)->Unit)?):String =
        generate(prompt,maxTokens,threads,thinking,image,0,partial)

    fun generate(prompt:String,maxTokens:Int,threads:Int,thinking:Boolean,image:Image?,sentences:Int,partial:((String)->Unit)?):String {
        if (prompt.isBlank() || prompt.length > 16384 || maxTokens <= 0) return ""
        val sink = partial?.let { emit -> Sink { bytes ->
            val text = try { bytes.decodeToString(throwOnInvalidSequence = true) }
                catch (_: CharacterCodingException) { null }
                finally { bytes.fill(0) }
            if (text != null) emit(text)
            text!=null && sentences>0 && Answers.complete(text,sentences)
        } }
        val utf8 = nativeGenerate(prompt.toByteArray(Charsets.UTF_8), maxTokens, threads, thinking, sink,
            image?.rgb,image?.width ?: 0,image?.height ?: 0,image?.projector?.toByteArray()) ?: return ""
        return try {
            utf8.decodeToString(throwOnInvalidSequence = true).trim()
        } catch (_: CharacterCodingException) {
            ""
        } finally {
            utf8.fill(0)
        }
    }

    private external fun nativeLoad(path: ByteArray): Boolean
    private external fun nativeGenerate(prompt: ByteArray, maxTokens: Int, threads: Int, thinking: Boolean, sink: Sink?, rgb:ByteArray?, width:Int, height:Int, projector:ByteArray?): ByteArray?
    external fun cancel()
    external fun close()
}
