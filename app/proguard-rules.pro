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

# WorkManager (pulled in by Firebase / Google Mobile Ads) brings Room 2.2.5, which creates
# WorkDatabase_Impl with Class.newInstance(). R8 full mode removed that no-arg constructor, so the
# release build crashed at start in androidx.startup ("Failed to create an instance of
# androidx.work.impl.WorkDatabase", Play pre-launch report, versionCode 1). Keep it.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
