package androidx.datastore.preferences.core
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
class Key<T>(val name:String)
fun stringPreferencesKey(name:String)=Key<String>(name)
fun booleanPreferencesKey(name:String)=Key<Boolean>(name)
class Preferences(private val values:MutableMap<String,Any> = mutableMapOf()) {
 @Suppress("UNCHECKED_CAST") operator fun <T> get(key:Key<T>):T?=values[key.name] as T?
 operator fun <T:Any> set(key:Key<T>,value:T) { values[key.name]=value }
 fun copy()=Preferences(values.toMutableMap())
}
class Gate { val entered=CompletableDeferred<Unit>(); val release=CompletableDeferred<Unit>() }
class TestStore {
 private val state=MutableStateFlow(Preferences())
 private val mutex=Mutex()
 @Volatile var beforeEdit:Gate?=null
 @Volatile var afterCommit:Gate?=null
 @Volatile var failCommit=false
 @Volatile var receiverRead:Gate?=null
 val data:Flow<Preferences> = flow {
   state.collect { snapshot ->
     val gate=receiverRead
     if(gate!=null && regression.ReceiverMain.isRunning) {
       gate.entered.complete(Unit); gate.release.await()
     }
     emit(snapshot)
   }
 }
 suspend fun editImpl(block:suspend(Preferences)->Unit):Preferences {
   val gate=beforeEdit
   if(currentCoroutineContext()[CoroutineName]?.name=="held" && gate!=null) { gate.entered.complete(Unit); gate.release.await() }
   val committed=mutex.withLock {
     val next=state.value.copy(); block(next)
     if(failCommit) throw java.io.IOException("commit rejected")
     state.value=next; next
   }
   val after=afterCommit
   if(currentCoroutineContext()[CoroutineName]?.name=="held" && after!=null) { after.entered.complete(Unit); after.release.await() }
   return committed
 }
}
suspend fun TestStore.edit(block:suspend(Preferences)->Unit)=editImpl(block)
