package tr.saglikdostum

import android.media.*
import android.os.SystemClock

/** Short streaming writes bound cancellation latency. Playback is worker-only. */
interface SpeechOutput {
    fun synth(app:android.content.Context,text:String,ratio:Float,voice:Speaker):ShortArray
    val fallbackUsed:Boolean
    fun play(samples:ShortArray,current:()->Boolean)
    fun stop()
}

class Output:SpeechOutput {
    override fun synth(app:android.content.Context,text:String,ratio:Float,voice:Speaker)=Voice.synth(app,text,ratio,voice)
    override val fallbackUsed get()=Voice.fallbackUsed
    private val lock=Any()
    private var active: AudioTrack?=null
    override fun stop() = synchronized(lock) {
        active?.let { runCatching { it.pause();it.flush() } }
        Unit
    }
    override fun play(samples:ShortArray, current:()->Boolean) {
        if(!current()) return
        require(samples.isNotEmpty())
        val rate=22050
        val size=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT)
        val track=AudioTrack.Builder().setAudioAttributes(attributes)
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(maxOf(size,8192)).setTransferMode(AudioTrack.MODE_STREAM).build()
        try {
            synchronized(lock) {
                if(!current()) return
                active=track
                track.play()
            }
            var offset=0
            while(offset<samples.size && current()) {
                val n=track.write(samples,offset,minOf(1024,samples.size-offset),AudioTrack.WRITE_BLOCKING)
                check(n>0)
                offset+=n
            }
            val deadline=SystemClock.elapsedRealtime()+2000
            while(current() && track.playbackHeadPosition<offset && SystemClock.elapsedRealtime()<deadline) Thread.sleep(15)
        } finally {
            synchronized(lock) {
                active=null
                track.release()
            }
        }
    }
    companion object {
        val attributes:AudioAttributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    }
}
