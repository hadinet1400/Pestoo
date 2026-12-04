# Kotlin metadata used by Compose and kotlinx is read reflectively.
-keepattributes *Annotation*, InnerClasses, Signature
-dontwarn org.jetbrains.annotations.**

# The vault stores plain data classes; keep their names stable for JSON round-trips.
-keep class ir.pestoo.vault.data.** { *; }
