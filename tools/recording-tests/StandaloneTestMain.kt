package nl.jelle.radiomuziek.recording
import org.junit.runner.*
import org.junit.internal.TextListener
fun main(args: Array<String>) {
    val core = JUnitCore().apply { addListener(TextListener(System.out)) }
    val request = if (args.isEmpty()) Request.aClass(RecordingServiceRegressionTest::class.java)
        else Request.method(RecordingServiceRegressionTest::class.java, args[0])
    val result = core.run(request)
    kotlin.system.exitProcess(if (result.wasSuccessful()) 0 else 1)
}
