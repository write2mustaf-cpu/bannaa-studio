# Bannaa — Android inside Android

Zero-UI Android container app: launch it and you land directly inside a second Android
system (fullscreen, no settings screens, no file pickers). The guest system image is
bundled inside the APK, so the first launch needs no network access.

| | |
|---|---|
| Package | `io.twoyi` (inherited from the base project) |
| Version | `1.0.1-bannaa` (versionCode 10001) |
| ABI | arm64-v8a |
| Guest system | AOSP 8.1.0 (SDK 27) |
| Base project | [cyanmint/twoyi](https://github.com/cyanmint/twoyi) 3.5.5, MPL-2.0 |

## Changes against the base project

1. **Bundled ROM with auto-provisioning.** `RomManager.installRomFromAssets()` streams
   `rootfs.tar` / `rootfs.tar.gz` from the APK assets into the app data directory, and
   `Render2Activity.bootSystem()` calls it when no ROM is present instead of asking the
   user to pick a ROM file.
2. **Free-space precheck.** Provisioning needs ~3 GB free and returns a distinct status
   (`ROM_OK` / `ROM_NO_SPACE` / `ROM_FAILED`) so the UI can explain failures instead of
   hanging silently.
3. **Format-agnostic assets.** The Android Gradle plugin unpacks `.gz` assets at build
   time, so the code probes both names and detects the archive format from the file magic.
4. Toolchain: Gradle wrapper 7.6, AGP 7.1.1, `commons-compress:1.21`.

## Build

```
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk   # NDK 25.2.9519653, platform 31, build-tools 31
./gradlew :app:assembleRelease
```

The guest ROM (`app/src/main/assets/rootfs.tar`, ~687 MB) is **not** included here.
Place a twoyi-compatible `rootfs.tar` or `rootfs.tar.gz` there before building.

## License

Derived from twoyi, licensed under the Mozilla Public License 2.0. This source tree is
published to satisfy MPL-2.0 §3.2 (source code of the distributed binary).
