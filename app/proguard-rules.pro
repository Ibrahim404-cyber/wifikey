# WiFi Key — release build is not minified (isMinifyEnabled = false),
# so these rules are placeholders for future minified builds.
-keepattributes *Annotation*, SourceFile, LineNumberTable
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**
