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
        versionCode = 82
        versionName = "2.00.1"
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

    implementation("androidx.media3:media3-exoplayer:1.3.1")

    implementation("androidx.datastore:datastore-preferences:1.1.1")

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

// ───── القرآن الكريم برواية ورش فقط ─────
// لا نضمّن نصاً أو خطاً لمصحف حفص. نستخدم بياناته مؤقتاً أثناء البناء
// لإنشاء خريطة أرقام صغيرة للتفاسير القديمة فقط، دون تضمين آيات حفص في التطبيق.
val downloadQuran = tasks.register("downloadQuran") {
    doLast {
        val dir = layout.projectDirectory.dir("src/main/assets/quran").asFile.apply { mkdirs() }
        listOf("hafs.json", "hafs.ttf", "faqih_timings.json", "faqih_audio.json", "dosari_audio.json")
            .forEach { dir.resolve(it).delete() }
        fun get(path: String) = fetch(
            "https://raw.githubusercontent.com/thetruetruth/quran-data-kfgqpc/main/$path",
            "https://cdn.jsdelivr.net/gh/thetruetruth/quran-data-kfgqpc@main/$path"
        )
        val data = get("warsh/data/warshData_v10.json")
        val sha = MessageDigest.getInstance("SHA-256").digest(data)
            .joinToString("") { "%02x".format(it) }
        check(sha == "f05d0dc652fd46b38563cacb13242f76f80db4cc64d25873da0bce157253872f") {
            "بصمة ملف القرآن برواية ورش مختلفة: $sha"
        }
        check(Regex("\"aya_no\"").findAll(data.decodeToString()).count() == 6214) {
            "عدد آيات مصحف ورش ليس 6214"
        }
        val font = get("warsh/font/warsh.10.ttf")
        check(isTtf(font)) { "خط ورش غير صالح" }
        dir.resolve("warsh.json").writeBytes(data)
        dir.resolve("warsh.ttf").writeBytes(font)

        // خريطة ربط مرجع التفسير بالآيات المعروضة برواية ورش؛ لا تحتوي نصاً قرآنياً.
        val warshRows = groovy.json.JsonSlurper().parseText(data.decodeToString()) as List<*>
        val hafsBytes = get("hafs/data/hafsData_v18.json")
        val hafsSha = MessageDigest.getInstance("SHA-256").digest(hafsBytes).joinToString("") { "%02x".format(it) }
        check(hafsSha == "5d8bb91726e482839d0057633cb1973031e4d706fa9604eea5e08892f20ba140") {
            "مصدر خريطة التفسير المرجعية تغيّر: $hafsSha"
        }
        check(Regex("\"aya_no\"").findAll(hafsBytes.decodeToString()).count() == 6236) {
            "بيانات مرجع التفسير غير مكتملة"
        }
        val hafsRows = groovy.json.JsonSlurper().parseText(hafsBytes.decodeToString().removePrefix("\uFEFF")) as List<*>
        fun surahNo(row: Map<*, *>) = (row["sura_no"] ?: row["sora"]).toString().toInt()
        fun skeleton(text: String): String {
            val out = StringBuilder()
            text.forEach { ch ->
                when {
                    ch == 'ڢ' -> out.append('ف')
                    ch == 'ڧ' || ch == 'ڤ' || ch == 'ٯ' -> out.append('ق')
                    ch == 'ں' -> out.append('ن')
                    ch == 'ة' -> out.append('ه')
                    (ch >= 'ب' && ch <= 'غ') || (ch >= 'ف' && ch <= 'ه') -> if (ch != 'ـ') out.append(ch)
                }
            }
            return out.toString()
        }
        fun spans(ayat: List<String>, skipFirst: Boolean): List<Pair<Double, Double>> {
            val lengths = ayat.mapIndexed { i, t -> if (skipFirst && i == 0) 0 else skeleton(t).length }
            val total = lengths.sum().coerceAtLeast(1).toDouble()
            var at = 0
            return lengths.map { n ->
                val from = at / total
                at += n
                from to (at / total)
            }
        }
        val warshBySura = warshRows.map { it as Map<*, *> }.groupBy { surahNo(it) }
        val hafsBySura = hafsRows.map { it as Map<*, *> }.groupBy { surahNo(it) }
        val map = (1..114).map { no ->
            val w = warshBySura[no].orEmpty().sortedBy { (it["aya_no"] as Number).toInt() }
                .map { it["aya_text"].toString() }
            val h = hafsBySura[no].orEmpty().sortedBy { (it["aya_no"] as Number).toInt() }
                .map { it["aya_text"].toString() }
            check(w.isNotEmpty() && h.isNotEmpty()) { "تعذّر إنشاء مرجع التفسير للسورة $no" }
            val hs = spans(h, no == 1)
            spans(w, false).map { (a, b) ->
                val overlaps = hs.map { (c, d) -> (minOf(b, d) - maxOf(a, c)).coerceAtLeast(0.0) }
                val hits = hs.indices.filter { i ->
                    val shorter = minOf(b - a, hs[i].second - hs[i].first)
                    shorter > 0 && overlaps[i] / shorter > 0.4
                }
                val best = overlaps.indices.maxByOrNull { overlaps[it] } ?: 0
                listOf(if (hits.isEmpty()) best else hits.first(), if (hits.isEmpty()) best else hits.last())
            }
        }
        check(map.sumOf { it.size } == 6214) { "خريطة التفسير لا تطابق آيات ورش" }
        dir.resolve("warsh_tafsir_map.json").writeText(groovy.json.JsonOutput.toJson(map))
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadQuran) }

// ───── توقيت الآيات برواية ورش فقط ─────
val downloadAyahTimings = tasks.register("downloadAyahTimings") {
    dependsOn(downloadQuran)
    doLast {
        val dir = layout.projectDirectory.dir("src/main/assets/quran").asFile
        fun parse(text: String) = groovy.json.JsonSlurper().parseText(text.removePrefix("\uFEFF"))
        val warsh = (parse(dir.resolve("warsh.json").readText()) as List<*>)
            .groupingBy { (it as Map<*, *>)["sura_no"].toString().toInt() }.eachCount()
        for (id in listOf("kouchi", "kazabri", "husary", "abdulbasit", "yassin", "dosari")) {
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
