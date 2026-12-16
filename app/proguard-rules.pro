-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlinx Serialization (type-safe Navigation Compose routes)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# PDFBox Android & BouncyCastle
-dontwarn com.tom_roush.**
-dontwarn org.bouncycastle.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-keep class com.tom_roush.pdfbox.pdmodel.encryption.** { *; }
-keep class org.bouncycastle.jce.provider.** { *; }

# ML Kit OCR
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# App domain enums & models
-keep enum com.example.domain.model.** { *; }
-keep enum com.example.ui.theme.** { *; }
