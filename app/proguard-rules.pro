# Règles R8 de Faso Launcher.
# kotlinx.serialization : conserver les sérialiseurs générés des classes @Serializable.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class org.fasolauncher.app.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class org.fasolauncher.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
