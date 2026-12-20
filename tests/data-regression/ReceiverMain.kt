package regression
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.internal.MainDispatcherFactory
import kotlin.coroutines.CoroutineContext
// Deterministic queued Main dispatcher, not Android Looper/lifecycle evidence.
object ReceiverMain:MainCoroutineDispatcher() {
 private val queue=java.util.concurrent.ConcurrentLinkedQueue<Runnable>()
 private val running=ThreadLocal.withInitial{false}
 val isRunning get()=running.get()
 override val immediate:MainCoroutineDispatcher get()=this
 override fun dispatch(context:CoroutineContext,block:Runnable){queue.add(block)}
 fun runCurrent(){
   running.set(true)
   try { while(true){val next=queue.poll() ?: break; next.run()} }
   finally {running.set(false)}
 }
}
@OptIn(InternalCoroutinesApi::class)
class ReceiverMainFactory:MainDispatcherFactory {
 override val loadPriority=Int.MAX_VALUE
 override fun createDispatcher(allFactories:List<MainDispatcherFactory>):MainCoroutineDispatcher=ReceiverMain
 override fun hintOnError()="standalone receiver queue"
}
