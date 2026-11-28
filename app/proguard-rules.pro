# Preserve data models for Firebase Firestore reflection and Kotlinx Serialization
-keep class com.example.visits.data.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepattributes SourceFile,LineNumberTable

# Kotlinx Serialization
-keepclassmembers class com.example.visits.** {
    static ** Companion;
}
-keepclasseswithmembers class com.example.visits.** {
    kotlinx.serialization.KSerializer serializer(...);
}
