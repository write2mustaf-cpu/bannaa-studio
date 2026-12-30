# Bannaa Studio — بنّاء ستوديو

<p align="center">
  <a href="https://github.com/write2mustaf-cpu/bannaa-studio/issues/new/choose">
    <img alt="الإبلاغ عن مشكلة" height="32"
         src="https://img.shields.io/badge/%D8%A7%D9%84%D8%A5%D8%A8%D9%84%D8%A7%D8%BA%20%D8%B9%D9%86%20%D9%85%D8%B4%D9%83%D9%84%D8%A9-d32f2f?style=for-the-badge&logo=github&logoColor=white">
  </a>
  <a href="https://github.com/write2mustaf-cpu/bannaa-studio/compare">
    <img alt="طلب سحب" height="32"
         src="https://img.shields.io/badge/%D8%B7%D9%84%D8%A8%20%D8%B3%D8%AD%D8%A8-1f6feb?style=for-the-badge&logo=git&logoColor=white">
  </a>
</p>

<p align="center">
  <sub>
    وجدت عطلًا؟ <a href="https://github.com/write2mustaf-cpu/bannaa-studio/issues/new/choose">أبلغ عنه</a> ·
    عندك تعديل؟ <a href="https://github.com/write2mustaf-cpu/bannaa-studio/compare">افتح طلب سحب</a> ·
    كيف تساهم؟ <a href="CONTRIBUTING.md">CONTRIBUTING.md</a>
  </sub>
</p>

A native Android studio for Material 3 Expressive screens. Design on the phone, preview the result,
and build a signed APK on the phone — with no WebView, no web files and no network.

Kotlin, Jetpack Compose, Material 3 Expressive. `minSdk 29`, `targetSdk 36`, package
`ai.m3ecanvas.app`.

## Download

The signed build is attached to the release:

| File | What it is |
|---|---|
| `bannaa-1.13.0-release.apk` | signed release build (R8, resources shrunk) |
| `bannaa-1.13.0-debug.apk` | debug build, unshrunk, for inspecting |

Every build is attached to its [release](https://github.com/write2mustaf-cpu/bannaa-studio/releases/latest).

## What it does

* **Projects** — live miniatures of every project drawn by the same renderer as the canvas, six
  templates each in its own palette (reading list, budget, trips, workout log, plant care, pantry),
  search, import and export, links.
* **Designer** — a rail of panels (parts, add, layers, theme, assistant, properties), a tool strip, a
  canvas of 412×892 phone frames and desktop frames with drag, alignment guides, selection grips and
  dashed action arrows, plus a properties inspector with three tabs (design, trigger, prompt).
  Phones get bottom sheets; from 840dp the rail, canvas and panel stand as three columns.
* **Preview** — one screen large, taps move between screens with their transitions, long screens
  scroll, timers count down and can be paused and reset.
* **Assistant** — any OpenAI-shaped endpoint with your own key, stored AES-GCM encrypted in the
  Android keystore. It drafts a whole design or edits the one on screen; the answer is applied only
  after you press apply.
* **Build** — a separate `:builder` process assembles the APK in-process: binary XML, resource table,
  icon, the runtime dex, apksig v2/v3 signing, then reads the file back before calling the build
  done. Logs every step, can be cancelled, installs or shares the result.

## The parts panel enters values one way

Every choice is a menu and a field, never a row of ready buttons: an event's kind is a single
"Event type" list with one text field under it that says what to type ("Screen name or id", "Link",
"Phone number" ...), transitions are a list, and alignment is one slider whose badge names the
position.

## Build from source

```bash
export ANDROID_HOME=$HOME/android-sdk      # platform 36 and build-tools 36
cd android
./gradlew :app:assembleDebug                # debug APK
./gradlew :app:assembleRelease              # R8 + shrunkResources
./gradlew :app:testDebugUnitTest            # 266 tests, 0 failures
```

The release build signs with `keystore.properties` at `android/` (see `app/build.gradle.kts`); without
it the debug key is used.

## الشفرة المصدرية (Source map)

كل شيء هنا مكتوب بـ Kotlin وCompose. المُصيِّر الذي تراه على اللوحة هو نفسه الذي يرسم مصغّرات
المشاريع، وهو نفسه الذي يُترجم إلى dex داخل الـ APK الذي يبنيه التطبيق لنفسه.

```
bannaa-studio/
├── android/
│   ├── app/                      التطبيق: الواجهة، النموذج، وباني الـ APK
│   │   ├── src/main/kotlin/ai/m3ecanvas/
│   │   │   ├── MainActivity.kt    نقطة الدخول الوحيدة
│   │   │   ├── core/              النموذج والثيم والترجمة والموجّه — بلا Compose
│   │   │   ├── data/              التخزين، ملفات المشاريع، المساعد، MCP
│   │   │   ├── ui/                كل بكسل: App، AppModel، ثم المجلدات التالية
│   │   │   │   ├── canvas/        اللوحة (سحب، تحديد، خطوط إرشاد) والمُصيِّر
│   │   │   │   ├── screens/       المشاريع، المصمم، المعاينة، الإعدادات، اللوحات
│   │   │   │   ├── components/    الأزرار الكبسولية، الحقول، البطاقات، الحوارات
│   │   │   │   ├── editor/        محرّر الأكواد ومُلوِّن النصّ
│   │   │   │   └── theme/         تحويل رموز الثيم إلى ألوان وأنماط
│   │   │   ├── build/             بناء APK داخل الجهاز (aapt2، dex، توقيع)
│   │   │   │   └── apk/           Axml، Arsc، Png، Manifest — بصيغة ثنائية بخط اليد
│   │   │   └── install/           تنصيب الناتج على الجهاز
│   │   ├── src/main/res/          الموارد: الأيقونة، القيم، values-ar
│   │   └── src/test/              الاختبارات: 266 اختبارًا
│   ├── runtime/                   المُصيِّر الذي يحمله الـ APK المولَّد داخل التطبيق
│   ├── macrobenchmark/            قياس الإقلاع والملف الأساسي
│   └── BUILD.md                   كيف يُبنى APK على الجهاز، خطوة بخطوة
├── .github/                       قوالب المشكلات وطلب السحب
├── PARITY.md                      بند بند: ما أُثبت أنه يعمل، وما لم يُختبر
├── STATUS.md                      سجل الجولات: ما فُعل وما تأجّل
├── CONTRIBUTING.md                كيف تساهم
└── LICENSE · NOTICE
```

| المجلد | ما فيه | ابدأ القراءة من |
|---|---|---|
| [`core/`](android/app/src/main/kotlin/ai/m3ecanvas/core) | النموذج (`Doc`، `Frame`، `Group`، `Item`)، رموز الثيم، الموجّه، الترجمة بخمس لغات، الترتيب التلقائي. لا يعرف شيئًا عن Compose. | [`Model.kt`](android/app/src/main/kotlin/ai/m3ecanvas/core/Model.kt) · [`I18n.kt`](android/app/src/main/kotlin/ai/m3ecanvas/core/I18n.kt) · [`Prompt.kt`](android/app/src/main/kotlin/ai/m3ecanvas/core/Prompt.kt) |
| [`data/`](android/app/src/main/kotlin/ai/m3ecanvas/data) | الحفظ المحلي، حزمة المشروع (استيراد/تصدير)، عميل المساعد، بروتوكول MCP، OAuth. | [`Store.kt`](android/app/src/main/kotlin/ai/m3ecanvas/data/Store.kt) · [`AiClient.kt`](android/app/src/main/kotlin/ai/m3ecanvas/data/AiClient.kt) |
| [`ui/`](android/app/src/main/kotlin/ai/m3ecanvas/ui) | [`App.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/App.kt) التنقّل، و[`AppModel.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/AppModel.kt) كل حالة التطبيق وأوامرها. | [`AppModel.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/AppModel.kt) |
| [`ui/canvas/`](android/app/src/main/kotlin/ai/m3ecanvas/ui/canvas) | اللوحة والإيماءات وحدود التحديد، و[`Renderer.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/canvas/Renderer.kt) الذي يرسم المكوّنات الثلاثين. | [`Renderer.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/canvas/Renderer.kt) |
| [`ui/screens/`](android/app/src/main/kotlin/ai/m3ecanvas/ui/screens) | الشاشات الخمس ولوحات المصمم (المكوّنات، الطبقات، الثيم، الخصائص، الموجّه). | [`DesignerScreen.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/screens/DesignerScreen.kt) · [`Inspector.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/screens/Inspector.kt) |
| [`ui/components/`](android/app/src/main/kotlin/ai/m3ecanvas/ui/components) | الأزرار والحقول والحوارات المشتركة — كل ما يلمسه الإصبع. | [`Common.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/components/Common.kt) · [`Controls.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/components/Controls.kt) |
| [`ui/editor/`](android/app/src/main/kotlin/ai/m3ecanvas/ui/editor) | محرّر الأكواد: الأسطر، الأرقام، التلوين. | [`CodeText.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/editor/CodeText.kt) |
| [`ui/theme/`](android/app/src/main/kotlin/ai/m3ecanvas/ui/theme) | من الرمز (`primary`) إلى اللون، والزوايا، والحركة. | [`Theme.kt`](android/app/src/main/kotlin/ai/m3ecanvas/ui/theme/Theme.kt) |
| [`build/`](android/app/src/main/kotlin/ai/m3ecanvas/build) | بناء APK داخل الجهاز: dex عبر D8، ثم [`apk/`](android/app/src/main/kotlin/ai/m3ecanvas/build/apk) لتوليد Axml وArsc وPng والتوقيع. | [`BuildEngine.kt`](android/app/src/main/kotlin/ai/m3ecanvas/build/BuildEngine.kt) · [`apk/ApkAssembler.kt`](android/app/src/main/kotlin/ai/m3ecanvas/build/apk/ApkAssembler.kt) |
| [`install/`](android/app/src/main/kotlin/ai/m3ecanvas/install) | تسليم الـ APK إلى مدير الحزم. | [`ApkInstaller.kt`](android/app/src/main/kotlin/ai/m3ecanvas/install/ApkInstaller.kt) |
| [`res/`](android/app/src/main/res) | الأيقونة والقيم، ومجلد `values-ar` للنصوص التي يقرأها أندرويد نفسه. | — |
| [`src/test/`](android/app/src/test/kotlin/ai/m3ecanvas) | 266 اختبارًا: واجهة تُضغط فعلًا، ومصيّر يُقارن بالصور، وبناء APK يُقرأ مرة أخرى. | [`PantryTest.kt`](android/app/src/test/kotlin/ai/m3ecanvas/PantryTest.kt) · [`SnapTest.kt`](android/app/src/test/kotlin/ai/m3ecanvas/SnapTest.kt) |
| [`runtime/`](android/runtime) | نسخة المُصيِّر التي تُشحن داخل الـ APK المولَّد، فتعمل بلا التطبيق. | [`DesignView.kt`](android/runtime/src/main/kotlin/ai/m3ecanvas/runtime/DesignView.kt) |
| [`macrobenchmark/`](android/macrobenchmark) | قياس زمن الإقلاع والملف الأساسي. | — |

## Licence

MIT — see `LICENSE` and `NOTICE`.
