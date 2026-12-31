# Plan — from 1.14.3 to the request

This file is the plan the request asked for. It is written *after* reading the code, so every line
names the file that would have to change and says what is possible and what is not.

Order is deliberate: repairs before features, because a feature built on a broken base costs twice.

## M1 — Repairs (in 1.14.3, this build)

| # | Request | What was actually wrong | Change |
|---|---|---|---|
| 1 | Start build, stay on the page | Already true: `Route.Build` never changes hands, and progress, log and result are drawn inside `BuildScreen.kt`. Two things *did* move the user away: the install permission screen (unavoidable, it is a system screen) and the system installer dialog (also unavoidable). Everything else stays put. | nothing to fix; guarded by `BuildScreenTest` |
| 2 | Open must start the app, or say why | `ApkInstaller.openInstalled` returned `Unit` and gave up silently in three different ways: not installed yet, no launcher activity, `startActivity` threw. The user pressed a button and nothing happened. | `OpenResult` enum + three new strings, shown in an error card under the result |
| 3 | Delete the six ready templates | They were added in 1.14.2; the request now says remove them. | `core/Templates.kt`, `TemplatesTest.kt`, the strip in `ProjectsScreen.kt`, `AppModel.createFromTemplate`, and the two strings in seven languages — all gone. User projects are untouched: templates were seeds, never stored projects |
| 4 | Built apps look wrong: content shifted and clipped, bottom bar short of the width, FAB half off screen, a wide empty margin | Not yet fixed — see M1b below | |
| 5 | Stability, slowness, crashes | Needs profiling on a device; nothing in the honest evidence so far points at a specific crash | M1c |

### M1b — the layout defects (next, needs care)

The renderer places every part at absolute coordinates inside a 412×892 dp frame, and the parts that
should be *edge* parts (`BottomNav`, `NavigationRail`, `TopAppBar`) are ordinary parts that happen to
be positioned at an edge. So the bottom bar is exactly as wide as the person made it: if it was made
380 dp wide it is 380 dp wide, and the remaining 32 dp is the "empty margin". Likewise the FAB is
placed at `x = 356` with a 56 dp size → 412, which is flush; nudge it 8 dp and half of it leaves the
frame, because nothing clamps a part into the frame.

The fix, in order:

1. `Renderer.kt` — clamp every part to its frame's bounds at draw time (a pure function, unit-testable
   without a device: `clampInto(bounds, part)`).
2. `Kind.BottomNav` — fill the frame width, never the declared width, and honour
   `bounded` insets; same for `TopAppBar` and `NavigationRail` (fill height).
3. RTL: mirror x for `start`-anchored parts and order `tabs` right-to-left when
   `LayoutDirection.Rtl`; `I18n` already carries Arabic, so this is a renderer change only.
4. Icon sizes from one table (`M3Icons.size`), so nav icons are 24 dp and never 22/26/24 mixed.
5. Golden tests: render the same document at 320/360/412 dp and assert (a) no part exceeds its frame,
   (b) the bottom bar's width equals the frame width, (c) the FAB's right edge ≥ 16 dp inside.
6. Preview parity: `PreviewScreen` and the built app both draw through `Renderer`, so parity is a
   property of one file — the test asserts the built app's `DesignView` measures its root at the
   frame width, not at the preview's scale.

### M1c — stability

- `BuildEngine` writes to `filesDir/builds/...` and keeps every build forever: the directory grows by
  ~9 MB per build. Prune to the last five at start of a build.
- `ApkInstaller.watch()` registers a receiver and never unregisters it → leak on rotation.
- `AppModel` saves the whole document on every drag frame; debounce to 400 ms.

## M2 — Protection (partly possible, partly not)

What the in-app builder is: `BuildEngine` writes the APK itself — binary manifest, `resources.arsc`,
icons, a **pre-built runtime dex** (`assets/runtime/classes.dex`), and the design as JSON — then signs
with `apksig`. There is no compiler on the device. That single fact decides every item below.

| Request | Possible? | How |
|---|---|---|
| R8 full mode + rules editor + `mapping.txt` | **Yes, on the exported project** | The exported Gradle project gets `isMinifyEnabled`, `isShrinkResources`, `proguard-rules.pro` written from an editor in the Build screen, and `android.buildTypes.release.proguardFiles`. Every exported build then produces `mapping.txt` beside the APK, and the studio copies it into the build folder and offers it for download. The self-assembled APK cannot be R8'd (no R8 on device) — it ships straight-line runtime code that needs no shrinking |
| StringFog-style string encryption | **Yes, for the design payload; not for the runtime dex** | The design JSON — the only text the person authored — is encrypted with AES-256-GCM under a key from Android Keystore; the runtime decrypts at start. Text inside the runtime dex cannot be re-encrypted without a dex rewriter |
| AES-256-GCM resources + HKDF-SHA256 + unique IV | **Yes** | `Seal` already exists for the design blob. Extend it: HKDF-SHA256 from a Keystore-held master secret, random 96-bit IV per build, the IV written into the manifest metadata |
| Signature/binary hash pinning, debug/root/hook detection | **Partly** | The runtime dex is ours, so the built app can check its own signature against the one recorded at build time, refuse to run under `adb`-attached debuggers, and look for su/Magisk paths and known hooking libraries. It cannot detect a repackaged APK that was re-signed with a *different* key unless the expected certificate is baked in — which it is, at build time |
| Play Integrity with server check | **No, not offline and not testable here** | It needs Play Services, a Google Cloud project, and a server to verify the token. The honest implementation is: a toggle, the cloud-project number in settings, the request in the runtime, and a `POST` to a verification endpoint. Without a project number and a server it is dead code, so it will be built only when those exist |
| Keys in Keystore, no secrets in the APK, HTTPS only | **Yes** | `SigningKeys` already keeps the signing key in Keystore. Add: reject non-HTTPS URLs in the assistant settings, and `networkSecurityConfig` with `cleartextTrafficPermitted=false` in both the studio and exported projects |

## M3 — Library manager (honest split)

`⋮` menu → "Libraries", with cards for Firebase, Supabase, AdMob, Unity Ads, Google Maps, plus the
existing design/M3 toggles. Two different things happen behind one switch:

- **Exported project:** real. Each library writes its Gradle dependency line, the manifest entries
  and permissions it needs, and the import file (`google-services.json`) where the person drops it. A
  build in Android Studio then has the library for real.
- **Self-assembled APK:** impossible for any library that ships native or compiled code. The
  assembler has no speed to compile a library's sources and no way to merge its AAR resources. It can
  add the *manifest* entries and permission, and must say plainly in the build log: "AdMob is
  configured for the exported project; the in-app APK does not include the SDK."
  Supabase's REST API needs no SDK, so a Supabase-backed form *can* work in the built APK through
  plain HTTPS — that one will actually run.

## M4 — Portuguese (pt-PT and pt-BR)

`I18nPt.kt` and `I18nPtBr.kt` following `I18nRu.kt`. Two files, not one, because the request says
separate: pt-PT keeps "ficheiro", "ecrã", "guardar"; pt-BR has "arquivo", "tela", "salvar". The
`LanguageParityTest` will prove no English is left in either.

## What this plan refuses to do

- No `libaapt2.so` in `jniLibs` that never runs.
- No "Play Integrity" toggle that verifies nothing.
- No claim that an APK built on the phone contains the AdMob SDK.
