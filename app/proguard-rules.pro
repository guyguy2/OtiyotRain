# libGDX 1.14.2 minimal R8 rules (audited against gdx-1.14.2, gdx-backend-android-1.14.2, libgdx.so, and libgdx-freetype.so).
# Keep native method names, owning class names, and descriptor classes only for reachable JNI classes
# (Gdx2DPixmap, Matrix4, BufferUtils, FreeType; unused native classes like ETC1 are shrunk away).
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Preserve line numbers for Play Console deobfuscated crash traces while hiding source filenames.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
