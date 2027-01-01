# bannaa-studio — durable notes

## Build & test (no daemon; foreground commands cap at 1080s)
```
cd android
export JAVA_HOME=/workspace/.tools/jdk ANDROID_HOME=/workspace/.tools/sdk ROBOLECTRIC_DEPS=/workspace/.robolectric
nohup ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug > /tmp/x.log 2>&1 &
```
Suite ~4m (365 tests, 27 skipped), assemble ~2m. APK: `app/build/outputs/apk/debug/app-debug.apk`.
Check versions with `$ANDROID_HOME/build-tools/36.0.0/aapt2 dump badging <apk>`.

## Traps learned the hard way
- `M3Icons.of(name)` falls back to a filled Circle for unknown names (looks like a black dot). Real keys are in `ui/components/Icons.kt`.
- `EditorSkin` is a fixed light palette for the code editor; AI screens use `ui/theme/AiSkin.kt` which follows the theme.
- Robolectric `decorView.draw` captures screens but not `ModalBottomSheet` (own window).
- `TouchTargetTest` fails any clickable under 48dp; `RedesignTest`/`ScreenshotTest` find header buttons by contentDescription.
- Chat streaming must update messages by id, never by position.

## Repo facts
- Repo `write2mustaf-cpu/bannaa-studio`, module `android/`, app id `ai.m3ecanvas.app`.
- 7 locales in `core/I18n*.kt`; a parity test fails if a key is missing anywhere.
- The old `m3e-canvas` repo is gone; releases ship via `dist/` + GitHub Release assets.
- No emulator/device in the sandbox → never claim an install was tested.
