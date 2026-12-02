# Свой код не переименовываем и не вырезаем (Room, сервисы, WorkManager находят классы по именам)
-keep class com.kurmashev.moneta.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontobfuscate
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.annotations.**
