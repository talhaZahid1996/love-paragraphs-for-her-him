# R8 rules for the release build (minify + shrinkResources).

# Crashlytics: readable stack traces (the mapping file is uploaded by the Crashlytics plugin).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keep public class * extends java.lang.Exception

# Content models (API + bundled JSON) and the remote config are parsed by hand with org.json, so
# nothing is reflective; they are kept anyway so a future reflective parser or a crash report never
# meets renamed fields.
-keep class com.bytecraft.love.paragraphs.data.** { *; }
-keep class com.bytecraft.love.paragraphs.config.AppConfig { *; }

# Firebase (Analytics, Messaging, Crashlytics), the GMA Next-Gen SDK, UMP and Play Review ship their
# own consumer R8 rules. The FCM service is kept through the manifest.
