# PARITY — what this build carries, and what it cannot

Two different questions get confused in one list, so they are answered separately:

1. **What the app does** — every item of the request, with the file that holds it and the test that
   proves it still works.
2. **What cannot be embedded** — the toolchain items (aapt2, a JVM-based Kotlin compiler, d8/r8,
   `android.jar`) that the request asks to be put inside the APK. They are named here with the reason,
   because the honest answer is not "done".

Build under test: `versionCode 24`, `versionName 1.14.2`, `ai.m3ecanvas.app`, minSdk 29, target 36,
signed with the store key `b99a31d6…c514f2`. 304 app tests + 23 runtime tests, 0 failures, 27 skipped.

---

## 1. The request, item by item

| # | Requested | Where | Proof |
|---|---|---|---|
| 1 | Projects screen: logo, search, AI face, import, link, `+` | `ui/screens/ProjectsScreen.kt` | `ProjectsScreenTest`, `HomeScreenTest` |
| 2 | Cards: live preview on the theme's own colour, name, screen count, time, Open, ⋮ | `ui/screens/ProjectsScreen.kt` | `ProjectsScreenTest`, `StoreShots` |
| 3 | Six templates: Reading list, Budget, Trips, Workout log, Plant care, Pantry | `core/Templates.kt`, offered by `ProjectsScreen.kt` | `TemplatesTest` |
| 4 | Local-save note, Export all, floating Create project | `ui/screens/ProjectsScreen.kt` | `ProjectBundleTest`, `ProjectsScreenTest` |
| 5 | Designer: sidebar with parts, add, layers, theme, AI; language and GitHub at the bottom | `ui/screens/DesignerScreen.kt` | `DesignerBarTest` |
| 6 | Parts panel: search, collapsible sections, two columns, star for favourites | `ui/screens/Panels.kt` | `LibraryTest`, `PanelShotsTests` |
| 7 | Theme panel: colours / shapes / type / motion tabs, brightness, contrast, palettes, dynamic colour | `ui/screens/Panels.kt`, `core/Tokens.kt` | `AppearanceTest`, `ThemeBrightnessTest`, `TokensTest` |
| 8 | Toolbar: pointer, hand, add screen, play, undo, redo, clear, open | `ui/screens/DesignerScreen.kt` | `DesignerBarTest`, `DesignerCanvasTest` |
| 9 | Canvas: 412×892 phone frames, phone/desktop switch, screen name above each frame | `ui/screens/Canvas.kt` | `DesignerCanvasTest`, `ScreenLayoutTest` |
| 10 | Alignment guides while dragging, selection border with handles | `ui/screens/Canvas.kt` | `CanvasDropTest`, `SnapTest` |
| 11 | Curved dotted arrows from buttons to screens | `ui/screens/Canvas.kt` | `DesignerCanvasTest` |
| 12 | Ask an AI, Tidy / Undo tidy, upload, zoom − % + and Fit | `ui/screens/DesignerScreen.kt` | `DesignerCanvasTest`, `SnapTest` |
| 13 | Inspector: component name, Design / Trigger tabs, items, text, style, scrolling, size, align | `ui/screens/Inspector.kt` | `InspectorFieldsTest`, `EventPanelTest`, `TabReorderTest` |
| 14 | Preview: one large phone, buttons move between screens, content scrolls, Back / name / Close card | `ui/screens/Preview.kt` | `PreviewScreenTest`, `PreviewInteractionTest`, `PreviewEventsTest` |
| 15 | Pantry walkthrough: Home, Recipe, Cooking with a running timer | `core/Templates.pantry` | `TemplatesTest`, `PantryTest` |
| 16 | Prompt tab: Android / Web, generated description, Copy, expand | `core/Prompt.kt`, `ui/screens/Inspector.kt` | `GeneratorTest`, `CodeTextTest` |
| 17 | Welcome screen: code editor, visual designer, settings | `ui/screens/Welcome.kt` | `HomeScreenTest`, `CodeEditorTest` |
| 18 | Arabic RTL and English, plus five more | `core/I18n.kt`, `core/Translations.kt` | `LanguageParityTest`, `RussianLanguageTest`, `TranslationTest` |
| 19 | AI chat, several providers, key stored encrypted, designs created and edited from chat | `ai/*`, `core/Keystore.kt` | `AiTransportTest`, `ProviderSettingsTest` |
| 20 | Tapping a part adds it; dragging still works | `ui/screens/Panels.kt`, `ui/screens/Canvas.kt` | `LibraryTest`, `CanvasDropTest` |
| 21 | WindowInsets once, nothing under the status/navigation bars or the keyboard, 48 dp targets, no overlap | `ui/theme/Insets.kt`, all screens | `InsetsTest`, `WindowChromeTest`, `TouchTargetTest` |
| 22 | Portrait: panels become bottom sheets; the rest in ⋮. Landscape and tablet: three columns | `ui/screens/DesignerScreen.kt` | `ScreenLayoutTest`, `InsetsTest` |
| 23 | Build an APK on the device, offline: debug and release, signing, log, progress, cancel, install, share, in a separate process | `build/BuildEngine.kt`, `build/BuildProcessActivity.kt`, `build/apk/*` | `ApkBuildTest`, `ApkCheckTest`, `SigningProviderTest`, `InstallTest`, `SealTest` |
| 24 | Everything native: Compose + Material 3 Expressive, no WebView, no web files | `ui/**` | `NoWebTest` (new) |

### 1.1 Added in 1.14.2 — the six templates are back

Until 1.14.1 the app had **no** ready projects: `PantryFixture.kt` says it in as many words — "the app
has no built-in projects any more, so the fixture lives with the tests" — and the Projects screen led
straight to an empty canvas. `core/Templates.kt` restores all six as finished documents (screens,
groups, actions between frames, their own palette) and the Projects screen shows them in a "Ready
templates" strip above the grid:

| Template | Palette | Screens |
|---|---|---|
| Reading list | amber | Library, Book (progress, notes, FAB) |
| Budget | teal | This month, New expense |
| Trips | coral | My trips, Trip (plan list) |
| Workout log | blue | This week, Workout (tabs, sets) |
| Plant care | green | My plants, Plant (watering) |
| Pantry | purple | Home, Recipe, Cooking (wavy progress, 04:32 timer, pause / reset, Back and Next step) |

Each name exists in English and Arabic; the other five languages fall back to English rather than to
a language the reader may not know. Two details are deliberate:

- The strip paints **theme** colours, not the template's own palette. `AppearanceTest` requires that
  after a theme change no pixel of the old palette survives, and a hard-coded swatch broke it — the
  test caught it and the card now follows the theme.
- The template's palette applies the moment it is opened, because it is written into the document.

### 1.2 Added in 1.14.2 — twenty-one typefaces inside the APK

The Type tab used to ask the platform for a *generic* family (`FontFamily.Serif`), so "Roboto Serif"
rendered as whatever serif the phone happened to own. Twenty-one open-licensed families now travel
inside the APK, stored uncompressed so the platform can memory-map them:

| Family | Files | Family | Files |
|---|---|---|---|
| Work Sans | 3 | DM Mono | 1 |
| Lora | 3 | Geist Mono | 2 |
| Crimson Pro | 3 | IBM Plex Mono | 2 |
| Bricolage | 2 | Instrument Sans | 3 |
| JetBrains Mono | 2 | Outfit | 2 |
| Red Hat Mono | 2 | Jura | 2 |
| Big Shoulders | 2 | Gloock | 1 |
| IBM Plex Serif | 3 | Young Serif | 1 |
| | | Libre Baskerville | 1 |
| | | Italiana | 1 |
| | | Poiret One | 1 |
| | | Smooch Sans | 1 |
| | | Tektur | 2 |

`core/BundledFonts.kt` holds the names, `ui/theme/BundledFamilies.kt` the Compose families,
`BundledFontsTest` fails if a listed family has no file on disk. Licence texts ship in
`assets/licenses/`; one candidate (Instrument Serif) was dropped because no licence file was
available to redistribute it with.

Existing documents keep working: `FontKeySerializer` writes names (`"lora"`) and falls back to
`Roboto` for a name it does not know.

---

## 2. What cannot be embedded, and why

The request asks for `aapt2`, a Kotlin compiler with Compose, `d8`/`r8`, `apksig`, `android.jar` and
executables in `jniLibs`, so the phone compiles code itself. Three facts decide this:

1. **No JVM on Android.** `kotlinc`, `d8`, `r8` and `javac` are JVM programs. You can only run them
   on a phone by pre-converting them to dex (what AIDE does: hundreds of megabytes of converted
   jars). Nothing of the sort exists in this repository, and it cannot be produced by a build here.
2. **`aapt2` has no Android build.** Google ships it for linux-x86_64, macOS and Windows. A binary in
   `jniLibs/arm64-v8a` would have to be a cross-compiled build that is not published anywhere; an
   x86-64 file copied into `lib/arm64-v8a/` would never execute. Shipping it would be padding, not
   capability.
3. **It is not needed.** `android/BUILD.md` says it plainly: the builder assembles the APK itself —
   binary `AndroidManifest.xml` (`Axml`), `resources.arsc` (`Arsc`), icons (`Png`), the runtime dex,
   the design JSON, then apksig v2/v3 signing with a key generated on the device, then `ApkCheck`
   reads the file back and verifies it. `ApkBuildTest` and `SigningProviderTest` exercise the whole
   path.

So this build carries **no inert toolchain files**. If the goal is "the phone compiles arbitrary
Kotlin sources", that is a different product with a JVM toolchain inside, and it is not achievable
from this repository today. Anything that claims otherwise in a progress report is wrong.

`apksig` **is** inside, as a library (`com.android.tools.build:apksig`), which is why signing,
verification and `ApkVerifier` work on the device.

---

## 3. Sizes

| Build | Total | dex | runtime dex | fonts | notes |
|---|---|---|---|---|---|
| Store 1.14.0 (22) | 8.57 MB | 3.72 MB | 3.85 MB (debug build) | — | BouncyCastle PQC tables 1.25 MB |
| 1.14.1 (23) | 4.54 MB | 3.71 MB | 0.65 MB (release build) | — | PQC excluded |
| **1.14.2 (24)** | **8.9 MB** | 3.71 MB | 0.65 MB | 4.2 MB stored | twenty-one families |

The 1.14.1 row is what happened when the runtime was built for release instead of debug: every APK
the studio produces also got three megabytes lighter. 1.14.2 spends that room on type.

---

## 4. Not tested here

- No physical device was available, so nothing was run on hardware: no touch, no rotation, no
  keyboard, no install-then-update in place. The APK is verified by `apksigner` and by the APK the
  unit tests build and read back, not by launching it.
- Android 10 (API 29) behaviour comes from the manifest and the Robolectric runs pinned at SDK 34;
  no API 29 emulator image was used.
- `320 / 360 / 412 dp` widths are covered by `LayoutTest` at the Compose-semantics level, not by
  screenshots on a real display.
