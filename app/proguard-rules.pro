# MedExam ProGuard Rules

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep class * extends dagger.hilt.android.HiltActivity
-keep class * extends dagger.hilt.android.HiltFragment
-keep class * extends dagger.hilt.android.HiltViewModel

# Keep Room entities and DAOs
-keep class com.medexam.app.data.local.entity.** { *; }
-keep class com.medexam.app.data.local.dao.** { *; }
-keep class com.medexam.app.data.local.converter.** { *; }

# Keep domain models
-keep class com.medexam.app.domain.model.** { *; }

# Keep repository implementations
-keep class com.medexam.app.data.local.repository.** { *; }

# Keep use cases
-keep class com.medexam.app.domain.usecase.** { *; }

# Keep ViewModels
-keep class com.medexam.app.presentation.viewmodel.** { *; }

# Keep UI screens
-keep class com.medexam.app.presentation.ui.** { *; }

# Keep Navigation
-keep class com.medexam.app.presentation.navigation.** { *; }

# Keep JSON serialization
-keep class kotlinx.serialization.** { *; }
-keep class kotlinx.serialization.json.** { *; }
-keep @kotlinx.serialization.Serializable class * { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }

# Keep OkHttp and Retrofit
-keep class okhttp3.** { *; }
-keep class retrofit2.** { *; }

# Keep Moshi
-keep class com.squareup.moshi.** { *; }

# Keep Coil
-keep class coil.** { *; }

# Keep WorkManager
-keep class androidx.work.** { *; }

# Keep DataStore
-keep class androidx.datastore.** { *; }

# Keep Material3
-keep class androidx.compose.material3.** { *; }

# Keep Hilt Navigation Compose
-keep class androidx.hilt.navigation.compose.** { *; }

# Don't warn about missing classes
-dontwarn kotlinx.coroutines.**
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn com.squareup.moshi.**
-dontwarn coil.**
-dontwarn androidx.work.**
-dontwarn androidx.datastore.**
-dontwarn androidx.hilt.**

# Keep line numbers for debugging
-keepattributes SourceFile,LineNumberTable

# Keep annotations
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations
-keepattributes EnclosingMethod

# Keep generics signatures
-keepattributes Signature

# Keep inner classes
-keepattributes InnerClasses

# Optimization
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5