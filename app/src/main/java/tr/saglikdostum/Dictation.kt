package tr.saglikdostum

import android.app.Application

/** Owned by one press of Konuş. A blank snapshot means Dur arrived before live text. */
internal class Dictation {
    @Volatile private var snapshot:String?=null
    val finished get()=snapshot!=null
    fun finish(visible:String) {
        // Only the UI thread writes. Never replace a snapshot with a late caption.
        if(!finished) snapshot=visible.trim()
    }
    fun question(decode:()->String):String {
        snapshot?.takeIf { it.isNotBlank() }?.let { return it }
        val decoded=decode()
        return snapshot?.takeIf { it.isNotBlank() } ?: decoded
    }
}

internal fun interface Microphone {
    fun record(app:Application, silenceMs:Int?, request:Dictation, valid:()->Boolean,
               caption:(String)->Unit, unavailable:()->Unit, level:(Float)->Unit, speech:()->Unit):FloatArray
}

internal object PhoneMicrophone:Microphone {
    override fun record(app:Application, silenceMs:Int?, request:Dictation, valid:()->Boolean,
                        caption:(String)->Unit, unavailable:()->Unit, level:(Float)->Unit, speech:()->Unit):FloatArray {
        if(request.finished || !valid()) return FloatArray(0)
        Hearing.reset()
        if(request.finished || !valid()) return FloatArray(0)
        val captions=Captions(app,caption,unavailable)
        return try { Hearing.listen(silenceMs,captions,{ request.finished },level,speech) }
        finally { captions.finish() }
    }
}
