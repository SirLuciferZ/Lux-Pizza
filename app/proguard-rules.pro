# Project-specific ProGuard rules.
# Room, Hilt, Coil, DataStore, Haze, lifecycle and the YouTube player ship their own consumer rules.

# kotlinx.serialization: keep the generated serializers and the Companion.serializer() lookup.
-keepattributes *Annotation*,InnerClasses,Signature,Exceptions
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.lux.app.**$$serializer { *; }
-keepclassmembers class com.lux.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.lux.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Enums are stored by name in the seed JSON and the database.
-keepclassmembers enum com.lux.app.** {
    *;
}
