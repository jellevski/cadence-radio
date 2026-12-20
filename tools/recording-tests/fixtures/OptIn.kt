package androidx.annotation

/** Boundary annotation only; the standalone harness does not run Android lint. */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.CONSTRUCTOR, AnnotationTarget.PROPERTY)
annotation class OptIn(vararg val markerClass: kotlin.reflect.KClass<*>)
