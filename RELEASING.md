# نشر تحديث

## مرة واحدة: مفتاح التوقيع
إن كان لديك مفتاح نشر سابق فاستعمله ولا تنشئ غيره. وإلا (على حاسوب أو Termux):

    keytool -genkeypair -v -keystore alridwan.jks -alias alridwan -keyalg RSA -keysize 4096 -validity 10000
    base64 -w0 alridwan.jks > alridwan.jks.base64

احفظ `alridwan.jks` وكلمات المرور في مكانين آمنين: ضياعها يعني تعذّر تحديث التطبيق.
لا ترفع الملف إلى المستودع.

في GitHub: Settings ← Secrets and variables ← Actions، أضف:
`KEYSTORE_BASE64` و`KEYSTORE_PASSWORD` و`KEY_ALIAS` و`KEY_PASSWORD`.

## لكل إصدار
1. ارفع `versionCode` (رقماً أكبر) و`versionName` في `app/build.gradle.kts`.
2. اكتب الملاحظات في `release-notes/v<versionName>.md`.
3. Actions ← Release ← Run workflow. ينشئ الوسم والإصدار ويرفق APK وملف SHA-256.

لا تنشئ الإصدار يدوياً من صفحة Releases، فالسير هو الذي ينشئه.

## اختبار قبل الاعتماد
ثبّت APK الإصدار الأول يدوياً، سجّل بعض الأذكار وغيّر إعداداً، ثم انشر إصداراً برقم أعلى،
وحدّث من داخل التطبيق، وتأكد أن الأعداد والإعدادات بقيت.
