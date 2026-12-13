package tr.saglikdostum

import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicBoolean

/** Native inference may outlive a timeout. Never queue more speech or play a late result. */
internal class TimedSpeech(private val timeoutMs:Long=4000) {
    // Let native calls finish on orderly JVM shutdown. Retire the thread when idle.
    private val executor=ThreadPoolExecutor(1,1,2,TimeUnit.SECONDS,LinkedBlockingQueue(),
        ThreadFactory { task -> Thread(task,"LocalSpeech").apply { isDaemon=false } }
    ).apply { allowCoreThreadTimeOut(true) }
    private val busy=AtomicBoolean()
    fun render(block:()->ShortArray?):ShortArray? {
        if(!busy.compareAndSet(false,true)) return null
        val reply=CompletableFuture<ShortArray?>()
        executor.execute {
            val samples=try { block() }
                catch(_:Exception) { null }
                catch(_:LinkageError) { null }
                catch(_:OutOfMemoryError) { null }
                finally { busy.set(false) }
            if(!reply.complete(samples)) samples?.fill(0)
        }
        return try { reply.get(timeoutMs,TimeUnit.MILLISECONDS) }
        catch(_:TimeoutException) {
            if(!reply.complete(null)) reply.getNow(null)?.fill(0)
            null
        }
    }
    // Close ONNX sessions only after any in-flight native calls finish.
    fun afterRendering(action:()->Unit) { executor.execute(action) }
}
