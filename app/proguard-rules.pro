# MedExam ProGuard / R8 Rules

# Keep Room entities, DAOs, and database classes
-keep class com.medexam.app.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep domain models & JSON mapping helpers
-keep class com.medexam.app.domain.** { *; }

# Keep Kotlin coroutines & metadata
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }

# Keep OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# Keep Coil & DataStore
-dontwarn coil.**
-dontwarn androidx.datastore.**

# Keep line numbers & annotations for crash stacktraces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod