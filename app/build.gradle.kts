import java.io.IOException
import java.net.URI
import java.util.zip.ZipInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.misbaha.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.misbaha.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 4
        versionName = "1.3.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}

// ───── الخطوط (رخصة SIL OFL): تُنزَّل مرة واحدة وقت البناء وتُضمَّن في APK ─────
val downloadFonts = tasks.register("downloadFonts") {
    val dir = layout.projectDirectory.dir("src/main/res/font").asFile
    doLast {
        dir.mkdirs()
        mapOf(
            "tajawal_regular.ttf" to "tajawal/Tajawal-Regular.ttf",
            "tajawal_medium.ttf" to "tajawal/Tajawal-Medium.ttf",
            "tajawal_bold.ttf" to "tajawal/Tajawal-Bold.ttf",
            "tajawal_extrabold.ttf" to "tajawal/Tajawal-ExtraBold.ttf"
        ).forEach { (name, path) ->
            val target = dir.resolve(name)
            if (!target.exists()) {
                val bytes = URI("https://raw.githubusercontent.com/google/fonts/main/ofl/$path").toURL().readBytes()
                // ترويسة TrueType: 00 01 00 00
                check(bytes.size > 10_000 && bytes[0] == 0.toByte() && bytes[1] == 1.toByte()) { "ملف خط غير صالح: $path" }
                target.writeBytes(bytes)
            }
        }
    }
}
// خط الثلث (Layla Thuluth، رخصة OFL) يأتي في ملف zip مع نص الترخيص
val downloadThuluth = tasks.register("downloadThuluth") {
    val target = layout.projectDirectory.file("src/main/res/font/thuluth.ttf").asFile
    val licenses = layout.projectDirectory.dir("src/main/assets/licenses").asFile
    doLast {
        if (target.exists()) return@doLast
        val help = "تعذّر تنزيل خط الثلث. نزّل LaylaThuluth.ttf يدوياً وضعه في: ${target.path}"
        try {
            val connection = URI("https://arabicfont.net/dl/layla-thuluth/").toURL().openConnection()
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            var font: ByteArray? = null
            ZipInputStream(connection.getInputStream()).use { zip ->
                generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entry ->
                    val name = entry.name.substringAfterLast('/')
                    if (name.equals("LaylaThuluth.ttf", ignoreCase = true)) font = zip.readBytes()
                    else if (name.endsWith(".txt", ignoreCase = true)) {
                        licenses.mkdirs()
                        licenses.resolve("LaylaThuluth-$name").writeBytes(zip.readBytes())
                    }
                }
            }
            val bytes = checkNotNull(font) { help }
            check(bytes.size > 10_000 && bytes[0] == 0.toByte() && bytes[1] == 1.toByte()) { help }
            target.parentFile.mkdirs()
            target.writeBytes(bytes)
        } catch (e: IOException) {
            throw GradleException(help, e)
        }
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadFonts, downloadThuluth) }
