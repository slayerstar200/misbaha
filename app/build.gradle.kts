import java.io.IOException
import java.net.URI
import java.security.MessageDigest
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
        versionCode = 10
        versionName = "1.6.0"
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

// ───── الخطوط (رخصة SIL OFL): تُنزَّل وقت البناء وتُضمَّن في APK ─────
val fontDir = layout.projectDirectory.dir("src/main/res/font").asFile
val licenseDir = layout.projectDirectory.dir("src/main/assets/licenses").asFile

/** يجرّب الروابط بالترتيب، ويعيد الجولة مع مهلة متزايدة (أخطاء مثل 503 مؤقتة). */
fun fetch(vararg urls: String): ByteArray {
    var last: IOException? = null
    repeat(4) { attempt ->
        for (url in urls) {
            try {
                val connection = URI(url).toURL().openConnection()
                connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                return connection.getInputStream().use { it.readBytes() }
            } catch (e: IOException) {
                logger.warn("تعذّر التنزيل (محاولة ${attempt + 1}): ${e.message}")
                last = e
            }
        }
        if (attempt < 3) Thread.sleep(5_000L * (attempt + 1))
    }
    throw last!!
}

/** ترويسة TrueType: 00 01 00 00 */
fun isTtf(bytes: ByteArray) = bytes.size > 10_000 && bytes[0] == 0.toByte() && bytes[1] == 1.toByte()

val downloadFonts = tasks.register("downloadFonts") {
    doLast {
        fontDir.mkdirs()
        listOf("Regular" to "400Regular", "Medium" to "500Medium", "Bold" to "700Bold", "ExtraBold" to "800ExtraBold")
            .forEach { (weight, folder) ->
                val target = fontDir.resolve("tajawal_${weight.lowercase()}.ttf")
                if (!target.exists()) {
                    val bytes = fetch(
                        "https://raw.githubusercontent.com/google/fonts/main/ofl/tajawal/Tajawal-$weight.ttf",
                        // مصدر احتياطي: نفس الخط من حزمة npm عبر jsDelivr
                        "https://cdn.jsdelivr.net/npm/@expo-google-fonts/tajawal@0.4.1/$folder/Tajawal_$folder.ttf"
                    )
                    check(isTtf(bytes)) { "ملف خط غير صالح: ${target.name}" }
                    target.writeBytes(bytes)
                }
            }
    }
}

// خط الثلث (Layla Thuluth) يأتي في ملف zip مع نص الترخيص
val downloadThuluth = tasks.register("downloadThuluth") {
    dependsOn(downloadFonts)
    doLast {
        val target = fontDir.resolve("thuluth.ttf")
        val fallback = fontDir.resolve("tajawal_extrabold.ttf")
        // ملف وضعته يدوياً يبقى كما هو؛ أما البديل المؤقت فنعيد محاولة استبداله
        if (target.exists() && !target.readBytes().contentEquals(fallback.readBytes())) return@doLast
        try {
            var font: ByteArray? = null
            ZipInputStream(fetch("https://arabicfont.net/dl/layla-thuluth/").inputStream()).use { zip ->
                generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entry ->
                    val name = entry.name.substringAfterLast('/')
                    if (name.endsWith(".ttf", ignoreCase = true)) font = zip.readBytes()
                    else if (name.endsWith(".txt", ignoreCase = true)) {
                        licenseDir.mkdirs()
                        licenseDir.resolve("LaylaThuluth-$name").writeBytes(zip.readBytes())
                    }
                }
            }
            val bytes = font
            if (bytes == null || !isTtf(bytes)) throw IOException("الملف المنزَّل لا يحتوي خطاً صالحاً")
            target.writeBytes(bytes)
        } catch (e: IOException) {
            // لا نوقف البناء بسبب خط زخرفي، لكن نُظهر تحذيراً واضحاً في صفحة GitHub Actions
            println("::warning::خط الثلث لم يُنزَّل (${e.message}). العناوين ستظهر بخط Tajawal. ضع الملف في app/src/main/res/font/thuluth.ttf")
            fallback.copyTo(target, overwrite = true)
        }
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadFonts, downloadThuluth) }

// ───── القرآن الكريم برواية ورش (بيانات وخط مجمع الملك فهد): يُنزَّل وقت البناء ويُضمَّن في APK ─────
val downloadQuran = tasks.register("downloadQuran") {
    doLast {
        val dir = layout.projectDirectory.dir("src/main/assets/quran").asFile.apply { mkdirs() }
        fun get(path: String) = fetch(
            "https://raw.githubusercontent.com/thetruetruth/quran-data-kfgqpc/main/$path",
            "https://cdn.jsdelivr.net/gh/thetruetruth/quran-data-kfgqpc@main/$path"
        )
        val data = get("warsh/data/warshData_v10.json")
        val sha = MessageDigest.getInstance("SHA-256").digest(data)
            .joinToString("") { "%02x".format(it) }
        // لا نبني أبداً بنص قرآني مختلف أو ناقص
        check(sha == "f05d0dc652fd46b38563cacb13242f76f80db4cc64d25873da0bce157253872f") {
            "بصمة ملف القرآن مختلفة: $sha"
        }
        check(Regex("\"aya_no\"").findAll(data.decodeToString()).count() == 6214) { "عدد الآيات ليس 6214" }
        val font = get("warsh/font/warsh.10.ttf")
        check(isTtf(font)) { "خط ورش غير صالح" }
        dir.resolve("warsh.json").writeBytes(data)
        dir.resolve("warsh.ttf").writeBytes(font)
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadQuran) }
