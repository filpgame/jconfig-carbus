# The vendor classes are reached by reflection and their Parcelable beans are
# unmarshalled by class name on the head unit, so names and members must stay as
# they are. Should a head unit load its own copy of a class ahead of this one,
# its fields can be private where this copy is public, and an inlined getter
# becomes an illegal field access at runtime. Never add allowoptimization here.
-keepattributes SourceFile,LineNumberTable
-keep class com.desaysv.** { *; }
-keep interface com.desaysv.** { *; }
