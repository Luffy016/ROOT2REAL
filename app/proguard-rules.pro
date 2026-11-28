# kotlinx.serialization: keep generated serializers for @Serializable classes (engine model, backup archive).
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class io.github.luffy016.**$$serializer { *; }
-keepclassmembers class io.github.luffy016.** { *** Companion; }
# Accessibility service, receivers and widget are referenced from the manifest (kept by AAPT rules).
