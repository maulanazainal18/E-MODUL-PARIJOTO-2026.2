# ==============================================================================
# ProGuard / R8 Rules — E-Modul Parijoto
# Disesuaikan dengan dependency aktual: Kotlinx Serialization, Firestore DTOs,
# Firebase Auth/Storage/AppCheck Play Integrity, Hilt, Credential Manager, Coil.
# ==============================================================================

# Pertahankan metadata penting untuk refleksi, generik, dan stack trace crash
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeInvisibleAnnotations
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 1. Firestore DTOs & Domain Models (serialisasi/deserialisasi reflektif Firestore)
-keep class com.example.data.remote.** { *; }
-keepclassmembers class com.example.data.remote.** { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Enum domain yang dipetakan dari Firestore & Compose Navigation
-keepclassmembers enum com.example.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 2. Kotlinx Serialization (OfflineDraftStore & Type-Safe Navigation Routes)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.example.ui.navigation.AppRoute** { *; }
-keep,includedescriptorclasses class com.example.data.local.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}
-keepclassmembers class com.example.data.local.** {
    *** Companion;
}
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keep class <1>$$serializer { *; }

# 3. Firebase App Check & Play Integrity
-keep class com.example.security.AppCheckInstaller { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.play.core.integrity.** { *; }

# 4. Hilt / Dagger & AndroidX ViewModels
-keep class dagger.hilt.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# 5. Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# 6. Jangan hapus baris log warning/error di R8, hanya strip Log.v / Log.d bila diperlukan
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
