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
        versionCode = 26
        versionName = "1.25.0"
    }

    // مفتاح النشر من أسرار GitHub فقط، ولا يُحفظ في المستودع
    val keystore = System.getenv("KEYSTORE_FILE")
    if (keystore != null) signingConfigs {
        create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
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
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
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

        // حفص عن عاصم: من المصدر نفسه (مجمع الملك فهد)
        val hafs = get("hafs/data/hafsData_v18.json")
        val hafsSha = MessageDigest.getInstance("SHA-256").digest(hafs).joinToString("") { "%02x".format(it) }
        // لا نبني أبداً بنص قرآني مختلف عمّا ثُبّت
        check(hafsSha == "5d8bb91726e482839d0057633cb1973031e4d706fa9604eea5e08892f20ba140") {
            "بصمة ملف حفص مختلفة: $hafsSha"
        }
        // عدد آيات كل سورة بالعدّ الكوفي: لا نبني بمصحف ناقص
        val expected = ("7 286 200 176 120 165 206 75 129 109 123 111 43 52 99 128 111 110 98 135 112 78 118 64 77 227 93 88 " +
            "69 60 34 30 73 54 45 83 182 88 75 85 54 53 89 59 37 35 38 29 18 45 60 49 62 55 78 96 29 22 24 13 14 11 11 18 12 12 " +
            "30 52 52 44 28 28 20 56 40 31 50 40 46 42 29 19 36 25 22 17 19 26 30 20 15 21 11 8 8 19 5 8 8 11 11 8 3 9 5 4 7 3 " +
            "6 3 5 4 5 6").split(" ").map { it.toInt() }
        // ملف حفص يسمّي السورة sora، وملف ورش sura_no: نوحّد أسماء الحقول فقط، ونص الآيات كما هو
        val source = groovy.json.JsonSlurper().parseText(hafs.decodeToString().removePrefix("\uFEFF")) as List<*>
        val rows = source.map { it as Map<*, *> }.map {
            mapOf(
                "sura_no" to (it["sura_no"] ?: it["sora"]),
                "sura_name_ar" to (it["sura_name_ar"] ?: it["sora_name_ar"]),
                "aya_no" to it["aya_no"],
                "aya_text" to it["aya_text"]
            ) + listOf("page", "jozz", "aya_text_emlaey")
                .mapNotNull { key -> it[key]?.let { value -> key to value } }.toMap()
        }
        check(rows.all { row -> row.values.none { it?.toString().isNullOrBlank() } }) {
            "حقل ناقص في مصحف حفص. الحقول الموجودة: ${(source.first() as Map<*, *>).keys}"
        }
        val counts = rows.groupingBy { it["sura_no"].toString().toInt() }.eachCount()
        check(rows.size == 6236 && (1..114).all { counts[it] == expected[it - 1] }) { "مصحف حفص ناقص أو مختلف" }
        // نحسب محاذاة أرقام التفاسير وقت البناء فقط، ونضمّن أرقام النطاقات دون نص حفص.
        // بذلك يحتوي التطبيق النهائي على نص ورش وحده، وتبقى المطابقة التقنية للتفسير ممكنة.
        val warshSource = groovy.json.JsonSlurper().parseText(data.decodeToString().removePrefix("\uFEFF")) as List<*>
        fun skeleton(text: String): String = buildString {
            text.forEach { ch ->
                when (ch) {
                    'ڢ' -> append('ف')
                    'ڧ', 'ڤ', 'ٯ' -> append('ق')
                    'ں' -> append('ن')
                    'ة' -> append('ه')
                    else -> if ((ch in 'ب'..'غ' || ch in 'ف'..'ه') && ch != 'ـ') append(ch)
                }
            }
        }
        fun makeSpans(ayat: List<String>, skipFirst: Boolean): List<Pair<Double, Double>> {
            val lengths = ayat.mapIndexed { index, text -> if (skipFirst && index == 0) 0 else skeleton(text).length }
            val total = lengths.sum().coerceAtLeast(1).toDouble()
            var at = 0
            return lengths.map { length ->
                val from = at / total
                at += length
                from to (at / total)
            }
        }
        val warshRows = warshSource.map { it as Map<*, *> }
        val alignment = (1..114).map { no ->
            val w = warshRows.filter { it["sura_no"].toString().toInt() == no }
                .sortedBy { it["aya_no"].toString().toInt() }.map { it["aya_text"].toString() }
            val h = rows.filter { it["sura_no"].toString().toInt() == no }
                .sortedBy { it["aya_no"].toString().toInt() }.map { it["aya_text"].toString() }
            val ws = makeSpans(w, false)
            val hs = makeSpans(h, no == 1)
            ws.map { (a, b) ->
                val overlaps = hs.map { (c, d) -> (minOf(b, d) - maxOf(a, c)).coerceAtLeast(0.0) }
                val hits = hs.indices.filter { index ->
                    val shorter = minOf(b - a, hs[index].second - hs[index].first)
                    shorter > 0 && overlaps[index] / shorter > 0.4
                }
                val best = overlaps.indices.maxByOrNull { overlaps[it] } ?: 0
                if (hits.isEmpty()) listOf(best, best) else listOf(hits.first(), hits.last())
            }
        }
        check(alignment.size == 114 && alignment.all { it.isNotEmpty() }) { "تعذّر إنشاء محاذاة التفاسير" }
        dir.resolve("tafsir_alignment.json").writeText(
            groovy.json.JsonGenerator.Options().disableUnicodeEscaping().build().toJson(alignment))
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadQuran) }

// ───── توقيت آيات رواية ورش ─────
// زاد المسلم (CC BY-NC 4.0، غير تجاري)، على ملفات mp3quran التي يشغّلها التطبيق
val downloadAyahTimings = tasks.register("downloadAyahTimings") {
    dependsOn(downloadQuran)
    doLast {
        val dir = layout.projectDirectory.dir("src/main/assets/quran").asFile
        fun parse(text: String) = groovy.json.JsonSlurper().parseText(text.removePrefix("\uFEFF"))
        fun counts(mushaf: String) = (parse(dir.resolve("$mushaf.json").readText()) as List<*>)
            .groupingBy { (it as Map<*, *>)["sura_no"].toString().toInt() }.eachCount()

        val warsh = counts("warsh")
        for (id in listOf("kouchi", "kazabri")) {
            val commit = "a6bf97f8e00ae8172c23cb563219b5e75b8a3b69" // الإصدار 1.1.0، مثبَّت
            val path = "data/timings/warsh_$id.json"
            val data = fetch(
                "https://cdn.jsdelivr.net/gh/Ah-Bassiouny/zad-quran-data@$commit/$path",
                "https://raw.githubusercontent.com/Ah-Bassiouny/zad-quran-data/$commit/$path"
            )
            val suras = parse(data.decodeToString()) as List<*>
            check(suras.size == 114 && (1..114).all { (suras[it - 1] as List<*>).size == warsh[it] }) {
                "توقيت $id لا يطابق مصحف ورش"
            }
            dir.resolve("${id}_timings.json").writeBytes(data)
        }


    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadAyahTimings) }
