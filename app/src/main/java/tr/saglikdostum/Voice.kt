package tr.saglikdostum

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.roundToInt

/** Blocking local synthesis. Call on a worker. Each result is mono PCM16 at 22,050 Hz. */
object Voice {
    init { System.loadLibrary("sdvoice") }
    private external fun initEngine(path: ByteArray): Boolean
    private external fun speak(utf8: ByteArray, rate: Int): ShortArray?
    private external fun phonemes(utf8: ByteArray): ByteArray?
    private external fun shutdown()

    private val timed=TimedSpeech()
    private var ready = false
    private var session: OrtSession? = null
    private var symbols: Map<String, Long> = emptyMap()
    @Volatile private var failedAt: Long? = null

    private fun voiceFile(context: Context) = File(context.filesDir, "dfki.onnx")

    // The offline installer checks SHA-256 before atomic replacement in private storage.
    fun highQuality(context: Context): Boolean {
        val file = voiceFile(context)
        return file.length() == 63221984L && file.lastModified() != failedAt
    }

    private fun start(context: Context) {
        if (ready) return
        val root = File(context.noBackupFilesDir, "speech-212928b")
        val files = listOf(
            "intonations", "phontab", "phondata", "phonindex", "tr_dict", "en_dict",
            "lang/trk/tr", "lang/gmw/en", "voices/!v/m3"
        )
        for (name in files) {
            val path = "espeak-ng-data/$name"
            val target = File(root, path)
            if (target.isFile && target.length() > 0) continue
            target.parentFile?.mkdirs()
            val tmp = File(root, "install.tmp")
            context.assets.open("voice/$path").use { stream ->
                tmp.outputStream().use { stream.copyTo(it) }
            }
            check(tmp.renameTo(target))
        }
        check(initEngine(root.absolutePath.toByteArray())) { "Türkçe ses motoru açılamadı." }
        ready = true
    }

    var fallbackUsed = false
        private set

    @JvmOverloads
    @Synchronized
    fun synth(context: Context, text: String, speed: Float, speaker: Speaker = Speaker.EGE): ShortArray {
        fallbackUsed = false
        val clean = text.replace(Regex("[\\p{Cc}\\s]+"), " ").trim()
        if (clean.isEmpty()) return ShortArray(0)
        start(context)
        val ratio = if (speed.isFinite()) speed.coerceIn(0.7f, 1.2f) else 0.9f
        val pieces = mutableListOf<ShortArray>()
        var from = 0
        while (from < clean.length) {
            val end = if (clean.length - from <= 160) clean.length else {
                val space = clean.lastIndexOf(' ', from + 160)
                if (space > from) space else from + 160
            }
            val bytes = clean.substring(from, end).trim().toByteArray()
            // Only this caller touches eSpeak. The ONNX worker never holds the eSpeak lock.
            val pcm=if(fallbackUsed) null else if(speaker!=Speaker.DFKI) {
                timed.render {
                    try { Seslen.speak(context,bytes.decodeToString(),ratio,speaker) }
                    catch(_:Exception) { Seslen.close();null }
                }
            } else if(highQuality(context)) {
                val ids=runCatching { encode(context,bytes) }.getOrNull()
                if(ids==null) null else timed.render {
                    try { neural(context,ids,ratio) }
                    catch(_:Exception) { fallback(context) }
                }
            } else null
            if (pcm == null) fallbackUsed = true
            pieces += pcm ?: checkNotNull(speak(bytes, (170 * ratio).roundToInt())) {
                "Ses oluşturulamadı."
            }
            from = if (end < clean.length && clean[end] == ' ') end + 1 else end
        }
        if (pieces.size == 1) return pieces.first()
        val joined = ShortArray(pieces.sumOf { it.size })
        var at = 0
        for (part in pieces) {
            part.copyInto(joined, at)
            at += part.size
            part.fill(0)
        }
        return joined
    }

    private fun fallback(context: Context): ShortArray? {
        failedAt = voiceFile(context).lastModified()
        session?.close()
        session = null
        return null
    }

    private fun encode(context: Context, text: ByteArray): LongArray {
        if (symbols.isEmpty()) {
            symbols = context.assets.open("voice/ipa.tsv").bufferedReader().useLines { lines ->
                lines.associate { it.substringBefore('\t') to it.substringAfter('\t').toLong() }
            }
        }
        val ipa = checkNotNull(phonemes(text)).decodeToString().trim()
        val clean = Normalizer.normalize(ipa.replace(Regex("\\([^)]*\\)"), ""), Normalizer.Form.NFD)
        val ids = mutableListOf(1L, 0L)
        var i = 0
        while (i < clean.length) {
            // Piper 1.5 gives some vowel pairs a single ID.
            val pair = if (i + 1 < clean.length) symbols[clean.substring(i, i + 2)] else null
            val token = pair ?: symbols[clean[i].toString()]
            i += if (pair == null) 1 else 2
            if (token == null) continue
            ids.add(token)
            ids.add(0L)
        }
        check(ids.size > 2)
        ids.add(2L)
        return ids.toLongArray()
    }

    private fun neural(context: Context, ids: LongArray, speed: Float): ShortArray {
        val env = OrtEnvironment.getEnvironment()
        val engine = session ?: OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(2)
            options.setInterOpNumThreads(1)
            options.setCPUArenaAllocator(false)
            options.setMemoryPatternOptimization(false)
            env.createSession(voiceFile(context).absolutePath, options)
        }.also { session = it }
        val n = ids.size.toLong()
        val scales = floatArrayOf(0.5f, 1f / speed, 0.333f)
        OnnxTensor.createTensor(env, LongBuffer.wrap(ids), longArrayOf(1, n)).use { input ->
            OnnxTensor.createTensor(env, longArrayOf(n)).use { length ->
                OnnxTensor.createTensor(env, FloatBuffer.wrap(scales), longArrayOf(3)).use { params ->
                    val args = mapOf("input" to input, "input_lengths" to length, "scales" to params)
                    engine.run(args).use { result ->
                        val wave = (result[0] as OnnxTensor).floatBuffer
                        val count = wave.remaining()
                        check(count in 1..(90 * 22050))
                        var peak = 0f
                        for (i in 0 until count) peak = maxOf(peak, abs(wave.get(i)))
                        check(peak.isFinite() && peak > 0.0001f)
                        val gain = 30000f / peak.coerceAtLeast(0.1f)
                        return ShortArray(count) { (wave.get(it) * gain).roundToInt().toShort() }
                    }
                }
            }
        }
    }

    @Synchronized
    fun close() {
        timed.afterRendering {
            Seslen.close()
            session?.close()
            session = null
            failedAt = null
        }
        if (ready) shutdown()
        ready = false
    }
}
