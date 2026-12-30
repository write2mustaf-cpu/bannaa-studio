# Where the app stands

The requirement list is large, so it is being done in the order the request gave, with proof for each
step before the next one starts. This file is the honest scoreboard.

## Done, with evidence

### 1. The APK is built on the device (no toolchain, no network)

* `build/apk/Axml.kt`, `Arsc.kt`, `Png.kt`, `Manifest.kt`, `ApkAssembler.kt` — the manifest, the
  resource table, the icon and the zip are written byte by byte; apksig signs it.
* `runtime/` module — a 1495-class dex renderer (plain `View`, no Compose) compiled with the app and
  carried as `assets/runtime/classes*.dex`; a built APK runs it against `assets/m3e/design.json`.
* Verified with the SDK tools: `aapt2 dump badging`, `aapt2 dump resources`, `aapt2 dump xmltree`,
  `apksigner verify`, `zipalign -c`, `dexdump`. See `BUILD.md`.
* Tests: `ApkBuildTest` (3) builds a signed APK, refuses a bad package name, exports the Studio
  project and explains the AAB limit. `RuntimeTest` (3) draws, taps through a button and goes back.
* The build screen now shows what the device can really do, takes package/version/orientation/icon,
  creates signing keys on the device, and has a copyable log. The old "aapt2, Kotlin, D8,
  android.jar ship inside the app" text is gone — it was not true.

Totals after that step: **43 unit tests**; after the phase 1 fix: **49, all passing**.

### Phase 2 — every door leads to the room it names (1.0.4)

**What was broken.** `Route.Code` was requested from one place only — the welcome card — and only
when a project was already open; the welcome is shown once, and `open()` lands on the designer, so the
editor was unreachable after the first launch. The same welcome card silently fell back to the library.
Three more controls named one thing and did another: the rail's "GitHub" tile opened the settings, the
projects screen's "language" icon opened a link dialog, and the "visual designer" card opened the
library.

**What changed.**

* `AppModel.openCode()` / `openDesigner()` create a project when the library is empty, so no door
  bounces back. `Route.Code`'s guard is gone from `App.kt`.
* Four real ways in: welcome card, project card menu, designer overflow (phones), designer rail
  (tablets). The fake GitHub tile is now the code tile.
* Library safety: `Store` keeps the previous version of every project in `backups/` (one snapshot per
  minute, five kept), a document that no longer decodes is restored from the newest backup and says so
  through `lastRecovery` → a notice, deleting keeps a copy first, and `index.json` carries a `version`
  that older files are migrated to while the original is kept.
* Projects screen: top bar is the logo, the search and one assistant button; import, open-from-link,
  export-all and the storage note moved to the settings' library section; the card footer no longer
  lays buttons over the name; deleting asks first.

**Proof.** `StoreRecoveryTest` (5), `NavigationTest` (5), `ProjectsScreenTest` (6) — the last one
measures the name and the open button on 320/360/412dp and asserts they do not intersect.
Full suite: **102 tests, 0 failures, 0 errors** (11 skipped with a stated reason).
`aapt2 dump badging`: `versionCode='5' versionName='1.0.4'`; signed, SHA-256 of the APK
`6a0c09d2cda3767c88fcc69c0782c07d0e6cfe435ef50c2053dfce4a02b4b44a`.

**Still not true, and not claimed.** The code editor edits the project document as JSON, not Kotlin
files; the on-device APK build still runs the bundled renderer, not compiled user code; nothing here
was installed on a real phone.

### Phase 3 — the project is files, and the editor is a real one (1.0.5)

**What was there.** One text box holding `design.json`. No files, no tabs, no way to open the Kotlin
the app itself generates, no search, no undo, no autosave — and whatever you typed went nowhere except
back into the design.

**What changed.**

* `data/ProjectFiles.kt` — a project is a folder: the generated Gradle project plus `design.json`.
  Written once on first open (`ensure`), never regenerated behind the person's back; `regenerate`
  saves the old files to a zip first and keeps the last three; paths that climb out of the folder are
  refused; `zip()` for sharing.
* `ui/editor/CodeText.kt` — a one-pass highlighter for Kotlin, JSON, XML, Markdown and properties
  (comments, strings, numbers, keywords, annotations, tags), line starts, find-all and replace-all,
  and `EditHistory` for undo/redo. It never edits the text, so a wrong guess costs a colour.
* `ui/screens/CodeEditorScreen.kt` — file tree (240dp column on wide windows, a sheet on a phone),
  tabs with close, monospace editor with a synced line-number gutter, find/replace bar with a match
  count and previous/next, undo/redo in the top bar, autosave 700 ms after typing stops with a
  saved/not-saved label, new file by path, share the project as a zip, and Apply for `design.json`.
* The build reads the same folder: `BuildRequest.workspaceDir` makes `BuildEngine` copy the edited
  files instead of generating them, and refresh `design.json` inside the copy.

**Proof.** `CodeTextTest` (10), `ProjectFilesTest` (6), `CodeEditorTest` (6, including 320dp and a
wide landscape window), `ApkBuildTest.theFilesEditedInTheEditorAreTheOnesThatLeaveThePhone`.
Full suite: **125 tests, 0 failures, 0 errors** (11 skipped).
Release 1.0.5 / `versionCode 6`, 8,047,059 bytes, signed, SHA-256
`788824c1ac74796b607d35c51e0f099603bc03ab251f5d6f52167223791326b3`.

**Still not true, and not claimed.** No Kotlin compiler runs on the phone: the on-device APK still
carries the bundled renderer and renders `design.json`. The editor has no completion, no LSP and no
git. Nothing in this phase was typed on a real device.

### Phase 1 — the signing crash is fixed

**Root cause.** `SigningKeys` registered BouncyCastle only when the name "BC" was free
(`if (Security.getProvider("BC") == null) addProvider(...)`). Android already ships a cut-down
BouncyCastle under the name "BC", so on every phone the real provider was **never** registered, and
the very next line — `JcaContentSignerBuilder("SHA256withRSA").setProvider("BC")` — asked the
platform's stripped provider for a signature it does not implement. BouncyCastle normalises the JCA
name to its own form, hence the reported `no such algorithm: SHA256WITHRSA for provider BC`. The unit
tests passed because on a JVM the name *is* free, so the real provider was registered and the defect
was invisible.

**Fix.** No provider is named any more: `JcaContentSignerBuilder("SHA256withRSA").build(key)` resolves
through the platform's own providers (AndroidOpenSSL on a phone, SunRsaSign on the JVM). The BouncyCastle
registration was removed; BouncyCastle is still used for the ASN.1 certificate structure only. The key
material, the alias, the PKCS#12 file and the certificate subject are unchanged.

**Evidence.**

* `SigningProviderTest` puts a provider that answers nothing in the "BC" slot — the state a phone is
  in — and then: (1) shows pinning "BC" fails with the exact reported message, (2) creates a key and
  verifies its certificate, (3) signs an APK and has **apksig itself** verify it (`isVerified`, v2/v3,
  one signer certificate), (4) proves the APK carries the launcher activity the manifest declares.
  All four pass; before the fix, (2) and (3) failed with `no such algorithm: SHA256WITHRSA for provider BC`.
* `apksigner verify -v --print-certs` on the built APK: `Verifies`, v3, `CN=Two Screens` — the device
  key, unchanged. `zipalign -c -v 4`: `Verification successful`. `aapt2 dump badging`: `minSdk 29`,
  `launchable-activity ai.m3ecanvas.runtime.RuntimeActivity`.
* `RuntimeActivityTest` starts the activity a built APK starts: it inflates, paints real pixels under
  Robolectric's native graphics, and shows a message instead of a blank window when a design is missing.
* Suite: **49 tests, 0 failures**.

**Not verified.** No phone or emulator is available here, so `adb install` and a real launch are still
unverified; the install-time checks above are file-level (apksig, aapt2, zipalign) and activity-level
(Robolectric), not hardware.

### Phase 2 — no built-in projects, and one place handles the insets

**The templates are gone.** `data/Templates.kt` is deleted, `Store.seedIfEmpty` is deleted, the six
demo projects are no longer written on first run, the Templates row and its cards are removed from the
projects screen, and the `templates` label is removed from both languages. A new library is empty and
shows a real starting point: logo, "No projects yet", one line of guidance, and a filled capsule
"Create project" (the same action as the floating button).

**Existing libraries are untouched.** The seeding code was deleted rather than repurposed, and nothing
in the update path writes or deletes a project file: `LibraryTest` creates a project, builds a second
`AppModel` over the same store (what an update does) and asserts the title list and the document bytes
are identical.

**The raised buttons were a real inset bug.** `MainActivity` calls `enableEdgeToEdge()`, but
`Scaffold(topBar = { … })` only pads a real `TopAppBar`; every screen here builds its own top row, so
those rows were drawn under the status bar. The insets are now applied once, at the App root
(`Box(Modifier.fillMaxSize().safeDrawingPadding())`), every child `Scaffold` gets
`contentWindowInsets = WindowInsets(0, 0, 0, 0)` so nothing is padded twice, and the two screens that
had their own `windowInsetsPadding(safeDrawing)` lost it.

**Evidence.**

* `InsetsTest` composes the real App on a `ComponentActivity` with edge-to-edge on, pushes a 36dp
  status bar and a 66dp navigation bar into the window, draws the window to a bitmap and counts
  painted pixels in both strips: **0** in English and in Arabic. With the root padding removed the same
  test reports **2808** painted pixels under the status bar, in both languages.
* `/tmp/insets-ar.png` at 360dp is right-to-left, Arabic, and shows the empty library.
* `LibraryTest`: a fresh install has no projects; the first `createNew()` works; a user project survives
  an update untouched.
* Suite: **53 tests, 0 failures** (`:app` 48, `:runtime` 5).

**Not verified.** Screens other than the projects screen are covered by the same root padding and by
the existing layout tests, but the pixel check runs on the projects screen only (and the welcome and
assistant screens were re-checked by layout test, not by pixels). No phone here, so the empty state and
the inset fix are unverified on real hardware.

### Section 1 — the built app answers the finger

The APK the builder makes never compiles generated code: `BuildEngine.buildApk` packages the prebuilt
runtime dex plus `design.json`, and `RuntimeActivity` shows it with `DesignView`. So the whole
interaction surface of every produced app is one class, and that class only knew `item.action` and
`item.actions["tab:i"]`. A search bar, a chip, a switch, a slider, a card, a list item or an app bar
icon did nothing at all, and no field could be typed into. That is the root cause of "the app does not
respond", and it applies to every design the tool has ever produced.

What `DesignView` now does, per part:

| control | behaviour |
|---|---|
| SearchBar, TextField | becomes a real text editor (`onCheckIsTextEditor` / `onCreateInputConnection`), keyboard opens, text is drawn as it is typed, backspace and done work, the label returns as a hint when the field is left empty |
| Chip, Switch, Checkbox, Radio | toggles, and the drawing shows the new state (a chosen chip is filled and ticked) |
| Tabs, BottomNav, NavRail | moves to the pressed tab and keeps it, then follows `tab:i` if the design has a destination |
| Slider | jumps to where the finger landed |
| TopAppBar | the leading icon and the trailing icon each take their own action |
| anything else | shows a press highlight under the finger, then follows `action` if one exists |
| every part | the touch target is at least 48dp even when the part is smaller |

Preview parity: the Compose preview's search bar is now a `BasicTextField` with the label as hint and
its text kept across recomposition, and the preview draws a chosen chip with the same fill and tick.

Tests: `InteractionParityTest` (5) presses a search bar and types through the real `InputConnection`,
toggles a chip and compares pixels, presses the second tab, holds a card down and compares pixels, and
walks three screens forward and back. `PreviewInteractionTest` types into the preview search bar.
Suite: **59 tests, 0 failures**.

### Section 1, second pass — the export and the overlays

A compile check for the exported project now exists: `GeneratedSourceCompilesTest` runs the exported
`MainActivity.kt` / `DesignData.kt` / `DesignTheme.kt` through the Kotlin compiler with the Compose
plugin, on the app's own classpath. It failed on the first run, which proved the export had been
shipping broken source all along:

| defect in the exported project | cause | fix |
|---|---|---|
| `unresolved reference 'align'` ×3 | `PartView` was a plain `@Composable`, so `Modifier.align` had no `BoxScope` | the body is wrapped in `Box(Modifier.fillMaxSize())` |
| `null cannot be a value of a non-null type 'Function1<Float, Unit>'` | `Slider(onValueChange = null)` | a real handler keeps the value |
| nothing in the exported app answered | only `action` was wired, `Part` carried no identity | `Part` gains `id`, the activity keeps `texts/toggles/picks/values` maps, and the search bar is a `BasicTextField`, the switch/checkbox/radio toggle, the chip toggles, the tabs move, the slider moves, targets are at least 48dp |

The compile test now passes and writes real class files, and `GeneratorTest.theExportedActivityWiresControls`
asserts each of those controls is present in the generated source.

Overlays in the built app: a dialog, a bottom sheet or a snackbar leaves on a tap and comes back when
the screen is entered again; a select cycles through its options; a date picker fills in today and a
time picker the current time. `InteractionParityTest.anOverlayLeavesWhenTouched` covers the sheet.

Still not interactive in the built app: menus that expand (`fabMenu`, `splitButton`) and the
carousel. Everything else answers.

### Section 2, third pass — the preview

Three defects in the preview, each proved by a test that now guards it:

| what was wrong | cause in the code | fix | test |
|---|---|---|---|
| a screen taller than the phone could not be scrolled | the scroll container had the content's own height, so its scroll range was zero and the frame clipped the rest | the phone frame is the viewport, the screen inside it scrolls | `PreviewScreenTest.theLongScreenScrolls` |
| tapping a filter chip navigated instead of choosing | `checkedState` was read but never written; the chip only called `action()` | `PartView` gained `onToggle`; chips/switches/checks set their state and report it to accessibility (`selected`, `toggleableState`) | `aChipChoosesAndStays` |
| the timer's pause and reset sat under a transparent full-size box | an overlay `Box` with `clickableTap` was placed over every icon button whenever any timer existed, swallowing unrelated taps | the overlay is gone; icon presses carry their icon name through `onIconPress`, and only the timer's own screen reads them | `theTimerCountsPausesAndResets` |
| the timer could belong to another screen | the first `mm:ss` text in the whole document was taken | it is searched inside the shown screen only | same test |
| icon buttons were unnamed for a screen reader | `Icon(..., contentDescription = null)` | the icon's name is its description | same test presses "pause" and "refresh" by name |

### Section 2, fourth pass — the items drag, and the panel that could not be opened

The Items list reordered with two small arrow buttons only. The reference drags the row itself, and
the arrows were the last thing standing between the panel and the spec:

| what was wrong | cause in the code | fix | test |
|---|---|---|---|
| items could only be nudged with buttons | `ItemsEditor` drew a 18dp `drag_handle` icon with no gesture | the icon became `DragHandle`: a 48dp grip, one swap per 32dp travelled, and the same two moves exposed as `customActions` so a switch or keyboard still reorders | `TabReorderTest` |

While writing that test one more hole showed up, and it was bigger than the arrows: at 840dp and wider
the rail had no Properties tile, and picking a part on the canvas only stored `selectedPartId`, so the
right-hand column kept showing the palette and **the property panel was unreachable on tablets and in
landscape**. `CanvasArea` now takes an `onInspect` callback, the rail gained the missing
`tune / Properties` tile, and the panel follows a tap on the canvas. Suite: **86 tests, 0 failures**.

## Still to do (in the order agreed)

2. **Templates removed, blank projects only.** `Templates.kt` is still referenced by `ProjectsScreen`,
   the seed on first run and five tests (`PantryTest` builds its fixture from `Templates.pantry`).
   Removing it means rewriting that fixture as an explicit design and replacing the template grid
   with the empty-state + "new blank project" flow.
3. **Designer rules** — sections that collapse, the exact component catalogue, theme tabs and motion,
   property panel variants, alignment guides, curved dotted links, tidy/undo-tidy, zoom.
4. **Preview** — large phone, real navigation, scrolling, the Back / screen name / Close card, plus
   the Pantry walkthrough (Home → Recipe → Cooking with a running timer).
5. **Prompt tab**, **onboarding**, **RTL polish**, **phone insets and three-column layouts**.
6. **Language and settings pass** — every string in both languages, no hard-coded English.
7. `PARITY.md` rewritten item by item, then the 320/360/412 dp checks and a real-device run.

## Not verified

No emulator or device was available here (no KVM, no adb target). Nothing has been installed or
launched on Android; the runtime is exercised through Robolectric's native graphics only.

### Round 1.1.0 — Bannaa Studio, templates, and a canvas with no tools

* **Identity.** The app is `بنّاء ستوديو – Bannaa Studio` everywhere: launcher label (Arabic in
  `values-ar`), the logo, the settings footer, the build log and the generated source headers. New
  adaptive icon (`ic_launcher_background/foreground/monochrome` + round variant).
* **Home.** A card opens its project on one tap (a full-size transparent target with its own
  semantics, so the name and the buttons stay readable). Creating a project offers six templates —
  Reading list (amber), Budget (teal), Trips (coral), Workout log (blue), Plant care (green), Pantry
  (purple) — plus a blank one. `core/Templates.kt` builds them with the designer's own layout rules,
  so each is a real three- or two-screen design with working links, not a picture.
* **Designer.** The tool strip is gone. Dragging works without choosing a tool, empty space pans, two
  fingers zoom around the pinch centre, a picked-up part lifts with a shadow while its screen glows,
  a guide ticks the hand once when it takes hold, and a part cannot leave its screen. Selection shows
  48dp resize grips (width everywhere it is honoured, height only on parts that have a free height).
  The floating bar is the zoom alone; add screen, preview, tidy, undo tidy, clear and the code editor
  live in ⋮. Parts can be dragged out of the parts panel onto the canvas in the wide layout; tapping
  still adds.
* **Tests.** 140 run, 11 skipped, 0 failures (`TemplatesTest` 6, `HomeScreenTest` 3, `CanvasDropTest` 6).
* **Build.** Signed release APK 1.1.0 (versionCode 7), 8,117,843 bytes,
  SHA-256 `c841a9741d71dc3f7c23ec37ad6ec502046f712dd1145cbc7337413e38671c33`.

**Not tested:** a physical device (no KVM here) — the launcher icon, the feel of the drag, and the
in-app APK build were not exercised on hardware; see `PARITY.md` for the full list.

### Round 1.1.1 — the build reads its own APK before it says done

* `build/apk/AxmlRead.kt` — a binary XML reader (string pool, resource map, element and attribute
  nodes, typed values). The manifest used to be written and never read again.
* `build/ApkCheck.kt` — seven checks run after signing: entries, four-byte alignment of stored
  entries, manifest (package, versionCode, versionName, label resolved through the resource table,
  MAIN/LAUNCHER), resource table header, design decoding back to a `Doc` with the same screen count,
  `dex\n` magic, and apksig's `ApkVerifier` against the key that signed it.
* `BuildEngine` fails the build with the failing check's message instead of returning `ok`.
* The build screen shows a "the APK is read back" capability row in both languages.
* `android/.gitignore` had `build/`, which silently excluded the whole `ai.m3ecanvas.build` package
  (ten files) from git. It is now `/build/`, `/app/build/`, `/runtime/build/`, and the package is
  tracked.
* Tests: 145 run, 11 skipped, 0 failures. `ApkCheckTest` (5) proves a good build passes and that a
  tampered byte, a wrong version, a wrong package or a wrong screen count each fail.
* Release 1.1.1 (versionCode 8), 8,200,071 bytes,
  SHA-256 `b292e012e660c257b7f11c2a6699d8b7ddc0829470746257f2a13ac61c6885b8`.

**On the toolchain itself:** `aapt2`, `d8`, `apksigner`, `zipalign` and `kotlinc` cannot run on
Android — they are desktop ELF/JVM programs. They are not shipped, because files that can never run
are worse than none. What ships is each stage's result, computed in process and cross-checked against
the real SDK tools; see `BUILD.md`. **Not tested:** installing the built APK on a device.

### Round 1.7.0 — three languages, a flag, and the exit where it belongs

* **The designer strip.** The exit moved to the end of the row: in Arabic it is now the last circle
  on the right, 12dp from the edge, with the five tools (⋮, download, play, redo, undo) to its left
  and a gap before it; in English it leads the row on the left and the tools follow. Nothing overlaps.
  `DesignerBarTest` reads the bounds of every button in both directions and asserts the order.
* **The developer card** in Settings carries the independence flag, drawn in Compose (72×48dp, its own
  corner radius, red band with the two green stars and the black band below). `SettingsFlagTest`
  checks the size, the row it shares with the name, and the mirroring in Arabic.
* **Russian** is the third language, after Arabic in the list: 450 entries, the whole `Strings`
  surface (screens, buttons, menus, dialogs, errors, the AI guide, the build log labels) plus the
  generated prompt — its headings, its sentences, its component notes and its per-component style
  notes. `LanguageParityTest` now proves for Arabic *and* Russian that no entry is left in English
  (only brand names, endonyms, `APK`/`AAB` and protocol names such as `OAuth 2.1` are allowed to
  match). `RussianLanguageTest` proves the order, the left-to-right direction, the translated words,
  the Russian prompt, and that the choice survives a restart.
* Tests: 219 run, 0 failures. Debug APK 75,005,947 bytes; release APK 8,570,435 bytes (versionCode
  15, versionName 1.7.0), signed with the debug key as the README says.

**Not tested:** the language *picker dialog* cannot be driven in the Robolectric harness — the
dialog never goes idle there (it does so before any Russian is involved, in English, so it is a
harness limit and not this change); the picker's order is proven through `Lang.entries`, which the
dialog renders in order, and the switch itself through `AppModel.setLanguage` and the recomposed UI.
A physical device was not available, so the flag and the moved exit were checked in bounds, not by
eye.

### Round 1.8.0 — the install dialog, the assistant's words, and the tamper check

* **The install dialog never appearing.** `ApkInstaller` set `AskingUser` when the platform answered
  `STATUS_PENDING_USER_ACTION` and stopped there. That status means the opposite: the system hands the
  confirmation back as `Intent.EXTRA_INTENT` and waits for the app to start it. The intent is now
  read (parcelable API by SDK) and started in its own task; a confirmation that never arrives is a
  named failure instead of a silent wait. `InstallTest` drives all four outcomes through the real
  `InstallReceiver` and asserts the started activity.
* **The assistant says what is wrong in the reader's language.** `ConnResult` carries a reason code,
  and the four things the app itself can be missing — key, model, endpoint, https — are said in
  English, Arabic and Russian instead of surfacing as `model` / `insecure`. `AiTransportTest` stands
  up a real socket, points the client at it, and checks the request (model, bearer token, no stream),
  the answer, and that a 401 keeps the provider's own sentence.
* **The editor names what is broken.** `CodeText.diagnose` scans a file for an unbalanced bracket, a
  string that never closes or a comment that never ends — only what it can prove — and the editor
  shows it in a strip above the text; tapping it puts the caret on the line. Files it cannot judge
  are never called broken. The create dialog now has a fourth choice that opens the editor directly.
* **The tamper check.** Gradle writes the signing certificate's SHA-256 into `BuildConfig` from the
  key that signs the build, so no certificate and no secret sits in the source. Settings shows a card
  when the running certificate differs. Proven by re-signing a copy with another key:
  `af29e9fb…` official, `a681743c…` re-signed — the comparison the card makes.
* Backups are off (`allowBackup=false` plus extraction rules): the AI key is sealed by the keystore
  and a restored copy could never open it, so nothing is worth carrying off the device.
* Tests: 230 run, 27 skipped (the screenshot set), 0 failures. Release APK 8,590,531 bytes,
  versionCode 16, versionName 1.8.0.

**Not tested:** no physical device or emulator was available, so the system install dialog was proven
by the intent that is started, not by watching it appear; the tamper card was proven by the digest
comparison, not by installing a re-signed build. Phase 3 of the request (the full inspector rework,
new component families, maps and charts) was **not** done — see the delivery report.

### Round 1.9.0 — twenty providers with their own marks, and the phone that is not the computer

* **The marks.** Seventeen providers carry a vector mark drawn for this app (`res/drawable/provider_*`),
  each in its own brand colour on a soft disc so a black logo still reads on a dark surface. Ollama,
  LM Studio and the custom slot keep a monogram — "O", "LM", and the gear — because a llama, a
  wordmark and a generic provider have no honest geometric stand-in. `ProviderSettingsTest` asserts
  the count (17 marks, 3 monograms) so a missing file cannot pass unnoticed.
* **The card.** One shape for all twenty: two columns, 20 dp corners, a shadow that lifts on selection,
  colours that animate rather than jump, and the theme's primary (purple in the default palette) for
  the selected one.
* **The chat header.** The provider's mark, its name and the model in use sit above every conversation,
  in the full screen and in the designer's panel. Tapping the header opens one menu: the models pinned
  for this provider first, then all twenty providers, with a tick on the current one. A provider with
  no key shows "Set up" instead of a model name and leads to its settings. The choice is written through
  `setAi`, so it survives a restart.
* **LM Studio on a phone — the real cause.** `isLocal` only knew `localhost`, `127.0.0.1`, `10.0.2.2`
  and `[::1]`. A phone pointed at its computer (`http://192.168.1.20:1234/v1`) was therefore treated as
  an insecure remote host and refused, and even when the address was accepted Android blocks cleartext
  HTTP. Now: loopback, `*.local`, 127/8, 10/8, 192.168/16, 172.16–31/12 and 169.254/16 count as local;
  `network_security_config.xml` permits cleartext while `isSecure` still refuses plain http to anything
  public; a failure with no answer from a loopback address carries the code `lan`, and the settings
  screen explains, under the endpoint, that localhost is the phone, with the shape of the address that
  works and the switch to turn on in LM Studio. A server that answers 401 keeps its own words — the
  hint only appears when nobody answered.
* **Azure** keeps the deployment name in Model and gained an API version field of its own
  (`ai.apiVersion`, per provider), which the chat and model-list URLs carry.
* Tests: 238 run, 27 skipped, 0 failures. Release APK 8,619,943 bytes, versionCode 17, 1.9.0.

**Not tested:** no device, so the marks and the two-column card were verified by compiling and by
resource inspection in the release APK, not by looking at them; no real LM Studio or Ollama server was
reachable from here, so the LAN path is proven by the address rules and the error codes, not by a
successful local call.

### Round 1.10.0 — the layers panel earns its name, and lint can finally run

**Diagnosis first.** `./gradlew lintDebug` could not run at all: the generated
`app/build/generated/runtimeAssets` directory (the dex the in-app builder ships) was an output of
`bundleRuntimeDex` that only `merge*Assets` declared a dependency on, so Gradle refused to let lint
read it. Fixed by declaring the dependency for every lint task; lint now completes and reports
2 errors / 41 warnings instead of failing.

**The two lint errors were real, and are fixed.**
* `Renderer.kt` called `Modifier.then(clickable(...))` where `clickable` is a `Modifier` factory with
  an implicit receiver — the modifier it builds is not the one `then` receives. It now builds
  `Modifier.clickable(...)` explicitly.
* `CodeEditorScreen.kt` wrapped the whole editor in a `BoxWithConstraints` whose scope was never read,
  paying for a subcomposition and a measurement pass on every recomposition. It is a plain `Box` now.
* Also fixed: `String.format("%.1f", …)` without a locale (lint `DefaultLocale`) — a temperature read
  as "0,7" in half the world.

**Components panel.** A *Recent* row, newest first, no repeats, at most eight, recorded by both ways a
part reaches the canvas (`addPart` and `dropPart`) — it used to be missing from `addPart` entirely.

**Layers panel, rewritten.** Search over names and kinds; a two-level tree (layer → its parts) with a
chevron that collapses a layer; selection shared with the canvas in both directions; lock and unlock
(a locked layer refuses to be dragged); rename; duplicate (fresh ids for the copy, +8 dp lower);
reorder; delete. Long-press drag moves a layer with a 2 dp primary-coloured drop line under the target
row, and `canMoveGroup` refuses the moves that would corrupt the tree: a layer onto itself, a locked
layer, or a layer inside its own children — the panel says why instead of doing it.

**Tests.** 246 run, 27 skipped, 0 failures (was 238). `LayersTest` covers rename, duplicate, lock,
the forbidden drops, the drop-line position, the recent row, and 500 parts added plus an edit under a
15 s budget. Build: versionCode 18, 1.10.0.

**Not done in this round, and not claimed:** the inspector groups were already present and were left
as they are; the MCP settings screen already has per-server enable, per-tool enable, a confirmation
step for writing tools and a log — it was not reworked. Phase 6 (Hindi `values-hi`, Japanese
`values-ja`) was **not** started: `I18n.kt` holds ~400 strings in a three-language `t(en, ar, ru)`
helper, and translating all of them properly is not something that can be done honestly in the time
left. No device or emulator was available, so nothing here was seen on a screen.

### Round 1.11.0 — Hindi and Japanese, and nothing left in English

**How it was built.** The app's words live in `core/I18n.kt` as `t(en, ar, ru)` values rather than in
`values-*` resources, because the language is switched inside the running app. Hindi and Japanese are
therefore keyed by the English text: `hiStrings` and `jaStrings` (two new files) hold one entry per
English word, and `t()` reads them for `Lang.Hi` / `Lang.Ja`, falling back to English — never to Arabic
or Russian — when an entry is missing. A new string now costs one line in `I18n.kt` and two in the
dictionaries, instead of a fourth and fifth argument at every call site.

**Coverage.** 488 English words, all 488 translated into both languages (`I18nKeys.kt` holds the list
the test reads). Beyond `t()`: `screensMany`, `problemAt`, the navigation and tab defaults, the
component names (`kindLabels`), the supporting placeholder texts, the five list defaults
(`selectOptions`, `fabMenuTabs`, `splitMenuTabs`, …), and the whole generated prompt
(`PromptWordsHi`, `PromptWordsJa`, plus the theme sentence, the target line and the three guidance
bullets) — every `when (lang)` in the project now has its five branches, which the compiler enforced.

**Tests.** 251 run, 27 skipped, 0 failures. `TranslationTest` asserts that no word is missing in
either language, that every `$placeholder` survives translation, that the five languages are in the
picker in order, that neither new language is right-to-left, and that the words a designer meets first
are really in Devanagari and in kana/kanji. `RussianLanguageTest`'s three-language assertion was
updated to the five.

**Not done:** Android's per-app language (`locales_config.xml`) is not used by this app at all — the
in-app switcher is the mechanism, and the choice is persisted with the other settings, so it survives a
restart. No device was available: nothing here was seen on a screen, so text clipping in Devanagari or
Japanese at 320 dp, and the RTL/LTR mixing, are untested.

### Round 1.12.0 — the inspector's missing groups, honoured by the renderer

**What was missing and is now there.** The panel had size, style, colour, corners, align, text, items
and events, but nothing for *position*, *margins*, *padding*, *border*, *shadow* or *font* — the six
the brief lists. They are now data on `Item` (`marginH`, `marginV`, `padH`, `padV`, `borderWidth`,
`borderColor`, `elevation`, `fontFamily`), all nullable, so a project saved before this round opens
byte-identical and draws exactly as it did.

**Honoured, not decorative.** `Renderer.Part` gained one wrapper: margins inset the part inside its
box, then a shadow (`Modifier.shadow`, through the part's own `itemShape`), then a border in the
chosen token colour, then padding around the content — in that order, so a border sits between the
margin and the padding as a designer expects. `familyOf()` maps the three families, and `Kind.Text`
reads it. `position` edits the layer's `x`/`y` through `placeGroup`, clamped to the canvas.

**Words.** Fourteen new strings (`Spacing`, `Margins`, `Padding`, `Horizontal`, `Vertical`, `Border`,
`Shadow`, `Elevation`, `Font`, `Default`, `Serif`, `Monospace`, `Position`, `Reset`) in all five
languages; the dictionaries and `usedEnglish` were regenerated, now 501 words, and `TranslationTest`
still finds no gap.

**Tests.** 256 run, 27 skipped, 0 failures. `InspectorFieldsTest` (5) proves the new fields survive a
save and come back, that a blank project still has them null and `familyOf` falls back rather than
crashing, that an exact position is clamped (0 … 8000), that the panel finds a part's layer, and that
the inspector really draws Spacing, Margins, Padding, Border, Shadow, Font and Position for a selected
part (Compose assertions, not a screenshot).

**Still not verified.** No device: whether 32 dp of padding leaves a 48 dp touch target on a 320 dp
screen, how the shadow looks in dark mode, and whether Devanagari text with a serif family clips — were
not seen on a screen. Margins here are the part's inset inside its own box; the *screen* margin is
still the layer's x/y.

### Round 1.13.0 — the controls that lied

A report of "some buttons do nothing, and some do the opposite" was taken literally: a new suite presses
controls and reads the model afterwards (`ControlsRespondTest`, 10 tests). Three real defects fell out.

**1. The layer arrows were swapped.** `AppModel.reorderPart(id, up)` moved the layer to `idx + 1` — the
later index — while the panel draws top to bottom, so the up arrow pushed a layer *down* and the down
arrow pulled it *up*. Now `up` is `idx - 1`, both bounded. Tested at the first, middle and last layer.

**2. "Both" in the designer's theme panel left dark on.** `copy(bothModes = true)` never cleared
`dark`, so choosing "follow the phone" kept the app dark. Fixed in the panel and guarded in
`updateTheme`, so no future caller can create the contradiction: both modes on => dark off.

**3. The palette swatches were invisible to a screen reader.** The circles were a `clickable` Box with
no description, no role and no selected state. They now carry `contentDescription`, `Role.Button` and
`selected`. The MCP card also gained a named "Add a server" button with a 48 dp target next to its
header icon.

**Tested:** brightness 3 ways, contrast 3 ways, palette switch, dynamic-colour switch twice, undo/redo,
zoom in and out, an inspector switch (not inverted), layer up/down, "both" clearing dark.
**Not tested:** the Add-a-server *dialog* — the Compose root count stays at one after the press, so the
editor was not proven to open under Robolectric. First thing to check on a device.
