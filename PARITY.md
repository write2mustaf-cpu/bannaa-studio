# PARITY — التطبيق الأصلي مقابل M3E Canvas

هذا الملف يطابق كل بند في المواصفات مع ما نُفّذ فعلاً، ومع الدليل على أنه يعمل.
كل ما لم أستطع اختباره مذكور صريحاً في آخر الملف، ولا أعدّه ناجحاً.

- المستودع: `write2mustaf-cpu/m3e-canvas`
- التطبيق: `android/` — Kotlin + Jetpack Compose + Material 3، بلا WebView ولا ملفات ويب.
- حزمة التطبيق: `ai.m3ecanvas.app`، `minSdk 29`، `targetSdk 36`، `compileSdk 36`.
- آخر تحديث: **1.14.2** (versionCode 24) — الخطوط والقوالب الستة: التفصيل الإنجليزي بنداً بنداً في
  `android/PARITY.md`، وهذا الملف يبقى مرجع المواصفات الأصلية.
- اختبارات: **182** اختبار (JVM + Robolectric Compose)، منها 24 متخطّى بتعليق، والباقي ناجح:
  `./gradlew :app:testDebugUnitTest` → `BUILD SUCCESSFUL`، `failures 0`، `errors 0`.

## ما تم بناؤه هنا، بأمر واحد

```
$ ./gradlew :app:assembleDebug :app:assembleRelease
BUILD SUCCESSFUL
$ ls -l app/build/outputs/apk/*/*.apk
app-release.apk     7,994,783 bytes   (موقّع بمفتاح الإصدار)
sha256           6a0c09d2cda3767c88fcc69c0782c07d0e6cfe435ef50c2053dfce4a02b4b44a
$ apksigner verify --print-certs app-release.apk
Signer #1 certificate DN: CN=M3E Canvas, OU=Android, O=M3E Canvas, L=Riyadh, C=SA
Signer #1 certificate SHA-256 digest: b99a31d6299a6124e40e08f53a9eee8d39043590213e18da05af2ba276c514f2
$ aapt2 dump badging app-release.apk | head -3
package: name='ai.m3ecanvas.app' versionCode='5' versionName='1.0.4'
minSdkVersion:'29'  targetSdkVersion:'36'
$ aapt2 dump xmltree --file AndroidManifest.xml app-release.apk | grep process
A: android:process=":builder"
```

لا يوجد `WebView` ولا `android.webkit` في الشيفرة (البحث الوحيد عن الكلمة هو نص «بلا WebView» في شاشة حول).

---

## 1) شاشة المشاريع — `ui/screens/ProjectsScreen.kt`

| البند | الحالة | الدليل |
|---|---|---|
| الشعار (دائرة مسننة + طبقات + الاسم) | منفّذ | `res/drawable/ic_gear_layers.xml` + `components/Logo` |
| بحث "Search projects" | منفّذ | `OutlinedTextField` بشكل كبسولة، يفلتر بالعنوان |
| زر AI بوجه المساعد | منفّذ | `AssistantFace` + `IconBtn("smart_toy")` |
| زر AI مكان زر + | منفّذ | الشريط العلوي: الشعار + زر المساعد فقط (`ProjectsScreen`)، وزر + أُزيل. `theTopBarHoldsTheLogoSearchAndOneAssistant` يتحقق من غياب + والاستيراد والرابط ومن حضور AI |
| استيراد ملف / فتح من رابط / تصدير الكل / ملاحظة الحفظ | منفّذ في الإعدادات | قسم «المكتبة» في `SettingsScreen`: `OpenDocument` + حوار الرابط (`#d=` base64 أو JSON مباشر) + `store.exportAll()` + `storageNote`؛ دوال `docTextFromLink` في `data/DesignLink.kt` |
| شبكة بطاقات بمعاينة حية | منفّذ | `ProjectCard` + `MiniFrame`: تُرسم شاشات المشروع الأولى بنفس `PartView` على خلفية لون ثيمه |
| الاسم، عدد الشاشات، الوقت، Open، ⋮ | منفّذ | `meta.screens` / `agoText(updatedAt, s.now)` / `Capsule("Open")` / قائمة ⋮ |
| لا تداخل بين الاسم والأزرار | منفّذ | تذييل البطاقة `Row`/`Column` حسب عرضها (عتبة 300dp) بدل تراكب `Box`؛ `theNameNeverSitsUnderTheOpenButton` يقيس حدود النص والزر على 320 و360 و412dp |
| الحذف يسأل أولاً | منفّذ | `⋮ ← حذف` يفتح `AlertDialog`؛ `deletingAProjectAsksFirst` و`cancellingTheQuestionKeepsTheProject` |
| ⋮ يفتح محرر الأكواد للمشروع | منفّذ | عنصر `s.codeEditor` في القائمة → `open(id)` ثم `Route.Code`؛ `theProjectMenuOpensTheEditor` |
| القوالب الستة بألوانها | منفّذ | `data/Templates.kt`: Reading list (amber/برتقالي)، Budget (blue/سماوي)، Trips (coral/وردي)، Workout log (blue)، Plant care (green)، Pantry (purple) |
| ملاحظة الحفظ المحلي + Export all | منفّذ في الإعدادات | نُقلا من شاشة المشاريع إلى قسم «المكتبة» |
| زر عائم Create project | منفّذ | `ExtendedFloatingActionButton` |

## 2) المصمم — `ui/screens/DesignerScreen.kt`, `Panels.kt`, `Inspector.kt`, `ui/canvas/*`

| البند | الحالة | الدليل |
|---|---|---|
| شريط جانبي: الشعار، المكونات، إضافة، الطبقات، الثيم، AI، وأسفله اللغة ومدخل المحرر | منفّذ | `DesignerRail` (88dp): اللغة → الإعدادات، وبلاطة `code` → `openCode()`. على الهاتف (بلا شريط) المدخل في `⋮` المصمم؛ `theRailCodeTileOpensTheEditorForTheOpenProject` و`theDesignerOverflowOpensTheEditorOnAPhone` |
| Parts: بحث + أقسام قابلة للطي + شبكة بعمودين + نجمة | منفّذ | `PartsPanel`: `LazyVerticalGrid(2)`, `Category` sections, `favorites` |
| كل المكونات الموجودة في الكود | منفّذ | `Kind` = 36 نوعاً = `KIND_SPEC` بالضبط (Actions/Navigation/Containment/Input/Media/Progress) |
| Theme: ألوان/أشكال/خطوط/حركة | منفّذ | `ThemePanel` بتبويبات |
| Brightness + Both + Contrast | منفّذ | `light/dark/bothModes` + `Contrast.Standard/Medium/High` |
| Palettes/Custom: 7 | منفّذ | `Palettes.ALL` = purple, blue, green, coral, amber, teal, mono + `custom` |
| Dynamic color + شرح | منفّذ | مفتاح + `dynamicOnHint/offHint` |
| شريط الأدوات: مؤشر، يد، إضافة شاشة، تشغيل، تراجع، إعادة، مسح، فتح | منفّذ | `ToolStrip` (المسح/الفتح داخل ⋮ في الهاتف) |
| إطارات 412×892 | منفّذ | `PHONE_W/H`، `frameSizeOf` |
| تبديل هاتف/سطح مكتب + اسم الشاشة فوق الإطار | منفّذ | شريحة الجهاز في `FrameOnCanvas` تنادي `toggleFrameDevice` (412×892 ↔ 1280×800) |
| خطوط إرشاد أثناء السحب | منفّذ | `snapDelta` + `GuideLines` |
| حدود تحديد بمقابس | منفّذ | `SelectionFrame`: إطار + 8 مقابس |
| أسهم منقطة منحنية | منفّذ | `CanvasArrows`: Bézier + `dashPathEffect` + رأس سهم |
| Ask an AI / Tidy / Undo tidy / رفع / تكبير − % + / ملاءمة | منفّذ | شريط التحكم أسفل اليمين في `CanvasArea` |
| لوحة الخصائص: الاسم و⋮، Design وTrigger | منفّذ | `Inspector` (+ تبويب Prompt) |
| Items: سحب للترتيب، تحديد، حذف، أيقونة، Add a tab | منفّذ | `ItemsEditor` + `DragHandle`: مقبض 48dp، كل 32dp سحب تبدّل موضعاً، ونفس الحركتين معروضتان كـ `customActions` لقارئ الشاشة؛ `TabReorderTest` يسحب صعوداً وهبوطاً |
| Text: أساسي، فرعي، أيقونتا البداية والنهاية | منفّذ | حقول + معاينة أيقونة |
| Style: خيارات الشكل | منفّذ | Variant chips |
| Scrolling: Hide on scroll | منفّذ | `hideOnScroll` (+ `collapseOnScroll` للـ FAB الممتد) |
| Size: منزلق + رقم، Half/Standard/Full، S/M/L، زوايا علوية/سفلية | منفّذ | `NumberSlider` + presets + `radiusTop/radiusBottom` |
| Align: شبكة 3×3 | منفّذ | `AlignGrid` يضبط `contentAlign/textAlign` |

## 3) المعاينة — `ui/screens/PreviewScreen.kt`

| البند | الحالة | الدليل |
|---|---|---|
| هاتف واحد كبير | منفّذ | تحجيم لملء المساحة مع `graphicsLayer` |
| الأزرار تنقل بين الشاشات | منفّذ | `goTo(action)` + `AnimatedContent` بانتقالات slide/fade/expand |
| المحتوى يتمرر | منفّذ | `verticalScroll` على طول الإطار |
| بطاقة تحكم: Back، اسم الشاشة، Close | منفّذ | `Surface` أعلى الشاشة |
| Pantry/Home: What's for dinner، بحث، شرائح، Today's picks، Recently viewed، New recipe، شريط سفلي | منفّذ | `Templates.pantry` — تم التحقق منه في `PantryTest` |
| Recipe: تبويبات Ingredients/Steps/Notes، صورة، معلومات، مكونات، Start cooking | منفّذ | نفسه، مع `action` إلى Cooking |
| Cooking: تقدم متموج، خطوة، مؤقت يعمل بإيقاف وإعادة، Next step، Back/Next | منفّذ | `wavy` + مؤقت يَعُد تنازلياً من 04:32 مع أزرار pause/refresh حيّة |
| اختبار التنقل | منفّذ | `InteractionTest.thePreviewsStartActionMovesToCooking`: Home → New recipe → Start cooking → Cooking + 04:32 |

## 4) الموجّه (Prompt) — `Inspector.PromptTab`, `core/Prompt.kt`

- تبديل Android/Web، نص مولّد من التصميم (وصف، مقاس، ألوان بأدوارها، الشاشات، المكونات، التنقل)، Copy، توسيع.
- اختبار: `PantryTest.thePromptCarriesTheDesign` يتحقق من `412×892`, `primary #6750A4`, أسماء الشاشات، "Start cooking"، وأقسام الألوان.
- `theArabicPromptIsInArabic` يتحقق من النسخة العربية (`## الألوان`).

## 5) إضافاتي

| البند | الحالة | الدليل |
|---|---|---|
| شاشة ترحيب: محرر الأكواد، المصمم المرئي، الإعدادات | منفّذ | `WelcomeScreen` بثلاث بطاقات، كل واحدة تفتح وجهتها: `openCode()` / `openDesigner()` / `Route.Settings`؛ `theCodeEditorOpensFromTheWelcomeWithoutAnyProject` و`theDesignerDoorOpensTheDesigner` |
| محرر الأكواد يُفتح دائماً (لا يرتد إلى المشاريع) | منفّذ | `AppModel.openCode/openDesigner` ينشئان مشروعاً عند الحاجة؛ وحُرّاس `Route.Code` في `App.kt` أُزيل (بقي حارسا Designer/Preview) |
| محرر الأكواد نفسه | منفّذ (1.0.5) | انظر القسم 6 أدناه |
| العربية RTL والإنجليزية | منفّذ | `core/I18n.kt` (~190 نصاً لكل لغة) + `LocalLayoutDirection`؛ اختبار Robolectric عربي |
| AI متعدد المزودين بمفتاح يدوي مشفر | منفّذ | `data/AiClient.kt` (6 مزودين) + `Store` يشفّر المفتاح بـ AndroidKeyStore/AES-GCM |
| AI ينشئ التصميم ويعدّله مباشرة | منفّذ | `sendChat` يرسل الدليل `core/AiGuide.kt` + المستند، و`applyChatDesign` يطبّق النتيجة كتصميم |
| الضغط على المكون يضيفه مع بقاء السحب | منفّذ | `PartTile` → `addPart`؛ السحب على اللوحة عبر `detectDragGesturesAfterLongPress` |

## 6) تناسق الهاتف

| البند | الحالة | الدليل |
|---|---|---|
| WindowInsets مرة واحدة | منفّذ | كل شاشة `Scaffold` (يعالج insets)، والمعاينة/الترحيب `windowInsetsPadding(safeDrawing)` |
| لا أزرار تحت شريط الحالة أو النافذة أو الكيبورد | منفّذ | `Scaffold` + `imePadding` الافتراضي في Material3، و`windowSoftInputMode=adjustResize` |
| لا مواضع ثابتة | منفّذ | لا `offset` مطلق إلا داخل الإطار نفسه (إحداثيات المستند) |
| لمس 48dp على الأقل | منفّذ ومُختبَر | `RoundIcon`: صندوق 48dp هو الهدف والدائرة 40dp داخله؛ `IconBtn` يمرّ به. `TouchTargetTest` يمشي على كل عنصر تفاعلي في كل شاشة ويرفض ما دون 48dp |
| عمودياً: لوحات أوراق سفلية والأدوات في ⋮ | منفّذ | `ModalBottomSheet` + قائمة ⋮ |
| أفقياً وتابلت: ثلاثة أعمدة | منفّذ | `maxWidth >= 840.dp` → Rail + Canvas + Panel(376dp)؛ اختبار `designerInLandscapeUsesThreeColumns`، وأُضيف بلاط Properties في الشريط (كانت الخصائص غير قابلة للفتح في التخطيط الموسّع) واختيار مكوّن على اللوحة يفتحها |
| اختبار 320/360/412 | منفّذ | `ScreenLayoutTest`: `w320dp`, `w360dp`, `w412dp`، عمودي وأفقي (`w892dp-h412dp`) |

## 6-ب) توحيد عناصر الواجهة — `ui/theme/Theme.kt` (`Radii`, `Lift`), `ui/components/Controls.kt`

| البند | الحالة | الدليل |
|---|---|---|
| سلّم أشكال واحد | منفّذ | `Radii` في `ui/theme/Shape.kt`: `sheet` 28dp (أعلى فقط)، `card`/`dialog` 24–28dp، `tile`/`field`/`menu` 20dp، و`icon`/`pill` دائرة كاملة. الورقة السفلية والبطاقة والبلاطة والحقل والقرص والقائمة كلها تسأل `Radii`؛ لا نصف قطر حرّ في الشاشات (يبقى فقط داخل رسم التصميم في `Renderer`/`PreviewScreen` لأنه جزء من التصميم نفسه) |
| سطح واحد للبطاقات | منفّذ | `AppCard`: `surface` + حدّ `outlineVariant` 1dp. بطاقة المشروع، بلاطة المكوّنات، فقاعة المحادثة، بطاقة الرفع، صفوف اللغات/اللوحات |
| سطح واحد للمنبثقات | منفّذ | `ModalBottomSheet` بلا `containerColor` مخصّص في المصمم ومحرر الأكواد (يرث سطح Material)، و`AppDialog` لكل الحوارات، و`AppMenu` لكل القوائم |
| كبسولة واحدة للاختيار | منفّذ | `Capsule`: المختار = `primary` + `onPrimary`، وغيره = `surface` بحدّ. تُستخدم في التبويبات، وخيارات الحجم/العرض، وشبكة المحاذاة، ولغة الإعدادات، ولوحات الثيم، وخيارات البناء (APK/Debug/Release/Orientation/Icon)، وشرائح المعاينة |
| قرص واحد للأفعال | منفّذ | `RoundIcon`/`IconBtn`: هدف 48dp، دائرة 40dp، `primary` عند الاختيار، `surface` + حدّ خلاف ذلك. `AiDisc` (التدرّج) محفوظ لموضعَي التعريف بالمساعد فقط: رأس شاشة المشاريع، وشاشة المحادثة |
| حقل واحد | منفّذ | `AppField` وحده؛ لا `OutlinedTextField` خارج `Controls.kt` (فحص `grep`) |
| أيقونات ناقصة | منفّذ | `Icons.kt`: `ArrowUpward`, `ArrowDownward`, `FolderOpen`, `Link` — لا أيقونة مفقودة في القوائم |
| لا أزرار شكلية | منفّذ | فحص `grep` لـ `onClick = {}` و`TODO(`: صفر |
| الثيم يغيّر الواجهة كلها | منفّذ | كل لون من `MaterialTheme.colorScheme` (لا لون ثابت)، وتبديل اللوحة/الوضع يمرّ عبر `M3ETheme` |
| الوضع الليلي | **كان معطوباً وأُصلح** | `ColorScience.labToRgb` كان يُرجع 0..1 بينما `rgbToHex` يقسم على 255، فكل لوحة مولّدة من بذرة (ليلي، تباين عالٍ، لون مخصّص) تخرج سوداء. صار يُرجع 0..255، وأُضيف إلى `TokensTest` شرطان: سطح ليلي ليس أسود، وتباين النص عليه ≥ 7:1 |

## 7) بناء APK — `build/*`, `ui/screens/BuildScreen.kt`

| البند | الحالة |
|---|---|
| زر أعلى الشاشة | منفّذ (`install_mobile` في شريط المصمم) |
| aapt2 / kotlinc / D8 / apksig / android.jar / jniLibs | **البنية منفّذة، والأدوات غير مضمّنة**: يفحص `Toolchain` وجودها في `filesDir/toolchain` أو `nativeLibraryDir/lib<name>.so` ويقول بالضبط ما الناقص |
| debug و release | منفّذ (اختيار النوع في الشاشة) |
| توقيع | منفّذ داخل الجهاز: مفتاح debug يُنشأ محلياً (BouncyCastle) ويُوقّع بـ `apksig` (v1/v2/v3) |
| سجل، تقدم، إلغاء | منفّذ (broadcast من العملية `:builder`، سجل حيّ في `LazyColumn`) |
| تثبيت، مشاركة | منفّذ (`PackageInstaller` + `FileProvider` + مشاركة ZIP للمشروع المولّد) |
| عملية منفصلة | منفّذ (`android:process=":builder"`، مؤكد في APK الناتج) |

**بصراحة:** بناء APK كامل **داخل الجهاز** لم أستطع إثباته: سلسلة الأدوات غير مضمّنة، ومترجم Kotlin يحتاج JVM لا يوجد في أندرويد. عند تشغيل البناء الآن يكتب المشروع المولّد كاملاً ثم يتوقف برسالة صريحة تسمّي الناقص. لا أقول إن هذا البند ناجح.

## 8) التسليم والاختبارات

```
$ ./gradlew :app:testDebugUnitTest
174 tests, 0 failures, 0 errors (24 skipped: لقطات الشاشة والاختبارات التي تحتاج جهازاً/سلسلة أدوات)
BUILD SUCCESSFUL
```

## 6) محرر الأكواد — `ui/screens/CodeEditorScreen.kt`, `ui/editor/CodeText.kt`, `data/ProjectFiles.kt`

| البند | الحالة | الدليل |
|---|---|---|
| المشروع كملفات على القرص | منفّذ | `ProjectFiles`: أول فتح يكتب مشروع Gradle كاملاً + `design.json`، ولا يُعاد التوليد بعدها (`anEditedFileIsNotRegeneratedOnTheNextOpen`) |
| شجرة ملفات | منفّذ | عمود 240dp على الشاشات ≥720dp، وورقة سفلية على الهاتف؛ `aWideWindowShowsTheTreeBesideTheEditor` و`theProjectOpensAsFilesWithTheDesignFirst` |
| تبويبات | منفّذ | فتح/إغلاق، الملف المفتوح مميّز؛ `aKotlinFileOpensFromTheTreeAndIsSavedByItself` |
| تلوين الشيفرة | منفّذ | `CodeText.tokens`: Kotlin/JSON/XML/Markdown/properties — تعليقات، نصوص، أرقام، كلمات، تعليقات توضيحية، وسوم؛ 5 اختبارات في `CodeTextTest` |
| أرقام أسطر | منفّذ | عمود أرقام بخط ثابت يتمرّر مع النص (`code-gutter`) |
| بحث واستبدال | منفّذ | شريط بحث مع عدد النتائج، السابق/التالي، استبدال، استبدال الكل؛ `findAndReplaceAllChangeTheText` |
| تراجع وإعادة | منفّذ | `EditHistory` (لقطات، سقف 200) + زرّا الشريط؛ `undoTakesTheTypingBack` و3 اختبارات منطقية |
| حفظ تلقائي | منفّذ | بعد 700ms من التوقف، ومؤشر «محفوظ/لم يُحفظ بعد»؛ الاختبار يقرأ الملف من القرص |
| ملف جديد | منفّذ | حوار مسار → `ProjectFiles.create`؛ المسار الذي يخرج من المجلد مرفوض (`aPathThatClimbsOutOfTheFolderIsRefused`) |
| إعادة التوليد مع نسخة | منفّذ | `regenerate` يحفظ zip قبل الكتابة؛ `regeneratingKeepsWhatWasThereInAZipFirst` |
| مشاركة المشروع | منفّذ | `zip()` + `FileProvider` من قائمة ⋮ |
| `design.json` يطبّق على التصميم | منفّذ | زر Apply يمرّ إلى `applyDocText` ويعلن الخطأ إن لم يكن JSON صالحاً |
| الملفات المُعدَّلة تصل إلى البناء | منفّذ | `BuildRequest.workspaceDir`: `BuildEngine` ينسخ مساحة العمل بدل التوليد، ويحدّث `design.json`؛ `theFilesEditedInTheEditorAreTheOnesThatLeaveThePhone` |
| تصريف Kotlin داخل التطبيق | **غير منفّذ** | لا مترجم Kotlin على الجهاز؛ البناء على الجهاز يشغّل المفسّر المضمّن. الملفات تُصدَّر إلى Android Studio |
| إكمال تلقائي / LSP / git | **غير منفّذ** | لا شيء منه يُدّعى |

توزيع الاختبارات:

| الملف | العدد | يغطي |
|---|---|---|
| `TokensTest` | 8 | الألوان (seed→scheme، فاتح/داكن، تباين)، 36 مكوناً، المقاسات، العرض المقدّر |
| `PantryTest` | 14 | القوالب الستة، بنية Pantry، كل `action` يشير لشاشة موجودة، بقاء الأجزاء داخل الإطار، JSON ذهاباً وإياباً، النص المولّد (عربي/إنجليزي)، Tidy والخطوط الإرشادية |
| `GeneratorTest` | 4 | توليد مشروع Kotlin كامل من التصميم + قراءة رد AI |
| `ScreenLayoutTest` | 7 | تركيب الشاشات على 320/360/412، أفقي، معاينة، إعدادات/بناء/AI، عربي RTL، على SDK 29 و34 |
| `InteractionTest` | 4 | الضغط على مكوّن يضيفه، تغيير اللوحة يعيد تلوين المستند، المعاينة تنتقل Cooking، تعديل الخاصية يُسجَّل في التراجع |
| `TabReorderTest` | 2 | سحب مقبض العنصر يبدّل موضع التبويب صعوداً وهبوطاً |
| `StoreRecoveryTest` | 5 | نسخة قبل كل حفظ، استرجاع مستند تالف من نسخته، ترقية فهرس قديم مع الاحتفاظ به، نسخة عند الحذف، تدوير النسخ إلى 5 |
| `NavigationTest` | 5 | بطاقات الترحيب تفتح وجهتها وتنشئ مشروعاً عند الحاجة، ومداخل المحرر الثلاثة (⋮ المشروع، ⋮ المصمم، شريط التابلت) |
| `ProjectsScreenTest` | 6 | الشريط العلوي بلا استيراد/رابط/زائد، تأكيد الحذف وإلغاؤه، ولا تداخل بين الاسم وزر الفتح على 320/360/412dp |
| `CodeTextTest` | 10 | التلوين لكل لغة، البحث بحالة الأحرف، الاستبدال الكل، تراجع/إعادة |
| `ProjectFilesTest` | 6 | التوليد مرة واحدة، عدم الكتابة فوق تعديل، رفض المسار الخارج، نسخة قبل إعادة التوليد، zip كامل |
| `CodeEditorTest` | 6 | فتح المشروع كملفات، فتح ملف Kotlin من الشجرة، حفظ تلقائي على القرص، تراجع، بحث واستبدال، 320dp، نافذة عريضة |

---

## ما لم أختبره (ولا أدّعي نجاحه)

1. **التشغيل على جهاز أو محاكي حقيقي**: لا يوجد جهاز متصل ولا `/dev/kvm` في هذه البيئة، لذا لم ألتقط لقطات شاشة، ولم أختبر التثبيت الفعلي، ولا سلوك الكيبورد/الشريط على جهاز.
2. **أندرويد 10 و14 على جهاز فعلي**: اختبارات Robolectric على SDK 29 و34 هي أقرب ما توفّر، وليست بديلاً عن جهاز.
3. **بناء APK داخل التطبيق**: البنية والتوقيع والسجل والتثبيت منفّذة، لكن سلسلة الأدوات (aapt2/kotlinc/d8/android.jar/zipalign) غير مضمّنة، والبناء يتوقف بذلك صراحةً.
4. **الذكاء الاصطناعي عبر الشبكة**: الشيفرة والمفتاح المشفّر وتطبيق التصميم مختبرة منطقياً (قراءة رد JSON)، لكن لم أجرِ نداءً حقيقياً بمفتاح.
5. **سحب مكوّن من اللوحة وإفلاته على اللوحة**: السحب داخل اللوحة منفّذ، والإضافة بالضغط منفّذة ومختبرة؛ السحب بين اللوحة واللوحة غير منفّذ (الضغط يضيف).
6. **التزامن بين لون الثيم في النظام (Dynamic color)** يعتمد على `dynamicLightColorScheme` عند توفره؛ لم يُختبر على جهاز يدعمه.
7. **RTL الكامل لكل شاشة بالبكسل**: تحقّقت من الاتجاه ومن نصوص عربية، لا من كل شاشة بصرياً.
8. **محرر الأكواد**: الملفات والتبويبات والبحث والتراجع تعمل وتُختبر، لكن لا تصريف ولا إكمال تلقائي؛ والتحرير على جهاز حقيقي بخط عربي/إيموجي لم يُختبر.
9. **الاسترجاع من نسخة احتياطية**: مُختبَر على الملفات في Robolectric، ولم يُجرَّب على جهاز بعد إفساد ملف حقيقي.

## سجل المراحل

- **المرحلة 1**: تشخيص بالدليل لكل عنصر واجهة (انظر جدول التشخيص في PR).
- **المرحلة 2 (1.0.4)**: نسخ احتياطية ونسخة صيغة للمكتبة، فتح محرر الأكواد من أربعة مداخل، بطاقات الترحيب تفتح وجهتها، شاشة المشاريع (AI مكان +، نقل الاستيراد/الرابط/التصدير/الملاحظة إلى الإعدادات، بطاقة بلا تداخل، حذف يسأل)، بلاطة GitHub الشكلية صارت مدخل المحرر.

## الفروق المقصودة عن نسخة الويب

- سحب مكوّن من لوحة الأجزاء إلى اللوحة يعمل في الشاشات العريضة (سطح المكتب/التابلت)؛ على الهاتف اللوحة ورقة سفلية فلا يمكن السحب منها إلى اللوحة، والضغط يضيف.
- ارتفاع المكوّن يُسحب فقط حيث للمكوّن ارتفاع حرّ (بطاقة، صورة، خريطة، صندوق، ورقة سفلية، شريط جانبي، كاروسيل)؛ الزر والنص لهما ارتفاع من نوعهما.
- بناء APK يحتاج سلسلة أدوات خارجية؛ نسخة الويب تكتفي بالتوليد والمشاركة.

---

# الجولة 1.1.0 — الاسم، القوالب، واللوحة بلا أدوات

| البند | الحالة | الدليل |
| --- | --- | --- |
| الاسم «بنّاء ستوديو – Bannaa Studio» في كل الشاشات وتحت الأيقونة | منفّذ | `values/strings.xml` و`values-ar/strings.xml`، `I18n.appName`، الشعار في `Common.kt`؛ لا يبقى «M3E Canvas» في `app/src/main` (تحقّق بـ`grep`) |
| أيقونة تكيفية جديدة (خلفية متدرجة + ثلاث قطع + monochrome) | منفّذ | `drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `mipmap-anydpi-v26/ic_launcher.xml` و`ic_launcher_round.xml` |
| بطاقة المشروع تفتح المشروع بلمسة | منفّذ ومُختبَر | `HomeScreenTest.theCardItselfOpensTheProject`؛ هدف اللمس طبقة شفافة كاملة فوق البطاقة مع `clearAndSetSemantics` حتى لا يبتلع قارئ الشاشة الاسم والأزرار |
| قوالب جاهزة عند الإنشاء (٦ + فارغ) | منفّذ ومُختبَر | `core/Templates.kt` يبني تصاميم حقيقية بإطارات وروابط، `HomeScreenTest.creatingAProjectOffersTheSixTemplates`، `TemplatesTest` (٦ اختبارات: الحدود، التراكب، الروابط، الألوان، العربية، المطبخ) |
| حذف شريط الأدوات (مؤشر/يد/إضافة شاشة/تشغيل/ترتيب) | منفّذ ومُختبَر | `DesignerScreen` بلا `ToolStrip`؛ `CanvasDropTest.theToolsAreGoneAndTheZoomIsWhatIsLeft` |
| الأدوات الزائدة في ⋮ | منفّذ ومُختبَر | القائمة تحوي إضافة شاشة، تشغيل، ترتيب، تراجع عن الترتيب، مسح، محرر الأكواد، تصدير |
| الشريط العائم = التكبير − % + والملاءمة فقط | منفّذ ومُختبَر | `zoom-bar` في `DesignerScreen` |
| مساحة عمل أوسع | منفّذ | حذف الشريط يحرّر ارتفاعًا، و`fitZoom` يستخدم هامش 8dp بدل 16dp |
| سحب بلا ضغط مطوّل | منفّذ | `detectDragGestures` بدل `detectDragGesturesAfterLongPress` في `CanvasStage` |
| رفع المكوّن أثناء السحب (تكبير 4% وظل) | منفّذ | `graphicsLayer` في `GroupOnFrame` |
| توهّج شاشة الإفلات | منفّذ | إطار الشاشة يصير 2dp أساسيًا مع `shadow` أثناء السحب |
| نقرة اهتزاز عند التقاط الخط الإرشادي | منفّذ | `HapticFeedbackType.TextHandleMove` مرة واحدة عند بدء الالتقاط |
| منع خروج المكوّن من شاشته | منفّذ ومُختبَر | قصّ داخل `frameRect` في `onMoveTo`؛ `TemplatesTest.everyTemplateBuildsInsideItsScreens`، `CanvasDropTest.aDroppedPartLandsWhereTheFingerWas` |
| تحريك اللوحة وتكبيرها بالإصبعين | منفّذ | `detectTransformGestures` مع تكبير حول مركز الإصبعين |
| مقابض تحجيم 48dp | منفّذ ومُختبَر | `ResizeGrip`؛ `CanvasDropTest.resizingChangesTheWidthAndOnlyTheHeightsThatExist` و`theResizeGripOnlyExistsWhereASizeIsHonoured` |
| سحب مكوّن من لوحة الأجزاء إلى اللوحة | منفّذ (شاشات عريضة) | `PartTile` يبلّغ موضعه، `CanvasGeometry.toDesign` يحوّل النقطة، `AppModel.dropPart` يُنزل المكوّن داخل أقرب شاشة |
| لوحة الطبقات | موجودة ومُراجَعة | تحديد، أعلى/أسفل، حذف، إضافة/حذف شاشة (`Panels.kt`) |
| لوحة الخصائص (Design/Trigger، Items، Text، Style، Scrolling، Size، Align) | موجودة ومُراجَعة | `Inspector.kt` |
| العربية والإنجليزية | منفّذ ومُختبَر | `LanguageParityTest` يمرّ بعد إضافة نصوص القوالب |
| الاختبارات على 320/360/412 عمودي وأفقي | منفّذ | `ScreenLayoutTest` (320، 360، 412، و892×412 أفقي)، `TouchTargetTest` (412) |

## ما لم أختبره في هذه الجولة

1. **الأيقونة على مشغّل حقيقي**: الملفات صحيحة البنية (adaptive + monochrome) لكن لم أرها مرسومة على شاشة جهاز.
2. **السحب بإصبع حقيقي**: المنطق مختبر في النموذج وعلى مستوى التركيب، لكن إحساس السحب (الاهتزاز، الرفع، التوهّج) لم يُجرَّب على جهاز.
3. **السحب من اللوحة على الهاتف**: ورقة سفلية نمطية تحجب اللوحة، فالسحب متاح في التخطيط العريض فقط.
4. **بناء APK داخل التطبيق على جهاز**: لم يُشغَّل بعد في هذه الجولة.
5. **أندرويد 10 و14 على جهاز**: الاختبارات على SDK 29/34 في Robolectric فقط.

---

# الجولة 1.1.1 — سلسلة الأدوات: البنّاء يقرأ ما كتبه

| البند | الحالة | الدليل |
| --- | --- | --- |
| قارئ البيان الثنائي (`aapt2 dump` مكافئ) | منفّذ ومُختبَر | `build/apk/AxmlRead.kt`: مجمّع النصوص، خريطة الموارد، عُقد العناصر والسمات بأنواعها؛ `ApkCheckTest.theBinaryManifestReadsBackWithTheSameValues` يقرأ حزمة وإصدارًا ونشاطًا ونصًّا عربيًا |
| فحص المحاذاة أربعة بايت (`zipalign -c` مكافئ) | منفّذ ومُختبَر | `ApkCheck.verify` يقرأ إزاحات الرأس المحلي من الدليل المركزي؛ و`zipalign -c 4` على نفس الملف: `Verification successful` |
| التحقق من التوقيع بمُدقّق apksig (`apksigner verify` مكافئ) | منفّذ ومُختبَر | `ApkVerifier` داخل البناء؛ ويُقارن الشهادة بمفتاح البناء |
| فحص الجدول والتصميم والـdex | منفّذ ومُختبَر | رأس `RES_TABLE` وعدد الحزم؛ إعادة فكّ `design.json` إلى `Doc` ومقارنة عدد الشاشات؛ `dex\n` |
| لا نجاح كاذب | منفّذ ومُختبَر | `BuildEngine` يرمي استثناءً برسالة الفحص الفاشل؛ `ApkCheckTest.aTamperedApkIsCaught` (بايت مقلوب)، `aWrongDesignOrVersionIsCaught` (إصدار/حزمة/عدد شاشات) |
| سطر القدرات في شاشة البناء | منفّذ | `BuildCapabilities` + `s.capCheck` بالعربية والإنجليزية |
| إصلاح استثناء git لحزمة `ai.m3ecanvas.build` | منفّذ | كانت `build/` تُخفي ١٠ ملفات من البنّاء؛ صارت `/build/` و`/app/build/` و`/runtime/build/`، والحزمة متتبَّعة الآن |
| أدوات سطح المكتب في `jniLibs` | **لم تُضمَّن — والسبب** | `aapt2`/`d8`/`apksigner`/`zipalign`/`kotlinc` برامج ELF/JVM لـlibc سطح المكتب؛ لا تعمل على أندرويد (bionic/aarch64). تضمينها يضع ملفات لا تُنفَّذ أبدًا. المُضمَّن بدلًا منها هو نتيجة كل مرحلة محسوبة داخل العملية، ومُقارَنة بالأداة الحقيقية على هذا الجهاز |

## الاختبارات
`ApkCheckTest` ٥ اختبارات، والمجموع **174 تشغيلًا، 24 متخطّى، 0 فشل** (آخر تشغيل كامل، 1.3.0).

## ما لم أختبره
1. **البناء والتثبيت على جهاز**: لا جهاز ولا محاكي هنا؛ البناء داخل التطبيق مُثبَت على مستوى الملفات والـJVM فقط.
2. **`aapt2` على ملف بناه التطبيق بعد إضافة الفحص**: أُعيد الفحص على `two-screens-release.apk` الناتج عن نفس المحرّك: badging وzipalign وapksigner كلها ناجحة.

---

# الجولة 1.4.0 — الإعدادات والمساعد وخوادم الأدوات، ثم الأداء

## الإعدادات: بطاقات لا قائمة

| البند | الحالة | الدليل |
| --- | --- | --- |
| الإعدادات مقسّمة إلى بطاقات مؤطّرة (اللغة، المظهر، المساعد، خوادم MCP، المطوّر) | منفّذ | `ui/screens/SettingsScreen.kt` + `SettingsCard` بإطار `outlineVariant` وظل `Lift.card`؛ الملف مقسّم إلى `SettingsScreen.kt` / `SettingsAi.kt` / `SettingsMcp.kt` |
| اللغة: منتقي ببحث، العربية والإنجليزية | منفّذ ومُختبَر | `LanguagePicker`؛ `LanguageParityTest` يمنع أي نص إنجليزي في الواجهة العربية |
| المظهر: سبع لوحات + فاتح/داكن/النظام + التباين + اللون الديناميكي بشرحه | منفّذ ومُختبَر | `Palettes.ALL` مرسومة **أربعًا في السطر** (كل دائرة بلون 36dp داخل هدف لمس 48dp)؛ `TouchTargetTest.settings` يمرّ |
| لا زر أصغر من 48dp | منفّذ ومُختبَر | كل أزرار الحقول نُقلت من `trailingIcon` إلى صف كبسولات تحته؛ `TouchTargetTest` يمرّ على كل شاشة |

## المساعد: عشرون مزوّدًا ومفتاح مشفّر

| البند | الحالة | الدليل |
| --- | --- | --- |
| 20 مزوّدًا لكل واحد عنوانه ونموذجه ومفتاحه | منفّذ | `data/AiClient.kt` (`Provider` لكل مزوّد مع `baseUrl` و`models` و`keysUrl`)، و`AppSettings` تحفظ `AiConfig` لكل مزوّد على حدة |
| المفتاح مشفّر على الجهاز | منفّذ | `Store.KeyCrypto` — مفتاح AES-GCM في `AndroidKeyStore`، والنص المشفّر في `SharedPreferences` |
| إدخال المفتاح يدويًا، إظهاره، لصقه | منفّذ ومُختبَر | `SettingsAi.kt`؛ «إظهار/لصق» كبسولتان تحت الحقل، واختبار اللمس يمرّ |
| متقدّم: الحرارة، أقصى طول، المهلة، البث، تعليمات النظام | منفّذ | `AdvancedPanel`؛ `AiClient.complete(stream = true)` يقرأ `data:` سطرًا سطرًا ويبلّغ النص أثناء وصوله |
| اختبار اتصال بزمن الاستجابة | منفّذ | `AppModel.testConnection()` يقيس `System.nanoTime` ويعرض ms أو رسالة المزوّد كما هي |
| جلب النماذج مع بحث ومفضلة وقدرات | منفّذ | `AiClient.models()` + `ModelPicker` (بحث، نجمة، سياق/صور/أدوات) |
| حذف: بناء APK، حول، رابط GitHub، استيراد ملف، فتح من رابط، تصدير الكل | منفّذ ومُختبَر | حُذفت من الواجهة والدوال (`exportAll`، `docTextFromLink`، `DesignLink.kt`)، و11 مفتاح نص، و`ProjectsScreenTest` يؤكد غيابها |

## خوادم MCP

| البند | الحالة | الدليل |
| --- | --- | --- |
| نقلان: Streamable HTTP وSSE | منفّذ | `data/Mcp.kt`: `McpTransport.StreamableHttp` و`Sse`، مع `Accept: application/json, text/event-stream` وفكّ `event:`/`data:` |
| مصادقة: بلا / Bearer / ترويسات / OAuth 2.1 | منفّذ | `McpAuth` + `data/OAuth.kt` (client_credentials وrefresh_token) |
| initialize + tools + resources + prompts | منفّذ | `McpClient.initialize()`، `tools/list`، `resources/list`، `prompts/list` |
| موافقة قبل التنفيذ + «اسمح دائمًا» | منفّذ | `AppModel.pendingTool` وبطاقة `ToolCard` في المحادثة: «سماح» / «اسمح دائمًا» |
| سجل كل استدعاء | منفّذ | `AppModel.toolLog` (الخادم، الأداة، المدخل، النتيجة، النجاح، الزمن) |
| إعادة الاتصال | منفّذ | ثلاث محاولات بتباعد متزايد في `McpClient.call` |
| الأدوات تصل إلى المحادثة وتعود نتيجتها للمساعد | منفّذ | `AiClient.ToolSpec` / `ToolCall`، و`ChatMessage.calls`، و`AppModel.runTool(serverId, tool, input)` يضيف النتيجة ويكمل الدور |

## الأداء

| البند | الحالة | الدليل |
| --- | --- | --- |
| ملف مكتبة المشاريع يُقرأ مرة واحدة | منفّذ ومُختبَر | `Store.index()` يخزّن النتيجة مع بصمة `lastModified:length`؛ `CacheTest.theLibraryFileIsParsedOnceWhileItDoesNotChange` (نفس الكائن) و`aWriteIsVisibleOnTheVeryNextRead` |
| مستند المشروع يُفكّ مرة لكل مراجعة | منفّذ ومُختبَر | `AppModel.docFor(id, updatedAt)` + إبطال عند كل كتابة؛ `CacheTest.aDocumentIsParsedOncePerRevision` |
| قراءة المستندات خارج الخيط الرئيسي | منفّذ | `ProjectsScreen` يقرأ في `withContext(Dispatchers.IO)` داخل `LaunchedEffect` |
| قوائم كسولة | منفّذ | `LazyVerticalGrid` للمشاريع، `LazyColumn` للمحادثة والإعدادات |
| Baseline Profile داخل APK | منفّذ | `app/src/main/baseline-prof.txt` + `androidx.profileinstaller:profileinstaller:1.4.1`؛ يُتحقّق بوجود `assets/dexopt/baseline.prof` في APK |
| وحدة Macrobenchmark (بدء بارد + تمرير) | منفّذ ويُبنى | `macrobenchmark/` (plugin `com.android.test`, `targetProjectPath = ":app"`)، ونوع بناء `benchmark` قابل للقياس؛ `:macrobenchmark:assembleBenchmark` و`:app:assembleBenchmark` → `BUILD SUCCESSFUL` |

## ما لم أختبره في هذه الجولة

1. **أرقام الأداء**: لم تُشغَّل المقاييس — `macrobenchmark` يحتاج جهازًا أو محاكيًا، وهذه البيئة بلا `/dev/kvm`. الوحدة تُبنى فقط.
2. **خادم MCP حي**: لا خادم في هذه البيئة؛ البروتوكول مكتوب كاملًا لكن أول اتصال حقيقي يحتاج تجربة.
3. **نداء مزوّد AI حقيقي**: يحتاج مفتاحًا؛ اختُبر تدفّق القراءة والتحليل فقط.
4. **OAuth بالمتصفح**: المنفَّذ `client_credentials` و`refresh_token` فقط، لا authorization code + PKCE.
5. **الأداء على جهاز حقيقي**: القياسات والانطباع (سلاسة التمرير) تحتاج جهازًا.

---

# الجولة 1.4.1 — السطوع والتباين يعملان فعلاً

اكتشفتُ العيب من لقطة شاشة حقيقية رسمها التطبيق، لا من قراءة الشيفرة: كان مفتاحًا مكتوبًا عليه «Dark» مربوطًا بخيار «اتبع النظام»، ولم يكن في التطبيق **أي** طريقة لاختيار الداكن يدويًا؛ ثم بعد إصلاح الخيار ظلّت الصفحة فاتحة لأن لوحة الألوان تُحسب من ثيم المشروع قبل معرفة السطوع الفعلي.

| البند | الحالة | الدليل |
| --- | --- | --- |
| السطوع ثلاثة خيارات: Light / Dark / Both | منفّذ | `SettingsScreen` — ثلاثة كبسولات، والمختار ممتلئ بالأساسي؛ `AppSettings.darkMode` |
| اختيار Dark يجعل الواجهة داكنة فعلاً | منفّذ ومُختبَر ومُشاهَد | `paletteOf(..., theme.copy(dark = dark))` في `App.kt`؛ `ThemeBrightnessTest.aDarkBrightnessTonesThePaletteDark` على اللوحات السبع؛ ولقطة `8b-settings-night.png` داكنة بالكامل |
| «Both» يتبع النظام | منفّذ | `darkMode == "system"` → `isSystemInDarkTheme()`، وإلا فثيم المشروع إن حدّد وضعًا |
| التباين ثلاثة: Standard / Medium / High | منفّذ ومُختبَر | `contrastOf(key)` → `ColorScience.Contrast`؛ `theThreeContrastWordsAreTheThreeContrastSteps` |
| الخيار يبقى بعد إعادة التشغيل | منفّذ ومُختبَر | `theChosenBrightnessIsKeptForTheNextStart` يقرأ الإعدادات من `Store` جديد |
| ترقية من النسخة السابقة | منفّذ | `followSystemDark=true` القديم يُقرأ كـ`darkMode="system"`، و`false` كـ`light` |
| لقطة ليلية في الاختبارات | منفّذ | `StoreShotsPhoneTest.settingsAtNight` → `8b-settings-night.png` |

**الاختبارات: 182 تشغيلًا، 0 فشل، 0 خطأ، 25 متخطّى.**

## ما لم أختبره في هذه الجولة
1. **السطوع على جهاز**: اللقطة من Robolectric بوضع `NATIVE`، ولم أبدّل الوضع الليلي في نظام هاتف حقيقي.
2. **التباين المتوسط والعالي بصريًا**: مُختبَر رقميًا (درجات اللون)، ولم ألتقط لهما لقطتين منفصلتين.

# الجولة 1.5.0 — الخروج، القائمة الثلاثية، وختم الحزمة

| البند | الحالة | الدليل |
|---|---|---|
| زر خروج مستقل أعلى المصمم | منفّذ ومُختبَر ومُشاهَد | `DesignerScreen` يضعه آخر الصف، دائري بإطار وظل بلون `primaryContainer`، 48dp؛ `DesignerBarTest.exitLeavesTheDesignerAndSavesTheProject`؛ ولقطة `2-designer.png` |
| زر ⋮ بنفس الشكل | منفّذ | نفس `IconBtn` بنمط الإطار والظل، هدف 48dp |
| القائمة ثلاثة بنود فقط | منفّذ ومُختبَر | مشاريع / تصدير / محرر الأكواد؛ `DesignerBarTest.theMenuHoldsThreeRows` يعدّ العقد القابلة للنقر داخل النافذة |
| إزالة العنوان وعلامة المشروع من الشريط | منفّذ | لم يبقَ في الصف إلا الأزرار الستة |
| حماية الحزمة: تشفير المحتوى | منفّذ ومُختبَر | `Seal.packPayload` + AES-256-GCM؛ `ApkBuildTest` يتحقق أن الحمولة لا تحتوي نص التصميم |
| المفتاح مرتبط بالتوقيع أو مضمّن | منفّذ ومُختبَر | `Seal.key` عبر HKDF-SHA256؛ `SealTest.anotherSignerCannotOpenThePayload`، و`anEmbeddedKeyIgnoresTheSignerButTheSaltStillCounts` |
| بصمة كل ملف داخل الحزمة | منفّذ ومُختبَر | `SealManifest.entries` + `SealedDesign.problemsFor`؛ `aPatchedDexIsNamed`، `aCopySignedBySomeoneElseIsNamed` |
| التطبيق يفحص نفسه قبل الرسم | منفّذ | `SealedDesign.open` يُستدعى قبل `readDesign` في `RuntimeActivity` |
| الاستجابة: تسجيل / خروج صامت / انهيار عشوائي | منفّذ | `SealedDesign.react`؛ الاختيار يُحفظ في `BuildSettings.onTamper` ويظهر في سجل البناء |
| مصدر المفتاح والاستجابة في الواجهة | منفّذ | قسم «حماية الحزمة» في `BuildScreen` بكبسولات ومفتاح تشغيل |
| صور المشاريع في التطبيق المبني | منفّذ (إصلاح) | `ApkAssembler` يكتب تحت `assets/`؛ قبل الإصلاح كانت الصور تُكتب خارجه فلا يجدها `AssetManager` |

**الاختبارات: 196 تشغيلًا، 0 فشل، 0 خطأ، 25 متخطّى.**

## ما لم أختبره في هذه الجولة
1. **التثبيت والتشغيل على جهاز**: لا يوجد جهاز ولا محاكي هنا؛ الـAPK بُني ووُقّع وتحقّق بـ`apksigner`، لكن أول تشغيل حقيقي عندك.
2. **سلوك التلاعب فعليًا**: «الخروج الصامت» و«الانهيار العشوائي» مُختبَران على منطق المقارنة (`problemsFor`)، لا على نسخة معدَّلة مثبَّتة على الهاتف.
3. **حدود الحماية**: الـdex يبقى مقروءًا لأن أندرويد لا يشغّل إلا dex صالحًا؛ الحماية تشفير المحتوى وكشف التعديل، لا إخفاء الكود.
4. **لقطة شاشة البناء الجديدة**: قسم الحماية لم يُلتقط له صورة بعد.

# الجولة 1.6.0 — القيمة تُختار من قائمة وتُكتب في حقل

| البند | الحالة | الدليل |
|---|---|---|
| حذف أزرار أنواع الأحداث نهائياً | منفّذ ومُختبَر | `FlowChips` أُزيل من الكود؛ `EventPanelTest.theKindsAreOneMenuAndNotARowOfButtons` يمرّ على التسعة ويتحقق أن لا واحد منها واقف كزر |
| قائمة منسدلة واحدة لكل حدث | منفّذ ومُختبَر | `DropdownField` + `AppMenu` في `EventEditor`؛ الاختبار نفسه يفتحها فيجد الأنواع كلها |
| «بلا حدث» داخل القائمة نفسها | منفّذ ومُختبَر | `EventPanelTest.theEventIsClearedFromTheSameMenu` |
| حقل نص واحد بعد الاختيار | منفّذ ومُختبَر | `choosingALinkLeavesExactlyOneFieldAndTypingFillsIt` يعدّ حقول النص: واحد لا أكثر |
| عنوان الحقل يشرح المطلوب | منفّذ | `valueLabel` لكل نوع: اسم الشاشة، الرابط، نص الرسالة، نص النافذة، الهاتف، نص المشاركة، نص الإرسال |
| «انتقال إلى صف» بالنص | منفّذ ومُختبَر | `frameNamed` يقبل الاسم أو المعرّف؛ `aScreenIsTypedByNameAndAnUnknownNameIsSaidSo`، والاسم المجهول يترك الحدث ناقصاً ويُعلن `eventNoScreen` |
| «اتصال» برقم مكتوب | منفّذ ومُختبَر | `aCallCarriesTheTypedNumber` |
| الحدثان (النقر والضغط المطول) بالنمط نفسه | منفّذ ومُختبَر | `theLongPressHasTheSameOneMenuShape` يجد قائمتين لا صفوف أزرار |
| الانتقالات قائمة لا أربعة أزرار | منفّذ | `DropdownField` للانتقال داخل فرع Navigate |
| المحاذاة شريط تمرير واحد بدل ٣×٣ | منفّذ ومُختبَر | `AlignSlider`؛ `theAlignmentIsOneSliderAndNotNineCells` يتحقق من شريط واحد تحت الوسم `align-slider` ويحرّكه إلى `bottomEnd` |
| الشبكة القديمة أُزيلت من الكود | منفّذ | `AlignGrid` لم يبقَ في المصدر |
| 320dp | منفّذ ومُختبَر | `EventPanelTest$Narrow` — القائمة والحقل يعملان على أصغر شاشة |
| أفقياً 892×412 | منفّذ ومُختبَر | `EventPanelTest$Landscape` — الشريط الجانبي يُمرَّر ثم القائمة والحقل |
| لقطات | مُشاهَدة | `t3-inspector-trigger.png` (قائمة + حقل لكل حدث)، `t4-inspector-align.png` (شريط المحاذاة) |

**الاختبارات: 207 تشغيلاً، 0 فشل، 0 خطأ، 27 متخطّى.**

## ما لم أختبره في هذه الجولة
1. **حقل «نافذة حوار» واحد**: العنوان لم يبقَ له حقل مستقل، فالنص المكتوب يذهب إلى متن النافذة ويظهر العنوان الافتراضي. أُبلغك بهذا لأنه الحقل الوحيد الذي كان له قيمتان.
2. **اللمس على جهاز**: كل ما سبق من Robolectric؛ لم أجرّب السحب على الشريط بإصبع حقيقي.
3. **لقطة لوحة الخصائص على الهاتف**: الورقة السفلية لا تدخل نافذة الالتقاط أصلاً (وهذا سابق لهذه الجولة)، فالصور من تخطيط التابلت.

# الجولة 1.14.0 — لون واحد للواجهة كلها، ولمسة بحجم الإصبع

| البند | الحالة | الدليل |
|---|---|---|
| لون الثيم يغيّر الواجهة كلها فوراً | منفّذ ومُختبَر بالبكسل | `AppearanceTest.everyPaletteRepaintsTheWholeInterface` يختار اللوحات السبع ويعدّ بكسلات `primary` على شاشة المشاريع: أكثر من 200 لكل لوحة، وأقل من 40 بقيةً من اللوحة السابقة |
| سبب العطل الأصلي | مُشخَّص | `App.kt` كان يبني اللوحة من `doc.paletteKey` وحده، و`Settings` يكتب في الإعدادات وحدها؛ فكان المربّع عليه علامة والواجهة على البنفسجي. الآن `resolvedPalette(settings, doc, dark)` و`resolvedDark(settings, doc)` مصدراً واحداً لكل سطح |
| الاختيار يُكتب في الاتجاهين | منفّذ ومُختبَر | `theSettingsAndTheThemePanelWriteTheSameChoice`: لوحة من الإعدادات تصل إلى المشروع، ولوحة/سطوع/تباين من المصمّم تعود إلى الإعدادات |
| الاختيار يبقى بعد إعادة التشغيل | منفّذ ومُختبَر | `theChoiceIsStillThereAfterARestart` |
| الوضع الداكن يغطّي النافذة كلها | منفّذ ومُختبَر | `darkModePaintsTheWindowDark` (سطوع النافذة < 0.35) و`WindowChromeTest.darkModePaintsTheWindowDarkAndTurnsTheBarIconsLight` |
| لا وميض أبيض أو بنفسجي عند الإقلاع | منفّذ ومُختبَر | `WindowChromeTest`: خلفية النافذة = `surface` للوحة المختارة (كورال)، وفي الداكن = سطح «تيل» الداكن؛ و`theWindowIsThePaletteSurface` يفشل لو رجع لون XML الثابت |
| أشرطة النظام تتبع اللوحة | منفّذ ومُختبَر | `isAppearanceLightStatusBars/NavigationBars` من `resolvedDark`؛ الاختباران يفحصان الحالتين |
| تدرّج الذكاء الاصطناعي من الثيم لا ثابتاً | منفّذ | `Controls.kt: AiGradient` صار لونين مشتقّين من `primary`/`tertiary` بدل `#6750A4→#2F6BFF`؛ تراه في `10-assistant.png` |
| لا لون حرفي في الواجهة | مُتحقَّق | البحث في `ui/` يترك `Color.White` على التدرّجات فقط (نصّ فوق لون أساسي) وألوان العلم السوري |
| كل زر 48dp على الأقل — الشاشات | منفّذ ومُختبَر | `TouchTargetTest` على المشاريع/المصمّم/المعاينة/البناء/الإعدادات/المساعد/الترحيب/المحرّر + 320 و360 وأفقي |
| كل زر 48dp على الأقل — اللوحات | منفّذ ومُختبَر (جديد) | أُضيف فحص للوحات: `partsPanel`، `themePanel`، `layersPanel`، `inspectorPanel`، `assistantPanel` |
| صفوف الطبقات الفرعية 40dp | مُصلَح | `Panels.kt`: `heightIn(min = 48.dp)`؛ كان الصف 40dp |
| سهم طيّ الطبقة 18dp | مُصلَح | صار داخل مربّع 48dp (`Box(size 48.dp)`) والرمز بقي 18dp |
| مربّعات اللوحات 41dp عرضاً | مُصلَح | ثمانية في صف واحد = 41dp؛ صارت أربعة في صفّين، كل خلية ≥48dp والقرص بقي 36dp (`PaletteSwatch`) |
| صف المزوّد في المساعد 46dp | مُصلَح | `AiChatScreen.kt`: `heightIn(min = 48.dp)` |
| الكتابة على القرص مرة واحدة لكل دفعة | منفّذ ومُختبَر | `WriteCoalescingTest.aBurstOfEditsIsOneWrite`: 40 تعديلاً = كتابة واحدة، والأخير هو المكتوب |
| الكتابة خارج الخيط الرئيسي | منفّذ ومُختبَر | `persist()` يجمع ثم يكتب على `Dispatchers.IO` بعد `WRITE_SETTLE_MS`؛ `theDesignerIsStillSavingWhileItIsUsed` يثبت أنها تصل بلا مغادرة الشاشة |
| الخروج والتراجع يكتبان فوراً | منفّذ ومُختبَر | `flushWrites()` في `exitToProjects` و`undo` و`redo` و`onCleared`؛ `leavingTheDesignerWritesAtOnce`، `undoAndRedoAreOnDiskWhenTheyReturn` |
| ضغط مزدوج على إرسال المساعد | منفّذ ومُختبَر | `RobustnessTest.aSecondSendWhileTheAssistantIsThinkingIsIgnored`: سؤال واحد في السجل |
| 320 و360 و412 وأفقي | منفّذ ومُختبَر | `theProjectsScreenHoldsAt320`، `theDesignerHoldsAt360`، `theDesignerHoldsTogetherInLandscape` |
| الكورية والصينية | منفّذ ومُختبَر | `I18nKo.kt` و`I18nZh.kt` (501 مفتاحاً لكل منهما)؛ `LanguageParityTest` صار يفحصهما: لا مفتاح ناقص ولا كلمة بقيت إنجليزية (سوى الأسماء التجارية والبروتوكولات) |
| لقطات | مُشاهَدة | `p3-theme.png` (اللوحات صفّان)، `1-projects.png`، `10-assistant.png` |

**الاختبارات: 290 تشغيلاً، 0 فشل، 27 متخطّى.**

## ما لم أختبره في هذه الجولة
1. **الوميض على جهاز حقيقي**: الإثبات أن خلفية النافذة تُضبط قبل أول إطار، لكن قياس «هل ترى الوميض بعينك» يحتاج هاتفاً.
2. **ألوان شريط النظام فعلياً**: قرأتُ `isAppearanceLightStatusBars` من الـcontroller، لا صور الشريط.
3. **السحب بإصبع حقيقي**: كل اللمس من Robolectric (أحجام وأحداث)، لا من شاشة.
4. **أداء الكتابة على جهاز**: الاختبار يعدّ الكتابات لا يَقيس زمن الإطار.
