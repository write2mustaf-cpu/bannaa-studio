# PROGRESS

## الحالة: 1.39.0 — نسختان
- Lite: versionCode 51، الحجم 9,195,734 بايت (بلا مترجمات)
- Full: versionCode 1051، الحجم 19,921,553 بايت (ECJ 3.1MB + D8 7.6MB)
كلتاهما applicationId = ai.m3ecanvas.app ومفتاح التوقيع نفسه. minSdk 29. largeHeap مطلوب.
اختبارات نسخة Full: 410، صفر فشل. المرحلة 1 ينتظر تجربة المستخدم.

### منجز ومُختبر
1. **أنواع المشاريع — الواجهة والإنشاء**: شاشة «اختر نوع مشروعك» (6 بطاقات، أيقونة، وصف، الناتج)،
   حقول الاسم والحزمة وأقل إصدار، تحقق فوري من اسم الحزمة برسائل عربية، وزر إنشاء.
   الإنشاء يكتب ملفات النوع في مساحة عمل المشروع ويضيف `project.kind.json`،
   ثم يفتح المحرر على ملف `entry` الخاص بالنوع.
   - `data/ProjectKinds.kt` (المولّد + التحقق + `entry` + `kindFile`)
   - `ui/screens/ProjectKindScreen.kt` (الشاشة)
   - `ui/AppModel.kt` (`Route.ProjectKind`, `createCodeProject`, `openExistingCode`, `codeEntry`)
   - `ui/App.kt` (مسار الشاشة)، `ui/screens/CodeEditorScreen.kt` (فتح ملف البداية)
   - اختبارات: `ProjectKindsTest` (10)، `ProjectKindScreenTest` (3)، وتحديث `NavigationTest` (3)
2. **علم فلسطين** تحت علم سوريا (1.32.0): Vector، عمود واحد، 8dp، بلا انعكاس، `FlagsTest`.
3. **Intelligence** كمزوّد (1.31.0): جسم خاص بلا model/stream، مهلة 300، فحص `/health`.
4. **البث**: تجاهل الأسطر غير JSON مثل `: OPENROUTER PROCESSING`، وإظهار رسالة `error`.
5. **أيقونة التطبيق**: ستة مربعات على تدرّج نيلي→أزرق (vector + monochrome).

6. **صدق القدرة داخل التطبيق** (1.35.0): `data/ProjectCapability.kt` يقول لكل نوع ما يستطيع
   الهاتف فعله ولماذا لا يستطيع غيره، ويُعرض على كل بطاقة وفي حوار «لماذا؟»، مع شريط أعلى الشاشة،
   وزر «صدّر مشروعي الحالي (ZIP)» يعمل عبر FileProvider. اختبارات: 3 جديدة (القدرة، الحوار، ZIP).

7. **سجل أدوات البناء** (1.36.0):  — ECJ وkotlinc-embeddable وkotlin-stdlib وR8/D8
   وaapt2 وandroid.jar وapksig، لكل أداة رابطها من Maven ووزنها وترخيصها. تنزيل حقيقي مع تحقق SHA-1،
   وتقدم، وإلغاء، وفحص مساحة. معروضة في حوار القدرة على كل نوع عبر ،
   مع زر «نزّل الأدوات» وعدّاد المُنزَّل. اختبارات: 5 ().
   ملاحظة صادقة: التنزيل يعمل في التطبيق، لكن **الترجمة والتشغيل لم تُوصل بعد**.
8. **ECJ داخل التطبيق كـ dex** (1.37.0): المترجم مبني مسبقاً بـ d8 (3,117,800 بايت dex من
   3,160,927 بايت jar) ومضمّن في assets/tools/ecj/classes.dex. `build/EcjCompiler.kt` ينسخه إلى
   filesDir ثم يجعله للقراءة فقط، ويحمّله بـ DexClassLoader، ويستدعي
   org.eclipse.jdt.internal.compiler.batch.Main.compile بمخرجات المترجم نفسه.
   اختبار EcjAssetTest: الملف موجود، أكبر من 1MB، وبصمته dex.
   **لم يُختبر على جهاز**: تحميل الـdex وترجمة ملف فعلي لم يُنفذا بعد.
9. **المرحلة 0: الأعلام مستقلة** (1.38.0): خرج العلمان من بطاقة المطوّر، وصارا صفاً واحداً
   بين بطاقة المكتبات وبطاقة المطوّر، في المنتصف، 72×48 لكل منهما، بينهما 12dp، وفوقهما وتحتهما 16dp.
   اختبارات: SettingsFlagTest أعيدت كتابتها (الحجم، الفجوة 12dp، خارج كل بطاقة، فوق عنوان المطوّر)،
   وFlagsTest، وتحديث NoWebTest ليسمح بمجلد tools.
10. **المرحلة 1: مسار الكونسول كاملاً** (1.39.0): ECJ (dex مضمّن) ثم D8 (dex مضمّن 7.6MB) ثم تشغيل
    عبر DexClassLoader مع اعتراض System.out/err وstdin عبر PipedStreams. شاشة طرفية (تشغيل/إيقاف/إدخال/إرسال)
    على Route.Console، وباب إليها من شاشة الأنواع عند مشروع JavaConsole.
    اختبارات: ConsoleWiringTest (3). **لم يُجرّب على جهاز**: تحميل dex المترجم/D8 على ART غير مُثبت.
11. **Lite وFull** (1.39.0): أبعاد `edition`، أدوات البناء في `src/full/assets/tools` فقط،
    وEcjCompiler/InlineD8 يعلنان `available()` ورسالة «هذه نسخة Lite…» بدل خطأ ملف.
    **لم تُنتج نسختا ABI منفصلتان**: التطبيق بلا مكتبات native اليوم، فكلتاهما ستكون نسخة مكررة بالحرف.
12. **المرحلة 2: JAR** (1.40.0): `build/JarPackager.kt` يضغط الأصناف مع MANIFEST فيه Main-Class،
    و`build/LibraryBuild.kt` يترجم بـ ECJ ثم يضغط، وزر «ابنِ JAR» في شاشة الأنواع لمشروع JavaLib
    يشارك الملف عبر FileProvider. اختبارات: JarPackagerTest (2). **ينتظر تجربة المستخدم** على جهاز.
13. **علم اليابان** (1.41.0): `JapanFlag` مرسوم بـ Canvas (حقل أبيض وقرص أحمر قطره 3/5 الارتفاع،
    بحد `outlineVariant` كما العلمان الآخران)، 72×48، داخل صف الأعلام نفسه بفجوة 12dp.
    الاختبارات تعرف ثلاثة أعلام الآن.
14. **تقوية قسم المكتبات** (1.42.0): أُضيفت ست مكتبات إلى `LibraryManager.ALL`: Room وWorkManager
    وCoil وRetrofit وNavigation Compose وPlay Billing، لكل منها إحداثيات Maven دقيقة وحقول
    وإقرار صريح بما لا يُدمج (Room يحتاج KSP، Billing يحتاج Play Console).
    اختبارات: LibCatalogTest (5) + تحديث LibraryManagerTest. المجموع 13 صفحة، 11 بإحداثيات.
15. **صفحة تسجيل الدخول** (1.43.0): `LibraryManager.AUTH` — أحد عشر حقلاً: Google وApple
    وFacebook وGitHub والبريد وكلمة المرور والهاتف والدخول المجهول والرابط السحري والبصمة
    وتذكّر الدخول، ومعرّف عميل الويب. الاعتمادية play-services-auth، وإقرار صريح أن المصادقة
    لا تعمل داخل المصمم وأن كل مزوّد يحتاج تسجيل تطبيق عنده.
    **لم يُنفَّذ**: إدراج شاشة الدخول كمكوّن في لوحة Parts — يحتاج Kind جديداً في Tokens.kt
    ورسمه في المصمم والمعاينة.
16. **مكوّن تسجيل الدخول في لوحة Parts** (1.44.0): `Kind.SignIn("signIn")` + `KindSpec`
    (Containment، 320×180، افتراضي «تسجيل الدخول / بـGoogle أو البريد»)، ورسمه في
    `ui/canvas/Renderer.kt` كتلةً: عنوان + وصف + زرّان كبسوليان (Google ممتلئ بالأساسي، البريد
    بـprimaryContainer). اختبارات: SignInPartTest (3)، وتحديث TokensTest إلى 42 نوعاً. 421 اختباراً.
    **لم يُنفَّذ**: تصدير المكوّن إلى كود المشروع في `DesignSourceGen` (يخرج الآن كإطار عام)،
    وربط حقول صفحة المكتبات بمزوّدي الأزرار داخل المكوّن.
17. **المكوّن يصل إلى التطبيق المصدَّر** (1.45.0): `runtime/DesignView.kt` يرسم `Kind.SignIn`
    بالشكل نفسه: عنوان + سطر + كبسولتان (Google ممتلئ، Email بلون الحاوية). 421 اختباراً.
    **متبقٍ**: ربط مفاتيح صفحة المكتبات (AUTH) بعدد الأزرار داخل المكوّن.
### متبقٍ (بترتيب العمل)
1. **البناء الحقيقي لكل نوع**: APK للثلاثة الأولى، AAR، JAR، وتشغيل Java Console داخل التطبيق
   (طرفية تعرض المخرجات وتقبل الإدخال). المحرّك الحالي يبني مشروع التصميم فقط.
2. **الترخيص الفوري** (OAuth PKCE): يحتاج `client_id` و`redirect URI` مسجّلين عند المزوّد،
   ولا يوجد أي مفتاح داخل التطبيق. البديل الجاهز اليوم: «مفتاحي الخاص».
3. **محرك الدمج**: تنزيل Maven، حل التبعيات والتعارضات، dex، دمج الموارد وManifest.
4. **المكتبات**: كل مكتبة بمكوّناتها وخصائصها وأحداثها ودمجها في البناء.

### الخطوة التالية
بناء نوع `JavaConsole` أولاً لأنه الأرخص: `javac` + `java` من أدوات مضمّنة، وطرفية داخل التطبيق،
ثم `JavaLib` (JAR)، ثم `LibraryAar` (AAR)، ثم APK للأنواع الثلاثة.

## اكتشاف يغيّر خطة المرحلة 3 (تم التحقق من الكود، 1.40.0)

`build/apk/ApkAssembler.kt` موجود ويعمل فعلاً: يكتب `resources.arsc` و`AndroidManifest.xml`
و`classes.dex` ويوقّع بـ `com.android.apksig.ApkSigner` **داخل التطبيق** (v2/v3).
أي أن apksig ليس أداة خارجية يجب دمجها: هو مكتبة في classpath التطبيق الآن، و`BuildEngine` يستعملها
في السطر 306. و`ApkCheck.kt` يتحقق من الناتج بـ `ApkVerifier` دون أي تنفيذي خارجي.

معنى ذلك للمرحلة 3: **apksig مُنجز مسبقاً**، وaapt2 مطلوب فقط لتجميع XML إلى AXML.
لذلك أقصر طريق لـ APK من مصدر جافا:
1. ECJ: ترجمة `src/main/java/**.java` إلى classes (موجود).
2. D8 (InlineD8): classes إلى classes.dex (موجود).
3. قالب يبني واجهته في الكود بلا layout XML (View/LinearLayout برمجياً)، فيبقى المطلوب من الموارد
   Manifest + strings + theme فقط، وهي التي يكتبها ApkAssembler أصلاً.
4. ApkAssembler.sign بمفتاح المشروع (SigningKeys.kt) ثم ApkInstaller.

بهذا لا نحتاج aapt2 للمرحلة 3 إلا إذا أردنا دعم `res/layout/*.xml` الحقيقية.

## الخطوة التالية المحددة
- توصيل `SourceAppBuild`: ECJ + InlineD8 + ApkAssembler + ApkInstaller لقالب Java App بلا XML.
- بعدها: AAR (تغليف classes.jar + manifest) — لا يحتاج aapt2 إن خلا من موارد مُجمّعة.
- بعدها: aapt2 لأندرويد (بناء من AOSP أو نسخة موثوقة) لدعم layouts.
