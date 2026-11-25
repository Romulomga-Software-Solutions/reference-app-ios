# As chaves de navegação são salvas e restauradas pelo kotlinx.serialization (a pilha sobrevive à morte do processo).
-keepclassmembers @kotlinx.serialization.Serializable class com.romulomga.referenceapp.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# A pilha que chega ao Crashlytics com o arquivo e a linha.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
