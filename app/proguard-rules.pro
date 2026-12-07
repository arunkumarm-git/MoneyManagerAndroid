# R8 / ProGuard rules for Aura Money (Money Manager)
# AGP uses proguard-android-optimize.txt + R8 full mode by default.
# Keep rules are intentionally minimal so R8 shrinks, optimizes, and obfuscates
# unused library code (especially material-icons-extended) and app packages.

-allowaccessmodification
-repackageclasses ''

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# WorkManager Workers instantiated via reflection by WorkManager
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Play Store libraries: consumer rules inside billing, review, and app-update AARs
# already keep AIDL/Parcelable/Proto entry points. Suppress benign compile-only warnings.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
