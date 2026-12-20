package regression
import android.content.Context
import androidx.datastore.preferences.core.Gate
import kotlinx.coroutines.*
import nl.jelle.radiomuziek.podcast.*
import java.io.File
import nl.jelle.radiomuziek.recording.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList

fun ep(id:String)=PodcastEpisode(id,"show","Show","Episode $id","","",audioUrl="http://example.invalid/$id.mp3",localUri="content://probe/$id")
fun context(root:File)=Context(root.also{it.mkdirs()})
suspend fun podcastAtomic(root:File)=coroutineScope {
 val c=context(root); val repo=PodcastRepository(c)
 val gate=Gate(); c.testStore.beforeEdit=gate
 val a=async(CoroutineName("held")){repo.saveDownloadedEpisode(ep("a"))}
 gate.entered.await()
 repo.saveDownloadedEpisode(ep("b"))
 gate.release.complete(Unit); a.await(); c.testStore.beforeEdit=null
 val ids=PodcastRepository(c).getDownloadedEpisodes().map{it.id}.toSet()
 check(ids==setOf("a","b")){"add/add persisted expected=[a,b] actual=$ids"}
 check(repo.getDownloadedEpisodesMap().keys==ids){"cache must equal committed state"}
 println("PASS podcast add/add persisted=$ids")
}
suspend fun interleave(c:Context, first:suspend()->Unit, second:suspend()->Unit)=coroutineScope {
 val gate=Gate(); c.testStore.beforeEdit=gate
 val a=async(CoroutineName("held")){first()}; gate.entered.await()
 val b=async{second()}; delay(100)
 gate.release.complete(Unit); awaitAll(a,b); c.testStore.beforeEdit=null
}
suspend fun podcastDelete(root:File) {
 val c=context(root); val repo=PodcastRepository(c); repo.saveDownloadedEpisode(ep("remove"))
 val snapshot=repo.getDownloadedEpisodesMap()
 interleave(c,{check(repo.deleteDownloadedEpisode("remove"))},{repo.saveDownloadedEpisode(ep("keep"))})
 val ids=PodcastRepository(c).getDownloadedEpisodes().map{it.id}.toSet()
 check(ids==setOf("keep")){"add/delete expected=[keep] actual=$ids"}
 check(snapshot.keys==setOf("remove")){"previous immutable snapshot changed"}
 check(repo.getDownloadedEpisodesMap().keys==ids)
 c.testStore.failCommit=true
 check(runCatching{repo.saveDownloadedEpisode(ep("rejected"))}.isFailure)
 check(repo.getDownloadedEpisodesMap().keys==ids){"failed commit published ghost"}
 check(!repo.deleteDownloadedEpisode("keep"))
 check(repo.getDownloadedEpisodesMap().keys==ids){"failed delete changed cache"}
 println("PASS podcast add/delete, stable snapshots, failed commit")
}
fun rule(id:String)=RecordingRule(id,"station","Station",mode=RecordingMode.TIMER,startEpochMs=1000,endEpochMs=2000,repeat=RecordingRepeat.ONCE)
suspend fun ruleAtomic(root:File) {
 val c=context(root); val repo=RecordingRepository(c)
 interleave(c,{repo.saveRule(rule("a"))},{repo.saveRule(rule("b"))})
 check(RecordingRepository(c).getAllRules().map{it.id}.toSet()==setOf("a","b")){"rule add/add lost data"}
 interleave(c,{repo.deleteRule("a")},{repo.saveRule(rule("c"))})
 check(repo.getAllRules().map{it.id}.toSet()==setOf("b","c")){"rule add/delete lost data"}
 interleave(c,{repo.toggleRule("b",false)},{repo.saveRule(rule("d"))})
 check(repo.getAllRules().map{it.id}.toSet()==setOf("b","c","d")){"rule toggle/save lost data"}
 check(!repo.getAllRules().first{it.id=="b"}.enabled)
 interleave(c,{repo.saveRule(rule("c").copy(executed=true))},{repo.saveRule(rule("e"))})
 check(repo.getAllRules().map{it.id}.toSet()==setOf("b","c","d","e")){"executed/save lost data"}
 check(repo.getAllRules().first{it.id=="c"}.executed)
 println("PASS rules add/add, add/delete, toggle/save, executed/save")
}
suspend fun wishlistAtomic(root:File) {
 val c=context(root); val repo=WishlistRepository(c)
 fun item(id:String)=WishlistItem(id=id,artist="Artist $id")
 interleave(c,{repo.saveWishlistItem(item("a"))},{repo.saveWishlistItem(item("b"))})
 check(WishlistRepository(c).getWishlistItems().map{it.id}.toSet()==setOf("a","b")){"wishlist add/add lost data"}
 interleave(c,{repo.deleteWishlistItem("a")},{repo.saveWishlistItem(item("c"))})
 check(repo.getWishlistItems().map{it.id}.toSet()==setOf("b","c")){"wishlist add/delete lost data"}
 interleave(c,{repo.toggleWishlistItemEnabled("b")},{repo.saveWishlistItem(item("d"))})
 check(repo.getWishlistItems().map{it.id}.toSet()==setOf("b","c","d")){"wishlist toggle/save lost data"}
 check(!repo.getWishlistItems().first{it.id=="b"}.enabled)
 interleave(c,{repo.recordMatch("b")},{repo.saveWishlistItem(item("e"))})
 check(repo.getWishlistItems().map{it.id}.toSet()==setOf("b","c","d","e")){"wishlist match/save lost data"}
 check(repo.getWishlistItems().first{it.id=="b"}.matchCount==1)
 fun recorded(id:String)=RecordedWishlistFile(id=id,artist="A",title=id,stationName="S",filePath="/$id.mp3",uriString="file:///$id.mp3")
 interleave(c,{repo.addRecordedWishlistFile(recorded("a"))},{repo.addRecordedWishlistFile(recorded("b"))})
 check(repo.getRecordedWishlistFiles().map{it.id}.toSet()==setOf("a","b")){"history add/add lost data"}
 interleave(c,{repo.removeRecordedWishlistFile("a")},{repo.addRecordedWishlistFile(recorded("c"))})
 check(repo.getRecordedWishlistFiles().map{it.id}.toSet()==setOf("b","c")){"history add/delete lost data"}
 println("PASS wishlist add/add, add/delete, toggle/save, match/save; history add/add, add/delete")
}
suspend fun schedulerOrder(root:File)=coroutineScope {
 val c=context(root); val repo=RecordingRepository(c)
 val gate=Gate(); c.testStore.afterCommit=gate
 val a=async(CoroutineName("held")){repo.saveRule(rule("order"))}; gate.entered.await()
 val b=async{repo.deleteRule("order")}; delay(100)
 gate.release.complete(Unit); awaitAll(a,b); c.testStore.afterCommit=null
 check(repo.getAllRules().isEmpty())
 check(!RecordingScheduler.scheduled.containsKey("order")){"stale post-commit schedule overwrote cancellation"}
 println("PASS scheduler side effects match last committed mutation")
}
fun recorded(id:String, path:String="")=RecordedFile(id,"Original","Station",path,"content://media/external/audio/media/$id",0,source=RecordingSource.EXTERNAL)
suspend fun scanSafety(root:File) {
 val c=context(root); android.os.Environment.root=File(root,"public").also{it.mkdirs()}
 val repo=RecordingRepository(c); val db=RecordingDatabaseHelper.getInstance(c)
 val fallback=File(c.getExternalFilesDir("Opnames"),"app.mp3").also{it.writeBytes(byteArrayOf(1,2,3))}
 for(sdk in listOf(28,33)) for(mode in listOf("null","exception","partial","volume","permission","storage","named-volume")) {
   if(mode=="named-volume" && sdk<29) continue
   android.os.Build.VERSION.SDK_INT=sdk
   db.getAll().forEach{db.deleteById(it.id)}
   val external=recorded("42").copy(customTitle="User title",uriString=if(mode=="named-volume") "content://media/detached-card/audio/media/42" else recorded("42").uriString)
   db.insertOrUpdate(external)
   c.contentResolver.queryImpl=when(mode) {
     "null" -> {{null}}
     "exception" -> {{throw SecurityException("permission denied")}}
     "partial" -> {{android.database.MapCursor(listOf(mapOf("_id" to 7L,"title" to "Partial","size" to 1L)),failAfter=1)}}
     else -> {{android.database.MapCursor(emptyList())}}
   }
   if(mode=="volume") c.externalAvailable=false
   if(mode=="permission") c.permissionGranted=false
   if(mode=="storage") android.os.Environment.state="unmounted"
   val visible=repo.loadRecordedFiles()
   check(db.getById("42")?.customTitle=="User title"){"$mode discovery discarded customTitle"}
   check(visible.any{it.id=="42"}){"$mode discovery hid retained records"}
   c.externalAvailable=true; c.permissionGranted=true; android.os.Environment.state=android.os.Environment.MEDIA_MOUNTED
   c.contentResolver.queryImpl={android.database.MapCursor(listOf(mapOf("_id" to 42L,"title" to "Restored","size" to 1L)))}
   repo.loadRecordedFiles()
   check(db.getById("42")?.customTitle=="User title"){"$mode restore lost title"}
   println("PASS SDK=$sdk $mode discovery preserves customTitle through restore")
 }
 db.getAll().forEach{db.deleteById(it.id)}
 val gone=File(c.getExternalFilesDir("Opnames"),"gone.mp3").also{it.writeBytes(byteArrayOf(1))}
 db.insertOrUpdate(recorded("gone",gone.absolutePath).copy(uriString=android.net.Uri.fromFile(gone).toString()))
 check(gone.delete())
 c.contentResolver.queryImpl={android.database.MapCursor(emptyList())}
 repo.loadRecordedFiles()
 check(db.getById("gone")==null){"complete discovery retained genuinely deleted file"}
 fallback.delete()
 db.insertOrUpdate(recorded("last"))
 repo.loadRecordedFiles()
 check(db.getAll().any { it.id == "last" }) { "ambiguous merged-volume alias must be retained" }
 check(!repo.discoveryStatus.value.complete) { "ambiguous merged-volume alias must make discovery incomplete" }
 println("PASS complete scan refuses to prune a legacy merged-volume alias")
}
suspend fun scanPaths(root:File) {
 val c=context(root); val repo=RecordingRepository(c); val db=RecordingDatabaseHelper.getInstance(c)
 android.os.Environment.root=File(root,"public").also{it.mkdirs()}
 android.os.Environment.state=android.os.Environment.MEDIA_MOUNTED
 c.contentResolver.queryImpl={android.database.MapCursor(emptyList())}
 val failures=mutableListOf<String>()
 for(sdk in listOf(28,33)) {
   android.os.Build.VERSION.SDK_INT=sdk
   val paths=linkedMapOf(
     "relative" to "Music/Opnames/deleted.mp3",
     "internal" to File(c.filesDir,"Opnames/deleted.mp3").absolutePath,
     "cache" to File(c.cacheDir,"scratch/deleted.mp3").absolutePath)
   for((kind,path) in paths) {
     db.getAll().forEach{db.deleteById(it.id)}
     check(android.os.Environment.getExternalStorageState(File(path))==android.os.Environment.MEDIA_UNKNOWN){"fixture must classify $kind as non-volume"}
     db.insertOrUpdate(recorded("gone-$kind",path).copy(customTitle="Kept until complete",uriString=if(kind=="relative") "content://media/external/audio/media/90" else android.net.Uri.fromFile(File(path)).toString()))
     val visible=repo.loadRecordedFiles()
     val status=repo.discoveryStatus.value
     if (kind == "relative" && sdk >= 29) {
       if (status.complete || visible.isEmpty() || db.getAll().isEmpty()) failures.add("SDK=$sdk $kind empty discovery: ambiguous merged URI must retain record; complete=${status.complete} issues=${status.issues}")
       else println("PASS SDK=$sdk $kind ambiguous merged URI retains record")
     } else if(!status.complete || visible.isNotEmpty() || db.getAll().isNotEmpty()) failures.add("SDK=$sdk $kind empty discovery: complete=${status.complete} issues=${status.issues} remaining=${db.getAll().map{it.id}}")
     else println("PASS SDK=$sdk $kind complete empty discovery prunes last record")
   }
   // A detached secondary volume must not poison primary availability, but
   // must still retain its records. Relative paths also retain via named URI.
   for(kind in if(sdk>=29) listOf("absolute-external","relative-named-volume") else listOf("absolute-external")) {
     db.getAll().forEach{db.deleteById(it.id)}
     val mount=File(root,"detached-card")
     android.os.Environment.registerExternalRoot(mount,"unmounted")
     val path=if(kind=="absolute-external") File(mount,"Opnames/gone.mp3").absolutePath else "Music/Opnames/gone.mp3"
     db.insertOrUpdate(recorded("offline",path).copy(customTitle="Offline title",uriString=if(kind=="absolute-external") android.net.Uri.fromFile(File(path)).toString() else "content://media/detached-card/audio/media/91"))
     repo.loadRecordedFiles()
     check(!repo.discoveryStatus.value.complete && db.getById("offline")?.customTitle=="Offline title"){"SDK=$sdk $kind must retain offline metadata"}
     println("PASS SDK=$sdk $kind incomplete discovery retains custom title")
   }
 }
 check(failures.isEmpty()){failures.joinToString("\n")}
}
suspend fun parserStress(root:File) {
 val dates=listOf(
   "Tue, 31 Jan 2017 00:00:00 +0100" to 1485817200000L,
   "31 Jan 2017 00:00:00 +0100" to 1485817200000L,
   "Tue, 31 Jan 2017 00:00:00 CET" to 1485817200000L,
   "Wed, 01 Feb 2017 01:00:00 +0100" to 1485907200000L,
   "Mon, 19 Jan 2026 10:00:00 +0200" to 1768809600000L,
   "Sat, 19 Dec 2026 07:15:00 -0500" to 1797682500000L)
 val wrong=java.util.concurrent.atomic.AtomicInteger()
 val pool=java.util.concurrent.Executors.newFixedThreadPool(8)
 try {
   pool.invokeAll((0 until 8).map { worker -> java.util.concurrent.Callable {
     repeat(2000) { i ->
       val (date,expected)=dates[(i+worker)%dates.size]
       val rss="<rss><channel><item><pubDate>$date</pubDate><enclosure url='http://example.invalid/audio'/></item></channel></rss>"
       val actual=PodcastFeedParser.parse(rss.byteInputStream(),"stress").episodes.single().pubDateEpochMs
       if(actual!=expected) wrong.incrementAndGet()
     }
   } }).forEach{it.get()} // exceptions are failures, never silently skipped
 } finally {pool.shutdown()}
 println("RSS_STRESS threads=8 parses=16000 wrong_epochs=${wrong.get()}")
 check(wrong.get()==0){"parallel RSS epochs must exactly match constants"}
 check(PodcastFeedParser.parsePubDate("not-a-date").second==0L)
 check(PodcastFeedParser.parsePubDate("")== ("" to 0L))
 println("PASS RSS exact epochs and invalid-date fallback")
}
suspend fun feedLimits(root:File) {
 val c=context(root)
 val server=com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1",0),0)
 val requests=java.util.concurrent.atomic.AtomicInteger()
 val feed="<rss><channel><title>Fixture</title>"+(1..80).joinToString(""){"<item><title>Ep $it</title><guid>ep$it</guid><enclosure url='http://example.invalid/$it.mp3'/></item>"}+"</channel></rss>"
 server.createContext("/feed") { exchange ->
   requests.incrementAndGet(); val body=feed.toByteArray(); exchange.sendResponseHeaders(200,body.size.toLong())
   exchange.responseBody.use{it.write(body)}; exchange.close()
 }
 server.start()
 try {
   val url="http://127.0.0.1:${server.address.port}/feed"
   for(shortFirst in listOf(true,false)) for(flow in listOf(true,false)) {
     val show=Podcast("fixture_${shortFirst}_$flow","Fixture","","",url)
     var repo=PodcastRepository(c)
     suspend fun query(limit:Int,force:Boolean=false):List<PodcastEpisode> {
       if(!flow) return repo.fetchEpisodes(show,force,limit)
       val results=repo.getEpisodesFlow(show,force,limit).toList()
       check(results.all{it.episodes.size<=limit}){"flow emitted too many episodes for limit=$limit"}
       check(results.none{it.error!=null}){"unexpected feed error"}
       return results.last().episodes
     }
     val before=requests.get()
     val first=if(shortFirst) 30 else 250
     val second=if(shortFirst) 250 else 30
     check(query(first).size==minOf(first,80))
     check(query(second).size==minOf(second,80)){"memory $first->$second violated limit/capacity"}
     repo=PodcastRepository(c) // disk cache, not the previous memory entry
     val actual=query(second).size
     check(actual==minOf(second,80)){"disk $first->$second expected=${minOf(second,80)} actual=$actual"}
     check(query(30,true).size==30){"forced short query exceeded maxEpisodes"}
     repo=PodcastRepository(c)
     check(query(250).size==80){"forced short refresh shrank full disk cache"}
     println("PASS feed ${if(flow) "flow" else "fetch"} $first->$second and disk restart; requests=${requests.get()-before}")
   }
   val show=Podcast("limits","Limits","","",url)
   val repo=PodcastRepository(c)
   check(repo.fetchEpisodes(show,maxEpisodes=1).size==1)
   check(repo.fetchEpisodes(show,maxEpisodes=0).size==80){"non-positive maxEpisodes must remain unlimited"}
   check(repo.fetchEpisodes(show,maxEpisodes=30).size==30)
   println("PASS feed maxEpisodes=1/0/30 contract")
   val shared=Podcast("shared-snapshot","Shared","","",url)
   val older=PodcastRepository(c)
   check(older.fetchEpisodes(shared,maxEpisodes=30).size==30)
   check(PodcastRepository(c).fetchEpisodes(shared,maxEpisodes=250).size==80)
   check(older.fetchEpisodes(shared,forceRefresh=true,maxEpisodes=30).size==30)
   val diskInventory=org.json.JSONObject(File(c.cacheDir,"podcast_feed_cache/feed_shared-snapshot.json").readText()).getJSONArray("episodes").length()
   check(diskInventory==80){"old instance's short refresh shrank disk inventory: expected=80 actual=$diskInventory"}
   val afterOldRefresh=PodcastRepository(c).fetchEpisodes(shared,maxEpisodes=250).size
   check(afterOldRefresh==80){"old instance's short refresh polluted disk capacity: expected=80 actual=$afterOldRefresh"}
   println("PASS older instance cannot shrink a larger shared disk cache")
   server.removeContext("/feed")
   server.createContext("/feed"){it.sendResponseHeaders(503,-1);it.close()}
   for(limit in listOf(1,30,0,-1)) {
     val cachedFallback=repo.fetchEpisodes(show,forceRefresh=true,maxEpisodes=limit)
     check(cachedFallback.size==if(limit>0) minOf(limit,80) else 80)
     val cachedResults=repo.getEpisodesFlow(show,forceRefresh=true,maxEpisodes=limit).toList()
     check(cachedResults.last().error!=null)
     check(cachedResults.all{it.episodes.size==if(limit>0) minOf(limit,80) else 80})
   }
   val localOnly=Podcast("local-fallback","Local","","",url)
   repeat(40){repo.saveDownloadedEpisode(ep("local-$it").copy(podcastId=localOnly.id))}
   check(repo.fetchEpisodes(localOnly,maxEpisodes=30).size==30)
   val localResult=repo.getEpisodesFlow(localOnly,maxEpisodes=30).toList().single()
   check(localResult.error!=null && localResult.episodes.size==30)
   println("PASS cached and download-only HTTP503 fallback bounds, including unlimited 0/-1")
 } finally {server.stop(0)}
}
suspend fun feedParallel(root:File)=coroutineScope {
 val c=context(root)
 val server=com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1",0),0)
 val executor=java.util.concurrent.Executors.newCachedThreadPool(); server.executor=executor
 val entered=java.util.concurrent.CountDownLatch(1); val release=java.util.concurrent.CountDownLatch(1)
 fun respond(exchange:com.sun.net.httpserver.HttpExchange) {
   val body="<rss><channel><item><title>A</title><enclosure url='http://example.invalid/a'/></item></channel></rss>".toByteArray()
   exchange.sendResponseHeaders(200,body.size.toLong()); exchange.responseBody.use{it.write(body)}; exchange.close()
 }
 server.createContext("/slow"){entered.countDown(); check(release.await(10,java.util.concurrent.TimeUnit.SECONDS)); respond(it)}
 server.createContext("/fast"){respond(it)}
 server.start()
 val repo=PodcastRepository(c); val url="http://127.0.0.1:${server.address.port}"
 val slow=async(Dispatchers.IO){repo.fetchEpisodes(Podcast("slow","Slow","","","$url/slow"))}
 try {
   check(withContext(Dispatchers.IO){entered.await(5,java.util.concurrent.TimeUnit.SECONDS)})
   val fast=withTimeout(1500){repo.fetchEpisodes(Podcast("fast","Fast","","","$url/fast"))}
   check(fast.size==1)
   println("PASS unrelated feed remains responsive during blocked feed")
 } finally {release.countDown(); slow.await(); server.stop(0); executor.shutdownNow()}
}
fun main(args:Array<String>)=runBlocking {
 val root=File(args[1]).also{it.mkdirs()}
 val tests=linkedMapOf<String,suspend(File)->Unit>("podcast-atomic" to ::podcastAtomic,"podcast-delete" to ::podcastDelete,"rules" to ::ruleAtomic,"wishlist" to ::wishlistAtomic,"scheduler" to ::schedulerOrder,"receiver" to ::receiverRaces,"scan" to ::scanSafety,"scan-paths" to ::scanPaths,"scan-origin" to ::scanOrigin,"scan-origin-migration" to ::scanOriginMigration,"scan-origin-missing" to ::scanOriginMissing,"parser" to ::parserStress,"feeds" to ::feedLimits,"feed-parallel" to ::feedParallel)
 val selected=if(args[0]=="all") tests else tests.filterKeys{it==args[0]}
 check(selected.isNotEmpty())
 var failures=0
 for((name,test) in selected) try { withTimeout(20000){test(File(root,name))} } catch(e:Throwable) { failures++; println("FAIL $name: $e"); e.printStackTrace() }
 println("SUITE groups=${selected.size} failed=$failures")
 check(failures==0){"$failures failed regression groups"}
}
