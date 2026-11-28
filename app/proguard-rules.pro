# Fasynq (A Minesaf.in Product) release R8 / ProGuard optimization & obfuscation rules
# Protects app code while preserving Firebase, Room, ML Kit OCR, Credentials, Compose, Ads, Billing, and FileProvider.

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Strip verbose debug/info logs in release builds for speed & security
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep Firebase Firestore, Account, Billing, Referral & Ads models (reflection serialization)
-keep class com.example.data.account.** { *; }
-keep class com.example.data.billing.** { *; }
-keep class com.example.data.referral.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.ads.** { *; }

# Keep Room database, entities, and generated implementations
-keep class com.example.data.local.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# Keep offline ML Kit Text Recognition & Vision classes
-keep class com.google.mlkit.vision.text.** { *; }
-keep class com.google.mlkit.vision.common.** { *; }
-keep class com.google.mlkit.common.** { *; }
-dontwarn com.google.mlkit.**

# Keep Jetpack Credential Manager, Google ID & Play Services Auth
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Keep Firebase Auth, Firestore, App Check & Google Mobile Ads reflection entry points
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Keep FileProvider & AndroidX lifecycle ViewModels instantiated via reflection
-keep class androidx.core.content.FileProvider { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Suppress harmless R8 warnings from optional transitive annotations
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn kotlin.annotations.jvm.**
