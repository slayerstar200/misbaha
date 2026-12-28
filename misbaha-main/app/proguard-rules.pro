# Aucune bibliothèque à réflexion : les règles par défaut d'AndroidX/Compose suffisent.
# Conserver les numéros de ligne pour des traces lisibles.
-keepattributes SourceFile,LineNumberTable

# Lifecycle 2.8.2 + Compose 1.6 : évite le plantage au démarrage en version release.
-keep class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt { *; }
