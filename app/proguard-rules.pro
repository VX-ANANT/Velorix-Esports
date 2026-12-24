# VeloRix Esports - R8 / ProGuard Rules
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature,InnerClasses,EnclosingMethod,Exceptions

-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep class com.tournaments.velorix.data.** { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
}
-keep @kotlinx.serialization.Serializable class * { *; }
-keep,includedescriptorclasses class **$$serializer { *; }
-keep class androidx.credentials.playservices.CredentialProviderPlayServicesImpl {
    <init>(android.content.Context);
    *;
}
-keep class androidx.credentials.playservices.CredentialProviderMetadataHolder { *; }
-keep class coil3.network.okhttp.** { *; }
-keep class coil3.map.** { *; }
-keep class coil3.util.ServiceLoaderComponentRegistry { *; }
-keep class * implements coil3.util.FetcherServiceLoaderTarget { *; }
-keep class * implements coil3.util.DecoderServiceLoaderTarget { *; }
-dontwarn java.lang.invoke.**
-dontwarn org.slf4j.**
