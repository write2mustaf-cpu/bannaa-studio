# M3E Canvas — Android

The native app: Kotlin, Jetpack Compose, Material 3. No WebView, no web files, no network needed to
design. It is a port of the editor's own rules — the token model, the measured layout, the colour
science, the prompt writer, the templates, the assistant — with a Compose interface over them.

```
android/
  settings.gradle.kts, build.gradle.kts, gradle.properties
  app/
    build.gradle.kts                  compileSdk 36, minSdk 29, targetSdk 36
    proguard-rules.pro
    src/main/
      AndroidManifest.xml             :builder process for the build screen
      kotlin/ai/m3ecanvas/
        core/       ColorScience, Tokens, Model, I18n, Widths, Tidy, Prompt, AiGuide
        data/       Store (JSON + encrypted key), Templates, AiClient
        ui/         AppModel, App, theme/, canvas/ (CanvasStage, Renderer), components/, screens/
        build/      Toolchain, DesignSourceGen, BuildEngine, BuildProcessActivity
      res/          themes, colours, strings (en/ar/ru), gear-layers mark, launcher icons
    src/test/       230 JVM + Robolectric tests
```

## Build

```bash
export ANDROID_HOME=$HOME/android-sdk      # platform 36 and build-tools 36
./gradlew :app:assembleDebug               # 104 MB debug (icons-extended, unshrunk)
./gradlew :app:assembleRelease             # 4.4 MB, R8 + shrinkResources
./gradlew :app:testDebugUnitTest           # 37 tests
```

The release build is signed with the debug keystore by default; replace the `signingConfigs` block in
`app/build.gradle.kts` with your own key before shipping.

## What the app does

* **Projects** — live miniatures of each project drawn with the same renderer as the canvas, six
  templates in their own palettes, import/export, links, search.
* **Designer** — rail of panels (parts, layers, theme, assistant), a tool strip, a canvas of 412×892
  and desktop frames with drag, alignment guides, selection grips and dashed action arrows, and a
  properties inspector (design / trigger / prompt). Phones get bottom sheets; from 840dp the rail,
  canvas and panel stand as three columns.
* **Preview** — one screen large, taps move between screens with their transitions, long screens
  scroll, timers count down and can be paused and reset, progress animates.
* **Assistant** — any OpenAI-shaped endpoint with your own key, stored AES-GCM encrypted in the
  Android keystore. It can draft a whole design or edit the one on screen; the JSON answer is applied
  only after you press apply.
* **Seven languages** — English, Arabic (right to left), Russian, Hindi, Japanese, Korean and Chinese,
  switchable in Settings; every screen, menu, dialog, error and the generated prompt follow the
  choice, and it survives a restart.
* **Build** — a separate `:builder` process assembles the APK from the design without a toolchain
  and without the network, logs every step, can be cancelled, and installs or shares the result.

## How the in-app build works

There is no `aapt2` and no Kotlin compiler on the phone, and none is needed: `build/BuildEngine.kt`
writes the archive itself — a binary `AndroidManifest.xml` (`build/apk/Axml.kt`), the resource table
(`build/apk/Arsc.kt`), icons (`build/apk/Png.kt`), the runtime dex that ships in `assets/runtime/`, and
the design as JSON — then signs it in-app with `apksig` (v1/v2/v3) using a key made on the device with
BouncyCastle, and reads the file back (`ApkCheck`) to verify what it wrote.

The design is also written out as a readable Kotlin project (`build/DesignSourceGen.kt`) so the same
work can be opened in Android Studio when a person wants a compiler.

A `aapt2` cannot be shipped in `jniLibs/`: Google publishes no Android build of it, so a file named
`libaapt2.so` would never execute.

## Tests

`app/src/test/kotlin/ai/m3ecanvas/`

| File | Covers |
|---|---|
| `TokensTest` | colour science, the 36 part kinds, measured sizes |
| `TemplatesTest` | the six ready templates: screens, palettes, the Pantry walk-through, Arabic names |
| `PantryTest` | the Pantry document, actions, JSON, prompts (en + ar), tidy |
| `GeneratorTest` | the generated Kotlin project, assistant JSON parsing, key rules |
| `ScreenLayoutTest` | composition at 320/360/412 dp, landscape three columns, preview, settings, build, assistant, Arabic RTL, SDK 29 and 34 |
| `RussianLanguageTest` | Russian is the third language, reads left to right, every word is translated, the prompt is written in Russian, the choice survives a restart |
| `SettingsFlagTest` | the developer card draws the independence flag 72×48dp on the title row without covering the name, mirrored in Arabic |
| `DesignerBarTest` | the exit leads the strip in English and stands alone at the right edge in Arabic, the tools leave a gap before it, no two buttons overlap |
| `InteractionTest` | tap-to-add, palette repaint, preview navigation, inspector edit |

Requirement-by-requirement status, and the list of what was not verified, is in `../PARITY.md`.
