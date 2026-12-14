package tr.saglikdostum

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import java.nio.charset.CharacterCodingException
import kotlin.math.sqrt

/** One recording per reset, with listen and transcribe called on the same serial worker. */
object Hearing {
    private const val RATE = 16_000
    private const val FRAME_MS = 20
    private const val FRAME = RATE * FRAME_MS / 1000
    private const val MAX_SAMPLES = RATE * 106
    private const val WAIT_SAMPLES = RATE * 10

    init { System.loadLibrary("sdasr") }

    // Odd generations are inactive. Invalidate in-flight work before starting a new turn.
    @Volatile private var generation = 1L
    private external fun nativeInvalidate(next: Long)
    private external fun nativeDecode(path: String, samples: FloatArray, id: Long): ByteArray?

    @Synchronized fun reset() = changeGeneration((generation or 1L) + 1L)
    @Synchronized fun cancel() = changeGeneration(generation or 1L)

    private fun changeGeneration(next: Long) {
        nativeInvalidate(next)
        generation = next
    }

    /** RECORD_AUDIO permission must already be granted by the calling activity. */
    @SuppressLint("MissingPermission")
    fun listen(silenceMs: Int?, captions:Captions, finished:()->Boolean, level:(Float)->Unit, onSpeech: () -> Unit): FloatArray {
        val id = generation
        if (id and 1L != 0L) return FloatArray(0)
        val mono = AudioFormat.CHANNEL_IN_MONO
        val format = AudioFormat.ENCODING_PCM_16BIT
        val minBytes = AudioRecord.getMinBufferSize(RATE, mono, format)
        check(minBytes > 0) { "16 kHz mono audio unavailable" }
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, mono, format,
            maxOf(minBytes * 2, FRAME * 2 * 10)
        )
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "Microphone unavailable" }
            if (generation != id || finished()) return FloatArray(0)
            recorder.startRecording()
            check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Microphone busy" }
            return capture(recorder, silenceMs, id, captions, finished, level, onSpeech)
        } finally {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
            } finally {
                recorder.release()
            }
        }
    }

    private fun capture(recorder: AudioRecord, silenceMs: Int?, id: Long, captions:Captions, finished:()->Boolean, level:(Float)->Unit, onSpeech: () -> Unit): FloatArray {
        val raw = ShortArray(FRAME)
        val audio = FloatArray(MAX_SAMPLES)
        val pauseSamples = silenceMs?.coerceIn(500, 6000)?.times(RATE / 1000)
        var total = 0
        var offset = 0
        var start = -1
        var lastVoice = 0
        var voiceFrames = 0
        var burst = 0
        var noise = 40.0
        var lastData = SystemClock.elapsedRealtime()
        try {
            // Nonblocking reads let cancel() stop even when Android stops delivering audio.
            while (generation == id && total + FRAME <= MAX_SAMPLES) {
                if (finished()) {
                    // Dur is not cancellation. Preserve the recorded prefix for Whisper
                    // if captions have not caught up. Pad short clips with silence.
                    if (start < 0 || voiceFrames < 2 || generation != id) return FloatArray(0)
                    for (i in 0 until offset) audio[total++] = raw[i] / 32768f
                    return audio.copyOfRange(start,total).let { clip ->
                        if (clip.size >= RATE) clip
                        else clip.copyOf(RATE).also { clip.fill(0f) }
                    }
                }
                val n = recorder.read(raw, offset, FRAME - offset, AudioRecord.READ_NON_BLOCKING)
                check(n >= 0) { "AudioRecord read failed ($n)" }
                if (n == 0) {
                    check(SystemClock.elapsedRealtime() - lastData < 2500) { "Microphone stalled" }
                    Thread.sleep(8)
                    continue
                }
                lastData = SystemClock.elapsedRealtime()
                offset += n
                if (offset < FRAME) continue
                offset = 0
                var energy = 0.0
                for (sample in raw) {
                    audio[total++] = sample / 32768f
                    energy += sample.toDouble() * sample
                }
                val rms = sqrt(energy / FRAME)
                captions.push(raw)
                if(total % (FRAME*5)==0) level((rms/2300.0).toFloat().coerceIn(0f,1f))
                val threshold = maxOf(if (start < 0) 125.0 else 90.0, noise * 2.6)
                if (rms > threshold) {
                    burst++
                    if (start < 0 && burst >= 5 && id == generation) {
                        // Retain initial soft consonants and reject isolated taps.
                        start = maxOf(0, total - RATE / 2)
                        onSpeech()
                    }
                    if (start >= 0) {
                        lastVoice = total
                        voiceFrames++
                    }
                } else {
                    burst = maxOf(0, burst - 2)
                    noise = (noise * 0.95 + rms * 0.05).coerceIn(15.0, 240.0)
                }
                if (start < 0 && total >= WAIT_SAMPLES) break
                if (start >= 0 && total - start >= RATE * 90 && pauseSamples==null) {
                    throw InputError("90 saniye doldu. Daha kısa konuşun ve Dur’a dokunun.")
                }
                if (start >= 0 && lastVoice - start > RATE * 90) break
                if (pauseSamples!=null && start >= 0 && total - lastVoice >= pauseSamples) {
                    if (voiceFrames < 6 || generation != id) break
                    // Trim waiting time while keeping soft endings and enough input for Whisper.
                    val end = minOf(total, maxOf(start + RATE, lastVoice + RATE / 3))
                    return audio.copyOfRange(start, end)
                }
            }
            // Never send a truncated or cancelled question to the language model.
            return FloatArray(0)
        } finally {
            raw.fill(0)
            audio.fill(0f)
        }
    }

    fun transcribe(modelPath: String, samples: FloatArray): String {
        val id = generation
        if (id and 1L != 0L || samples.isEmpty()) return ""
        val bytes = nativeDecode(modelPath, samples, id) ?: return ""
        return try {
            if (generation != id) return ""
            val text = bytes.decodeToString(throwOnInvalidSequence = true).trim()
            if (text.any { it.isLetterOrDigit() } && generation == id) text else ""
        } catch (_: CharacterCodingException) {
            ""
        } finally {
            bytes.fill(0)
        }
    }
}
