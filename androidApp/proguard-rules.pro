# ContentFlow ProGuard / R8 Release Rules

# Keep Kotlinx Serialization & NavHost typed routes
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keep,includedescriptorclasses class com.contentflow.app.**$$serializer { *; }
-keepclassmembers class com.contentflow.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.contentflow.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers,allowobfuscation class * {
    @kotlinx.serialization.Serializable <methods>;
}

# Room Database & Entities
-keepclassmembers class * {
    @androidx.room.Entity *;
    @androidx.room.Dao *;
    @androidx.room.Database *;
}
-keep class com.contentflow.app.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Koin & AndroidX ViewModels
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# AndroidX DataStore / Preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# CameraX & Media3
-keep class androidx.camera.** { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.camera.**
-dontwarn androidx.media3.**

# Firebase / Play Services
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn java.awt.**
-dontwarn javax.swing.**
-dontwarn org.slf4j.**
