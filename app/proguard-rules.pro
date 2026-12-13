# ==============================================================================
# VeloRix Esports - R8 Shrinking & DEX Optimization Rules
# ==============================================================================

-allowaccessmodification
-repackageclasses 'o'
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Suppress noisy warnings for optional compile-only / JDK / internal runtime refs
-dontwarn java.lang.invoke.**
-dontwarn javax.annotation.**
-dontwarn javax.lang.model.**
-dontwarn javax.naming.**
-dontwarn org.codehaus.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.**
-dontwarn sun.misc.Unsafe
-dontwarn com.google.errorprone.**
-dontwarn com.google.j2objc.**
-dontwarn com.google.auto.value.**
-dontwarn org.jetbrains.annotations.**
-dontwarn org.jspecify.**
-dontwarn kotlinx.atomicfu.**
-dontwarn io.ktor.**
-dontwarn io.grpc.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn com.squareup.moshi.**
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.play.**
-dontwarn androidx.**
-dontwarn kotlin.**
-dontwarn libcore.**
-dontwarn dalvik.**
-dontwarn android.os.SystemProperties
-dontwarn com.entrig.**

# Strip verbose/debug logs in release while keeping info/warn/error
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# ==============================================================================
# 1. Android Framework & Manifest Entry Points
# ==============================================================================
-keep public class * extends android.app.Application { *; }
-keep public class * extends android.app.Activity { *; }
-keep public class * extends android.app.Service { *; }
-keep public class * extends android.content.BroadcastReceiver { *; }
-keep public class * extends android.content.ContentProvider { *; }
-keep public class * extends android.appwidget.AppWidgetProvider { *; }
-keep public class * extends android.app.backup.BackupAgent { *; }

-keep class com.example.MyApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.service.** { *; }

# Custom Views & SurfaceViews
-keepclasseswithmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public <init>(android.content.Context, android.util.AttributeSet, int, int);
}

# Native JNI methods (DataStore NativeSharedCounter, Graphics Path, GMS Tasks)
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Parcelable, Serializable, Enums
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ==============================================================================
# 2. Jetpack Startup, WorkManager, Lifecycle, ViewModel, Hilt/Dagger, Room
# ==============================================================================
-keep class * implements androidx.startup.Initializer {
    <init>(...);
    *;
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}
-keepclassmembers class * implements androidx.lifecycle.LifecycleObserver {
    @androidx.lifecycle.OnLifecycleEvent *;
}

# Hilt / Dagger (preserves string-keyed @HiltViewModelMap & generated injectors)
-keep class com.example.*Hilt* { *; }
-keep class com.example.*_GeneratedInjector { *; }
-keep class com.example.Dagger* { *; }
-keep class dagger.hilt.android.internal.lifecycle.HiltViewModelFactory { *; }

# Room Database & generated *_Impl classes
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class com.example.data.db.AppDatabase { *; }
-keep class com.example.data.db.*_Impl { *; }

# ==============================================================================
# 3. Reflection-Safe Data Models, Serialization, Moshi, Retrofit, Firestore/RTDB
# ==============================================================================
-keep class com.example.data.model.** { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.api.** { *; }
-keep class com.example.data.network.** { *; }
-keep class com.example.ui.components.Velorix* { *; }

# Kotlin Metadata & @Keep
-keep class kotlin.Metadata { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Kotlinx Serialization
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    public static kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class **$Companion {
    public kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class * { *; }

# Moshi & Retrofit
-keepclasseswithmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class **JsonAdapter { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(...);
}
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep,allowoptimization,allowshrinking,allowobfuscation class retrofit2.Response

# ==============================================================================
# 4. Firebase, Protobuf Lite, Credentials, DataTransport, Play Services, Entrig
# ==============================================================================
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    java.util.List getComponents();
}
-keep class com.google.firebase.components.ComponentDiscoveryService { *; }
-keep class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.google.android.datatransport.cct.CctBackendFactory {
    <init>();
}
-keep class androidx.credentials.playservices.CredentialProviderPlayServicesImpl {
    <init>(android.content.Context);
    *;
}
-keep class androidx.credentials.playservices.CredentialProviderMetadataHolder { *; }
-keep class * implements com.google.android.gms.common.internal.safeparcel.SafeParcelable {
    public static final ** CREATOR;
    <init>(...);
}
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.database.PropertyName *;
}
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keep @com.google.firebase.database.IgnoreExtraProperties class * { *; }
-keep class com.entrig.** { *; }

# ==============================================================================
# 5. META-INF/services/* ServiceLoader Providers (gRPC, Coroutines, Ktor, SLF4J)
# ==============================================================================
-keep class io.grpc.internal.PickFirstLoadBalancerProvider { *; }
-keep class io.grpc.util.OutlierDetectionLoadBalancerProvider { *; }
-keep class io.grpc.util.RandomSubsettingLoadBalancerProvider { *; }
-keep class io.grpc.util.SecretRoundRobinLoadBalancerProvider$Provider { *; }
-keep class io.grpc.okhttp.OkHttpChannelProvider { *; }
-keep class io.grpc.internal.DnsNameResolverProvider { *; }
-keep class io.grpc.okhttp.OkHttpServerProvider { *; }
-keep class io.ktor.serialization.kotlinx.json.KotlinxSerializationJsonExtensionProvider { *; }
-keep class kotlin.reflect.jvm.internal.impl.serialization.deserialization.builtins.BuiltInsLoaderImpl { *; }
-keep class kotlin.reflect.jvm.internal.impl.load.java.ErasedOverridabilityCondition { *; }
-keep class kotlin.reflect.jvm.internal.impl.load.java.FieldOverridabilityCondition { *; }
-keep class kotlin.reflect.jvm.internal.impl.load.java.JavaIncompatibilityRulesOverridabilityCondition { *; }
-keep class kotlinx.coroutines.android.AndroidExceptionPreHandler { *; }
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }
-keep class org.slf4j.nop.NOPServiceProvider { *; }
-keep class okhttp3.internal.platform.PlatformInitializer { *; }
