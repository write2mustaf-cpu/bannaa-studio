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
| 4 | Built apps look wrong: content shifted and clipped, bottom bar short of the width, FAB half off screen, a wide empty margin | Parts were drawn at absolute coordinates with nothing to hold them on the screen, and edge parts kept whatever width they were dragged to | **done in 1.14.4** — `core/Layout.kt` (`fitInto`, `contentRect`), used by both the canvas and the preview; `LayoutFitTest` holds the numbers at 320/360/412/1280 |
| 5 | Stability, slowness, crashes | Build folders grew by ~9 MB each and were never deleted | **started in 1.14.4** — `BuildEngine.pruneOldBuilds()` keeps five; still to do: save debounce, and a device profile |

### M1b — the layout defects (**done in 1.14.4**)

The renderer places every part at absolute coordinates inside a 412×892 dp frame, and the parts that
should be *edge* parts (`BottomNav`, `NavigationRail`, `TopAppBar`) are ordinary parts that happen to
be positioned at an edge. So the bottom bar is exactly as wide as the person made it: if it was made
380 dp wide it is 380 dp wide, and the remaining 32 dp is the "empty margin". Likewise the FAB is
placed at `x = 356` with a 56 dp size → 412, which is flush; nudge it 8 dp and half of it leaves the
frame, because nothing clamps a part into the frame.

What was done, in order:

1. `core/Layout.kt` — `contentRect(frame)` and `fitInto(frame, placed, rtl)`: a pure function, no
   Compose, so it is tested without a device.
2. `BottomNav`, `TopAppBar` and `Toolbar` take the screen width; `NavRail` takes its height.
3. RTL: `fitInto` mirrors x inside the frame when the direction is RTL, and Compose reverses the tab
   row by itself.
4. Icon sizes: **done in 1.15.0** — every icon in `Renderer.kt` is 24 dp, the Material size.
5. `LayoutFitTest` (5 tests): the bar spans 320/360/412, a FAB dragged to x=400 comes back inside, a
   part dragged above the top is pulled down, nothing leaves the content box at 320/360/412/1280, and
   RTL mirrors.
6. Preview parity: the canvas and the preview now both call `fitInto`, so they cannot disagree about
   where a part sits. The built app draws through the same `Renderer`.

### M1c — stability

- `BuildEngine` writes to `filesDir/builds/...` and keeps every build forever: the directory grows by
  ~9 MB per build. Prune to the last five at start of a build.
- `ApkInstaller.watch()` registers a receiver and never unregisters it → leak on rotation.
- ~~`AppModel` saves on every drag frame~~ — **wrong, checked**: `persist()` already coalesces writes
   behind `WRITE_SETTLE_MS` and one running job. No change needed.

## M2 — Protection (partly possible, partly not)

What the in-app builder is: `BuildEngine` writes the APK itself — binary manifest, `resources.arsc`,
icons, a **pre-built runtime dex** (`assets/runtime/classes.dex`), and the design as JSON — then signs
with `apksig`. There is no compiler on the device. That single fact decides every item below.

| Request | Possible? | How |
|---|---|---|
| R8 full mode + rules + `mapping.txt` | **Done in 1.15.0, on the exported project** | Every exported project now carries `app/proguard-rules.pro`, `isMinifyEnabled`/`isShrinkResources`, `proguardFiles(getDefaultProguardFile(...))`, and `android.enableR8.fullMode=true`; `DESIGN.md` names where `mapping.txt` lands. An editor for the rules inside the app is still open. The self-assembled APK cannot be R8'd — there is no R8 on a phone — and it ships straight-line runtime code that needs no shrinking |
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

## 1.19.0 — the library manager (replaces the search page)

| # | Asked | What was there | What is there now |
|---|---|---|---|
| 1 | Keep the button, delete the page, put a manager in its place | `LibrariesScreen.kt` was a Maven search: results only appeared after typing, and the category chips could not be pressed to any effect | One white card, seven rows (icon, name, description, state), each row opens its page |
| 2 | Seven pages with real function | nothing | `core/LibraryManager.kt` holds the fields; the page writes `Doc.libs`, which is saved with the project |
| 3 | Enabling changes the state at once and is saved | — | `setLibraryEnabled` writes the setting and the coordinate in one `edit`, so the row flips and the build list changes together |
| 4 | Enabled library is merged into the APK, disabled is not | coordinate-only | + permissions, + `meta-data` (AdMob app id, Maps key) in the manifest, + `google-services.json` in assets; disabling removes all of it |
| 5 | Wrong input gets a clear Arabic message | — | `LibRules.check` returns the sentence; it shows under the field and again on the row without opening the page |
| 6 | No decorative buttons; what cannot be merged is said on the page | — | every page lists `merges` (what really happens) and `notMerged` (what does not, and why) |

Honest limits, per library, in `LIBRARIES.md`. No device in this environment: persistence is proven by
rebuilding the model from the project files, not by restarting the app by hand.
