# Bannaa Studio — بنّاء ستوديو

A native Android studio for Material 3 Expressive screens. Design on the phone, preview the result,
and build a signed APK on the phone — with no WebView, no web files and no network.

Kotlin, Jetpack Compose, Material 3 Expressive. `minSdk 29`, `targetSdk 36`, package
`ai.m3ecanvas.app`.

## Download

The signed build is attached to the release:

| File | What it is |
|---|---|
| `bannaa-studio-release-1.6.0.apk` | signed release build (R8, resources shrunk) |
| `bannaa-studio-debug-1.6.0.apk` | debug build, unshrunk, for inspecting |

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
./gradlew :app:testDebugUnitTest            # 207 tests, 0 failures
```

The release build signs with `keystore.properties` at `android/` (see `app/build.gradle.kts`); without
it the debug key is used.

## Where things are

```
android/
  app/            the studio: core/ data/ ui/ build/ res/ and the tests
  runtime/        the renderer that a built APK carries, compiled to dex with the app
  macrobenchmark/ baseline profile and startup measurement
BUILD.md          how the APK is assembled on the device, step by step
PARITY.md         requirement-by-requirement status and what was not verified
CHANGELOG.md      the Android history
```

## Licence

MIT — see `LICENSE` and `NOTICE`.
