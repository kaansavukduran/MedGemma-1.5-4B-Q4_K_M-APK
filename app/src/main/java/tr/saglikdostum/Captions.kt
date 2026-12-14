package tr.saglikdostum

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipInputStream

/** Live text. Dur explicitly submits the visible snapshot. Automatic submission uses Whisper. */
class Captions(context:Context, private val text:(String)->Unit, private val unavailable:()->Unit) {
    private external fun open(dir:String):Long
    private external fun feed(handle:Long, samples:ShortArray):ByteArray?
    private external fun close(handle:Long)
    private val frame=ShortArray(3200)
    private var offset=0
    private val queued=AtomicInteger()
    @Volatile private var closed=false
    @Volatile private var failed=false
    private var handle=0L
    private var complete=""
    private var previous=""
    private fun attempt(block:()->Unit) {
        if(closed || failed) return
        try { block() } catch(t:Throwable) {
            if(t !is Exception && t !is LinkageError && t !is OutOfMemoryError) throw t
            failed=true
            if(!closed) unavailable()
        }
    }
    init {
        worker.execute {
            attempt {
                System.loadLibrary("captions")
                val dir=install(context)
                if(!closed) {
                    handle=open(dir.absolutePath)
                    check(handle!=0L)
                }
            }
        }
    }
    // Never block AudioRecord on model startup or decoding.
    fun push(pcm:ShortArray) {
        if(closed || failed) return
        pcm.copyInto(frame,offset)
        offset+=pcm.size
        if(offset<frame.size) return
        offset=0
        if(queued.get()>=30) {
            failed=true
            unavailable()
            return
        }
        val copy=frame.copyOf()
        queued.incrementAndGet()
        worker.execute {
            try {
                attempt {
                    val data=checkNotNull(feed(handle,copy))
                    val json=JSONObject(data.decodeToString())
                    if(json.has("text")) complete=(complete+" "+json.optString("text")).trim()
                    val draft=(complete+" "+json.optString("partial")).trim()
                    if(!closed && !failed && draft.isNotEmpty() && draft!=previous) {
                        previous=draft
                        text(draft)
                    }
                }
            } finally { copy.fill(0);queued.decrementAndGet() }
        }
    }
    fun finish() {
        closed=true
        frame.fill(0)
        worker.execute { if(handle!=0L) close(handle) }
    }
    companion object {
        private val worker=Executors.newSingleThreadExecutor()
        private fun install(c:Context):File {
            val dir=File(c.noBackupFilesDir,"vosk-tr-8c8d07ce")
            if(dir.isDirectory) return dir
            val tmp=File(c.noBackupFilesDir,"vosk-tr.tmp")
            tmp.mkdirs()
            ZipInputStream(c.assets.open("live-tr.zip").buffered()).use { zip ->
                while(true) {
                    val entry=zip.nextEntry ?: break
                    if(entry.isDirectory) continue
                    val f=File(tmp,entry.name.removePrefix("vosk-model-small-tr-0.3/"))
                    check(f.canonicalPath.startsWith(tmp.canonicalPath+File.separator))
                    f.parentFile?.mkdirs()
                    f.outputStream().use { zip.copyTo(it) }
                }
            }
            check(File(tmp,"final.mdl").length()==13304273L && tmp.renameTo(dir))
            return dir
        }
    }
}
