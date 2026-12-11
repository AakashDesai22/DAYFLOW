-keepattributes *Annotation*
-keep class com.dayflow.app.domain.model.** { *; }
-keep class com.dayflow.app.data.local.entity.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <init>(...);
}
