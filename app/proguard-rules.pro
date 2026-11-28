# ProGuard rules for Saving Group (बचत गट)
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
