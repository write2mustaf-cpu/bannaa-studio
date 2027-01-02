package ai.m3ecanvas.core

import kotlinx.serialization.Serializable

/** what a page asks for, and the Arabic sentence it says when the answer is wrong */
enum class LibRule { None, PackageName, HttpsUrl, SupabaseKey, AdMobAppId, AdUnitId, NumericId, MapsKey }

object LibRules {

    fun check(rule: LibRule, raw: String): String? {
        val v = raw.trim()
        if (v.isEmpty()) return null
        return when (rule) {
            LibRule.None -> null
            LibRule.PackageName ->
                if (v.matches(Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$"))) null
                else "اسم الحزمة غير صالح: حروف لاتينية صغيرة وأرقام ونقاط، مثل com.example.app"
            LibRule.HttpsUrl ->
                if (v.startsWith("https://") && v.length > 12 && !v.contains(' ')) null
                else "الرابط يجب أن يبدأ بـ https:// وأن يكون رابطاً كاملاً"
            LibRule.SupabaseKey ->
                if (v.startsWith("service_role")) "هذا مفتاح service_role: يتجاوز كل سياسات الوصول ولا يوضع في تطبيق. استخدم المفتاح العام anon"
                else if (v.startsWith("sb_") || v.length < 20) "هذا ليس مفتاحاً عاماً صالحاً: انسخ anon public من صفحة المشروع"
                else null
            LibRule.AdMobAppId ->
                if (v.matches(Regex("^ca-app-pub-\\d{16}~\\d{10}$"))) null
                else "معرّف تطبيق AdMob يبدو هكذا: ca-app-pub-0000000000000000~0000000000"
            LibRule.AdUnitId ->
                if (v.matches(Regex("^ca-app-pub-\\d{16}/\\d{10}$"))) null
                else "معرّف الوحدة يبدو هكذا: ca-app-pub-0000000000000000/0000000000"
            LibRule.NumericId ->
                if (v.matches(Regex("^\\d{4,12}$"))) null
                else "معرّف اللعبة أرقام فقط، من لوحة Unity"
            LibRule.MapsKey ->
                if (v.startsWith("AIza") && v.length == 39) null
                else "مفتاح خرائط Google يبدأ بـ AIza ويكون 39 حرفاً"
        }
    }
}

/** one input on a library page */
data class LibField(
    val key: String,
    val label: String,
    val hint: String = "",
    val rule: LibRule = LibRule.None,
    val secret: Boolean = false,
    val toggle: Boolean = false,
    val choices: List<Pair<String, String>> = emptyList(),
)

/**
 * A library the manager offers. [coordinate] is the Maven artifact that really travels into the APK;
 * it is null for the two entries that shape the design instead of adding code. [merges] is not
 * marketing: it is the list of things this build does with the library, and [notMerged] says what it
 * cannot do, on the page itself, before anyone presses a button.
 */
data class LibEntry(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val coordinate: String? = null,
    val fields: List<LibField> = emptyList(),
    val merges: List<String> = emptyList(),
    val notMerged: String? = null,
    val docs: String? = null,
)

object LibraryManager {

    const val APPCOMPAT = "appcompat"
    const val M3 = "m3"
    const val FIREBASE = "firebase"
    const val SUPABASE = "supabase"
    const val ADMOB = "admob"
    const val UNITY = "unity"
    const val MAPS = "maps"
    const val ROOM = "room"
    const val WORK = "work"
    const val COIL = "coil"
    const val RETROFIT = "retrofit"
    const val NAV = "nav"
    const val BILLING = "billing"
    const val AUTH = "auth"

    val ALL: List<LibEntry> = listOf(
        LibEntry(
            id = APPCOMPAT,
            name = "توافق التطبيقات والتصميم",
            description = "يضبط هيكل التطبيق: التنقّل من الدرج والزر العائم.",
            icon = "widgets",
            fields = listOf(
                LibField("drawer", "تخطيط الدرج", "شريط تنقّل جانبي في المشروع المصدَّر", toggle = true),
                LibField("fab", "الزر العائم", "زر إجراء رئيسي فوق المحتوى", toggle = true),
            ),
            merges = listOf(
                "الهيكل يُضاف إلى التصميم: مكوّن الدرج والزر العائم يظهران في المحرر",
                "المشروع المصدَّر يكتب بهما Scaffold و NavigationDrawer",
            ),
            notMerged = "لا يدخل أي كود AppCompat إلى الـAPK: تطبيقك يُبنى بـ Compose فقط، والاسم هنا يعني الهيكل.",
        ),
        LibEntry(
            id = M3,
            name = "Material 3",
            description = "يحدد المظهر: الوضع واللون الديناميكي.",
            icon = "palette",
            fields = listOf(
                LibField(
                    "mode", "وضع المظهر", "", choices = listOf(
                        "auto" to "تلقائي (يتبع الهاتف)",
                        "light" to "فاتح",
                        "dark" to "داكن",
                    ),
                ),
                LibField("dynamic", "ألوان ديناميكية", "اللون من خلفية الهاتف، أندرويد 12+", toggle = true),
            ),
            merges = listOf(
                "الوضع يُطبَّق على المعاينة وعلى الـAPK: sameTheme في وقت التشغيل",
                "الألوان الديناميكية تُفعّل dynamicColor في التطبيق المصدَّر",
            ),
            notMerged = "الألوان الديناميكية تحتاج أندرويد 12+؛ على أندرويد 10 و11 يبقى لون الثيم كما اخترته.",
        ),
        LibEntry(
            id = FIREBASE,
            name = "Firebase",
            description = "حسابات وبيانات سحابية.",
            icon = "cloud",
            coordinate = "com.google.firebase:firebase-analytics:22.1.2",
            fields = listOf(
                LibField("json", "ملف google-services.json", "يُرفع من لوحة Firebase", secret = true),
                LibField("packageName", "اسم حزمة التطبيق", "يُفحص مقابل اسم الحزمة في الملف", rule = LibRule.PackageName),
            ),
            merges = listOf(
                "حزمة firebase-analytics تُنزَّل وتُحوَّل إلى dex وتدخل الـAPK",
                "صلاحية INTERNET تُدمج في البيان",
                "ملف google-services.json يُحفظ مع التطبيق ويُكتب في جذر المشروع المصدَّر",
            ),
            notMerged = "بدون الملف لا يعمل Firebase: يُفحص اسم الحزمة داخله قبل الحفظ، والخطأ يظهر هنا لا في وقت التشغيل.",
            docs = "https://firebase.google.com/docs/android/setup",
        ),
        LibEntry(
            id = SUPABASE,
            name = "Supabase",
            description = "قاعدة بيانات وملفات.",
            icon = "storage",
            coordinate = "io.github.jan-tennert.supabase:postgrest-kt:3.1.3",
            fields = listOf(
                LibField("url", "رابط المشروع", "https://xxxx.supabase.co", rule = LibRule.HttpsUrl),
                LibField("anonKey", "المفتاح العام anon", "يُخزَّن مخفياً ولا يظهر بعد الحفظ", rule = LibRule.SupabaseKey, secret = true),
            ),
            merges = listOf(
                "حزمة postgrest-kt تُنزَّل وتُحوَّل إلى dex وتدخل الـAPK",
                "صلاحية INTERNET تُدمج في البيان",
            ),
            notMerged = "الرابط والمفتاح يُكتبان في المشروع المصدَّر؛ التطبيق الذي يبنيه الهاتف لا يقرأهما بعد، والسبب أن طبقة Supabase تحتاج تهيئة عميل لم تُكتب.",
            docs = "https://supabase.com/docs/reference/kotlin/introduction",
        ),
        LibEntry(
            id = ADMOB,
            name = "AdMob",
            description = "أرباح من إعلانات Google.",
            icon = "campaign",
            coordinate = "com.google.android.gms:play-services-ads:24.2.0",
            fields = listOf(
                LibField("appId", "معرّف تطبيق AdMob", "ca-app-pub-…~…", rule = LibRule.AdMobAppId),
                LibField("bannerUnit", "وحدة البانر", "ca-app-pub-…/…", rule = LibRule.AdUnitId),
                LibField("testMode", "وضع الاختبار", "إعلانات تجريبية لا تُحتسب", toggle = true),
            ),
            merges = listOf(
                "play-services-ads تُنزَّل وتُحوَّل إلى dex وتدخل الـAPK",
                "صلاحيتا INTERNET و AD_ID تُدمجان في البيان",
                "معرّف التطبيق يُكتب meta-data في البيان — بدونه ينهار التطبيق عند أول إعلان",
            ),
            notMerged = "وحدات الإعلان تُحفظ في المشروع المصدَّر؛ الـAPK يحمل المعرّف والصلاحيات لكن لا يعرض إعلاناً حتى تضيف مكوّن الإعلان.",
            docs = "https://developers.google.com/admob/android/quick-start",
        ),
        LibEntry(
            id = UNITY,
            name = "إعلانات Unity",
            description = "إعلانات للألعاب.",
            icon = "hub",
            coordinate = "com.unity3d.ads:unity-ads:4.12.0",
            fields = listOf(
                LibField("gameId", "معرّف اللعبة", "أرقام من لوحة Unity", rule = LibRule.NumericId),
                LibField("testMode", "وضع الاختبار", "إعلانات تجريبية", toggle = true),
            ),
            merges = listOf(
                "unity-ads تُنزَّل وتُحوَّل إلى dex وتدخل الـAPK",
                "صلاحية INTERNET تُدمج في البيان",
            ),
            notMerged = "معرّف اللعبة يُمرَّر في الكود لا في البيان؛ لذلك يُكتب في المشروع المصدَّر فقط، والـAPK لا يعرض إعلاناً بعد.",
            docs = "https://docs.unity.com/ads/",
        ),
        LibEntry(
            id = MAPS,
            name = "خرائط Google",
            description = "عرض الخرائط.",
            icon = "map",
            coordinate = "com.google.android.gms:play-services-maps:19.0.0",
            fields = listOf(
                LibField("apiKey", "مفتاح API", "AIza… من Google Cloud", rule = LibRule.MapsKey, secret = true),
            ),
            merges = listOf(
                "play-services-maps تُنزَّل وتُحوَّل إلى dex وتدخل الـAPK",
                "صلاحيات INTERNET والموقع تُدمج في البيان",
                "المفتاح يُكتب meta-data باسم com.google.android.geo.API_KEY",
                "مكوّن «خريطة» يظهر في المحرر بعد التفعيل",
            ),
            notMerged = "الخريطة تُرسم في المحرر كإطار تخطيط؛ البلاطات الحقيقية تحتاج مفتاحاً مفعّلاً في Google Cloud.",
            docs = "https://developers.google.com/maps/documentation/android-sdk/start",
        ),
        LibEntry(
            id = ROOM,
            name = "Room",
            description = "قاعدة بيانات محلية بجداول واستعلامات.",
            icon = "database",
            coordinate = "androidx.room:room-runtime:2.6.1",
            fields = listOf(
                LibField("db", "اسم قاعدة البيانات", "مثل pantry.db", LibRule.PackageName),
            ),
            merges = listOf(
                "الاعتمادية تُصدَّر في بناء Gradle للمشروع",
                "اسم القاعدة يُكتب في ملف الإعدادات المصدَّر",
            ),
            notMerged = "Room يحتاج معالج تعليقات (KSP) لبناء الأصناف، ولا يعمل على الهاتف. "
                + "الاعتمادية تُصدَّر، والأصناف تُكتب يدوياً أو على حاسوب.",
        ),
        LibEntry(
            id = WORK,
            name = "WorkManager",
            description = "مهام مؤجلة تعمل بعد إغلاق التطبيق.",
            icon = "schedule",
            coordinate = "androidx.work:work-runtime-ktx:2.9.1",
            merges = listOf("الاعتمادية تُصدَّر في بناء Gradle للمشروع"),
            notMerged = "لا يوجد جدولة تعمل داخل المصمم؛ المكتبة تُضاف إلى المشروع المصدَّر فقط.",
        ),
        LibEntry(
            id = COIL,
            name = "Coil",
            description = "تحميل الصور من الروابط.",
            icon = "image",
            coordinate = "io.coil-kt:coil-compose:2.7.0",
            fields = listOf(
                LibField("cache", "تخزين مؤقت على القرص", "", toggle = true),
            ),
            merges = listOf(
                "الاعتمادية تُصدَّر في بناء Gradle للمشروع",
                "خيار التخزين المؤقت يُكتب في إعدادات المشروع",
            ),
            notMerged = "عرض الصور في المعاينة لا يستعمل Coil: المعاينة ترسم المربعات لا الشبكة.",
        ),
        LibEntry(
            id = RETROFIT,
            name = "Retrofit",
            description = "طلبات HTTP بواجهات معلنة.",
            icon = "cloud",
            coordinate = "com.squareup.retrofit2:retrofit:2.11.0",
            fields = listOf(
                LibField("base", "عنوان الخدمة", "https://api.example.com", LibRule.HttpsUrl),
            ),
            merges = listOf("الاعتمادية والعنوان الأساسي يُصدَّران مع المشروع"),
            notMerged = "لا يُنشأ كود الخدمة تلقائياً؛ الواجهات تكتبها أنت في المحرر.",
        ),
        LibEntry(
            id = NAV,
            name = "Navigation Compose",
            description = "تنقّل بين الشاشات بمسار واحد.",
            icon = "alt_route",
            coordinate = "androidx.navigation:navigation-compose:2.8.4",
            merges = listOf(
                "الاعتمادية تُصدَّر في بناء Gradle للمشروع",
                "مسارات الشاشات في التصميم تُكتب كمسارات تنقّل في المشروع المصدَّر",
            ),
            notMerged = "التنقّل في المعاينة يعمل بمحرّك المصمم لا بـ Navigation؛ السلوك متشابه لا متطابق.",
        ),
        LibEntry(
            id = BILLING,
            name = "Play Billing",
            description = "مشتريات داخل التطبيق.",
            icon = "payments",
            coordinate = "com.android.billingclient:billing-ktx:7.0.0",
            fields = listOf(
                LibField("sku", "معرّف المنتج", "مثل premium_monthly"),
            ),
            merges = listOf("الاعتمادية ومعرّف المنتج يُصدَّران مع المشروع"),
            notMerged = "لا يمكن اختبار الشراء على الهاتف هنا: يحتاج حساب مطوّر ومنتجاً معتمداً في Play Console.",
        ),
        LibEntry(
            id = AUTH,
            name = "تسجيل الدخول",
            description = "شاشة دخول بمزوّدي الهوية الذين تختارهم، مع خيارات الأمان.",
            icon = "login",
            coordinate = "com.google.android.gms:play-services-auth:21.2.0",
            fields = listOf(
                LibField("google", "Google", "زر «الدخول بحساب Google» في الشاشة", toggle = true),
                LibField("apple", "Apple", "الدخول بمعرّف Apple (يتطلب حساب مطوّر Apple)", toggle = true),
                LibField("facebook", "Facebook", "الدخول بفيسبوك (يتطلب App ID)", toggle = false),
                LibField("github", "GitHub", "الدخول بـGitHub (يتطلب OAuth App)", toggle = false),
                LibField("email", "البريد وكلمة المرور", "حقول البريد وكلمة المرور مع تحقق", toggle = true),
                LibField("phone", "رقم الهاتف", "رمز يُرسل برسالة نصية", toggle = false),
                LibField("anonymous", "دخول مجهول", "حساب مؤقت بلا بيانات", toggle = false),
                LibField("magic", "رابط سحري", "رابط يُرسل بالبريد يفتح الحساب", toggle = false),
                LibField("biometric", "فتح ببصمة أو وجه", "قفل التطبيق بالبصمة بعد أول دخول", toggle = false),
                LibField("remember", "تذكّر الدخول", "يبقى الدخول محفوظاً بعد إغلاق التطبيق", toggle = true),
                LibField(
                    "webClientId", "معرّف عميل الويب", "…apps.googleusercontent.com من Google Cloud",
                    LibRule.None,
                ),
            ),
            merges = listOf(
                "شاشة دخول بمزوّدي الهوية المفعّلين تُضاف إلى شاشات التصميم",
                "الاعتمادية تُصدَّر في بناء Gradle للمشروع، وزر الدخول بمكوّناته",
                "الأزرار تُرسم في المعاينة بحالاتها: عادي، مضغوط، معطّل",
            ),
            notMerged = "لا يعمل دخول حقيقي داخل المصمم: الشاشة تُبنى وتُصدَّر، "
                + "والمصادقة تحتاج تشغيل التطبيق المصدَّر ومعرّف عميل من كل مزوّد. "
                + "Phone وApple وFacebook وGitHub تحتاج تسجيل تطبيق عند المزوّد قبل أن تعمل.",
            docs = "https://developers.google.com/identity/sign-in/android/start",
        )
    )


    fun of(id: String): LibEntry? = ALL.firstOrNull { it.id == id }

    /** the meta-data a library writes into the manifest, from the values the person typed */
    fun metaData(id: String, fields: Map<String, String>): List<Pair<String, String>> = when (id) {
        ADMOB -> fields["appId"]?.takeIf { it.isNotBlank() }
            ?.let { listOf("com.google.android.gms.ads.APPLICATION_ID" to it) } ?: emptyList()
        MAPS -> fields["apiKey"]?.takeIf { it.isNotBlank() }
            ?.let { listOf("com.google.android.geo.API_KEY" to it) } ?: emptyList()
        else -> emptyList()
    }

    /** the parts an enabled library contributes to the editor */
    fun parts(id: String, fields: Map<String, String>): List<Pair<String, Kind>> = when (id) {
        MAPS -> listOf("خريطة" to Kind.Map)
        APPCOMPAT -> buildList {
            if (fields["drawer"] == "true") add("درج التنقّل" to Kind.NavRail)
            if (fields["fab"] == "true") add("الزر العائم" to Kind.Fab)
        }
        else -> emptyList()
    }
}

/** one library as the project holds it: on or off, and whatever was typed on its page */
@Serializable
data class LibConfig(
    val enabled: Boolean = false,
    val fields: Map<String, String> = emptyMap(),
) {
    fun value(key: String, fallback: String = ""): String = fields[key] ?: fallback
    fun flag(key: String): Boolean = fields[key] == "true"
}
