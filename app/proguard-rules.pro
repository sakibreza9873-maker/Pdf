# Fasynq (A Minesaf.in Product) release R8 / ProGuard optimization & shrinking rules
# Preserves Google Mobile Ads, Billing/Subscriptions, Room Database, Firestore & Serialization,
# ML Kit OCR, Credential Manager, Compose ViewModels, and FileProvider.

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
# R8 obfuscation enabled to harden Fasynq APK/AAB against casual decompilation & editing.
# -dontoptimize preserves full reflection compatibility for Razorpay, BillingClient, ML Kit & Credential Manager.
-dontoptimize
-repackageclasses 'o'
-allowaccessmodification

# Strip verbose and debug logs from production release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# ---------------------------------------------------------------------------
# 1. Google Mobile Ads (AdMob) & App Ads Entry Points
# ---------------------------------------------------------------------------
-keep class com.example.ads.** { *; }
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**

# ---------------------------------------------------------------------------
# 2. Billing, Subscriptions, Razorpay & In-App Purchase Models
# ---------------------------------------------------------------------------
-keep class com.example.data.billing.** { *; }
-keep class com.example.data.referral.** { *; }
-keep class com.android.billingclient.api.** { *; }
-keep class com.razorpay.** { *; }
-keep class com.razorpay.**.R$* { *; }
-keep class org.json.** { *; }
-keepattributes JavascriptInterface
-keepclassmembers class * implements com.razorpay.PaymentResultListener {
    public void onPaymentSuccess(java.lang.String);
    public void onPaymentError(int, java.lang.String);
}
-keepclassmembers class * implements com.razorpay.PaymentResultWithDataListener {
    public void onPaymentSuccess(java.lang.String, com.razorpay.PaymentData);
    public void onPaymentError(int, java.lang.String, com.razorpay.PaymentData);
}
-keepclassmembers class * implements com.razorpay.ExternalWalletListener {
    public void onExternalWalletSelected(java.lang.String, com.razorpay.PaymentData);
}
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-dontwarn com.android.billingclient.**
-dontwarn com.razorpay.**

# ---------------------------------------------------------------------------
# 3. Room Database, Entities, DAOs & Generated Implementations
# ---------------------------------------------------------------------------
-keep class com.example.data.local.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.TypeConverters class * { *; }
-dontwarn androidx.room.paging.**

# ---------------------------------------------------------------------------
# 4. Serialization & Firebase Firestore Data Models (POJOs / Annotations)
# ---------------------------------------------------------------------------
-keep class com.example.data.account.** { *; }
-keep class com.example.data.model.** { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Kotlinx Serialization defensive rules (keeps serializers & companion factories if used)
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn kotlinx.serialization.**

# ---------------------------------------------------------------------------
# 5. Firebase Auth, Firestore, App Check, ML Kit OCR & Credential Manager
# ---------------------------------------------------------------------------
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

-keep class com.google.mlkit.vision.text.** { *; }
-keep class com.google.mlkit.vision.common.** { *; }
-keep class com.google.mlkit.common.** { *; }
-dontwarn com.google.mlkit.**

-keep class androidx.credentials.** { *; }
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.firebase.auth.** { *; }
-dontwarn androidx.credentials.**

# ---------------------------------------------------------------------------
# 6. AndroidX FileProvider & Lifecycle ViewModels
# ---------------------------------------------------------------------------
-keep class androidx.core.content.FileProvider { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Suppress harmless R8 warnings from optional compile-time annotations
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn kotlin.annotations.jvm.**
