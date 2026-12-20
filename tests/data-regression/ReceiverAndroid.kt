package android.content
class Intent {
 constructor()
 constructor(context:Context, target:Class<*>)
 var action:String?=null
 private val extras=mutableMapOf<String,Any?>()
 fun putExtra(key:String,value:String?):Intent { extras[key]=value; return this }
 fun putExtra(key:String,value:Long):Intent { extras[key]=value; return this }
 fun putExtra(key:String,value:Int):Intent { extras[key]=value; return this }
 fun getStringExtra(key:String)=extras[key] as? String
 fun getLongExtra(key:String,default:Long)=(extras[key] as? Long) ?: default
 fun getIntExtra(key:String,default:Int)=(extras[key] as? Int) ?: default
}
abstract class BroadcastReceiver {
 class PendingResult { @Volatile var finished=false; fun finish(){finished=true} }
 val pendingResults=mutableListOf<PendingResult>()
 fun goAsync()=PendingResult().also{pendingResults.add(it)}
 abstract fun onReceive(context:Context,intent:Intent)
}
