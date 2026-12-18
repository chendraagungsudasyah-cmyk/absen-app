# Retrofit & Gson
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class com.example.karyawan.data.model.** { *; }
-keep class com.example.karyawan.data.remote.ApiEnvelope { *; }
