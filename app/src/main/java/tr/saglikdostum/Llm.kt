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
    fun generate(prompt: String, maxTokens: Int, threads: Int): String {
        if (prompt.isBlank() || prompt.length > 16384 || maxTokens <= 0) return ""
        val utf8 = nativeGenerate(prompt.toByteArray(Charsets.UTF_8), maxTokens, threads) ?: return ""
        return try {
            utf8.decodeToString(throwOnInvalidSequence = true).trim()
        } catch (_: CharacterCodingException) {
            ""
        } finally {
            utf8.fill(0)
        }
    }

    private external fun nativeLoad(path: ByteArray): Boolean
    private external fun nativeGenerate(prompt: ByteArray, maxTokens: Int, threads: Int): ByteArray?
    external fun cancel()
    external fun close()
}
