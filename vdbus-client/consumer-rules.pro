# The vendor classes are reached by reflection and their Parcelable beans are
# unmarshalled by class name on the head unit. On the car the classes resolve
# from /system/framework/vdbus.jar, whose fields can be private where this copy
# is public, so an inlined getter becomes an illegal field access at runtime.
# Never add allowoptimization here.
-keepattributes SourceFile,LineNumberTable
-keep class com.desaysv.** { *; }
-keep interface com.desaysv.** { *; }
