# Koin
-keep class org.koin.** { *; }
-keep class * extends org.koin.core.module.Module { *; }
-keep class * extends org.koin.core.component.KoinComponent { *; }

# SQLDelight generated code
-keep class org.incrementalemom.db.** { *; }
-keep class app.cash.sqldelight.** { *; }

# Compose
-dontwarn androidx.compose.**
-keep class androidx.compose.** { *; }

# kotlinx-coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep ViewModels
-keep class * extends androidx.lifecycle.ViewModel { *; }

# Keep Compose resources
-keep class org.incrementalemom.** { *; }
