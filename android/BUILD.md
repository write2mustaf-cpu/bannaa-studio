# Building an APK on the phone

The builder no longer looks for `aapt2`, a Kotlin compiler, `d8` or `android.jar`: none of them can
run on Android. What it does instead is assemble the APK itself.

## How it works

```
design (Doc, JSON)
        │
        ├─ DesignSourceGen ──────────────► complete Android Studio project  (always, zipped on request)
        │
        └─ ApkAssembler
               AndroidManifest.xml   written by Manifest/Axml  (binary XML: string pool, resource map, nodes)
               resources.arsc        written by Arsc           (package, type strings, key strings, two entries)
               res/mipmap/…png       written by Png            (deflate + CRC32, drawn from the palette)
               classes.dex           copied from assets/runtime (the :runtime module, compiled with this app)
               assets/m3e/design.json the design itself, read by RuntimeActivity
                        │
                        ├─ apksig v2/v3 signature with a key made on the device (BouncyCastle, PKCS#12)
                        │
                        └─ ApkCheck  ──────────────────► the APK is read back before the build is called done
                               zip        the five required entries, no duplicates
                               alignment  every stored entry starts on a four-byte boundary
                               manifest   AxmlRead parses it: package, versionCode, versionName,
                                          label (through the table), a MAIN/LAUNCHER activity
                               resources  table header and package count
                               design     decodes back into a Doc with the same number of screens
                               dex        starts with "dex\n"
                               signature  apksig's ApkVerifier: verified, by this build's key
```

The toolchain question, answered plainly. `aapt2`, `d8`, `apksigner`, `zipalign` and `kotlinc` are
ELF/Java programs built for a desktop libc; an Android phone cannot execute them, and shipping them in
`jniLibs` would put files in the APK that can never run. What the build ships instead is the *result*
of each stage, computed in process: the binary XML and resource table writers do aapt2's job, the
`:runtime` dex is d8's output, apksig is the signer, `ApkCheck` is `zipalign -c`, `aapt2 dump` and
`apksigner verify` reading the file back. Each of those was cross-checked against the real SDK tool on
this machine (table above).

The `:runtime` module is a plain `Activity` + `View` renderer (no Compose, no network). The app's
Gradle build compiles it, copies its `classes*.dex` into `assets/runtime/`, and `RuntimeDex` reads
them back at build time. A built APK therefore carries a working renderer without any compilation
happening on the phone.

## Verified here, not just claimed

| Check | Command | Result |
| --- | --- | --- |
| Manifest and resources parse | `aapt2 dump badging app/build/test-apks/two-screens-release.apk` | `package: name='ai.m3ecanvas.twoscreens' versionCode='3' versionName='1.2'`, label `Two screens`, launcher `ai.m3ecanvas.runtime.RuntimeActivity` |
| Resource table | `aapt2 dump resources …` | `string/app_name`, `mipmap/ic_launcher` at `0x7f010000` / `0x7f020000` |
| Binary XML tree | `aapt2 dump xmltree --file AndroidManifest.xml …` | namespace `android=http://schemas.android.com/apk/res/android`, `uses-sdk 29/36`, `exported=true`, MAIN/LAUNCHER |
| Signature | `apksigner verify -v …` | `Verifies`, APK Signature Scheme v3 (covers every device at minSdk 29) |
| Alignment | `zipalign -c -v 4 …` | `Verification successful` |
| Dex inside | `dexdump classes.dex` | 1495 classes, including `ai.m3ecanvas.runtime.RuntimeActivity` and `kotlinx.serialization.json.Json` |
| Runtime draws and navigates | `:runtime:testDebugUnitTest` | 3 tests, native graphics: draws the first screen, a tap follows the button's action, back returns |
| The build checks itself | `ApkCheckTest` (5 tests) | a good build passes all seven checks; a tampered byte, a wrong version, a wrong package or a wrong screen count each fail the build |
| The reader agrees with aapt2 | `AxmlRead` vs `aapt2 dump badging` | the same package, versionCode, versionName and launcher read from the same file by both |

Artifacts of the last run: `app/build/test-apks/two-screens-release.apk` (1.1 MB, produced by
`ApkBuildTest` through the same engine the Build screen uses).

## What it cannot do, and why

* **AAB.** An AAB is a protobuf bundle (`BundleConfig.pb`, `modules/…`) that only bundletool writes,
  and bundletool is a JVM tool. The build reports this instead of pretending, and hands over the
  Studio project that `./gradlew bundleRelease` turns into one.
* **Release signing with a key the user did not create.** Release builds need a key; the screen
  offers the debug key or any key created on the device, and refuses to guess a password.

## Not verified here

No device or emulator was available in this environment (no KVM, no adb target), so the APK was not
installed and launched. Everything above is file-level and JVM-level evidence; the runtime view is
exercised with Robolectric's native graphics, not on real hardware.
