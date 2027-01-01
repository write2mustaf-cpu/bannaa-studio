# Round 2 — what changed, what was already there, what is not done

Version 1.24.0 (versionCode 36). 365 unit tests, 0 failures. Debug and release APKs build.
Nothing in this round was tested on a phone: no device or emulator is attached to this machine.

## 1. AI chat (priority)

| Requirement | State |
| --- | --- |
| Calm white background, own palette | already there — `AiSkin` (page/bar/line/ink/muted/accent), not tied to the design theme |
| Welcome message centred in a new chat | done — `aiWelcomeTitle` + `aiGreeting`, centred, max width 520dp |
| Composer: one rounded bar with send, microphone, attach | done — 28dp capsule, attach + growing field + mic + send |
| Header in one line: close, model, new chat, history, saved, key | done — `ChatHead`; the model capsule takes the free width and ellipsizes, never pushes a button off |
| Model changeable from the header | done — the capsule opens a provider list with a tick, then the model in use |
| Messages: comfortable size, streaming | already there — 14sp/21sp line height; streaming repaints the same message |
| Copy, regenerate, edit a message | done — under each turn, 48dp targets |
| Stop cancels the request | already there — `stopChat()` |
| Change applied on request only, with a diff and an undo | done — `designDiff()` lines under the card, `undoAppliedDesign()` |
| Saved designs | done — `SavedDesignsSheet`, a view over the designs in the conversation (no second list to drift) |
| Attach a file | done — system picker, text read into the field; a binary file says so instead of failing silently |
| Dictation | done — system recogniser via `RecognizerIntent`; absence of a recogniser is reported in words |
| "Connected" only after a real test | done — `aiCheck(provider, settings)` keyed to endpoint+model; a changed setting makes the check stale; the badge says "not tested" |
| Failure shows code + server sentence | done — status line + provider body under the label, 400 chars |
| Agent models warned about | done — `agent-notice` under the model field |
| Advanced card with retries and fallback | done — bordered card with the assistant's mark: temperature, max tokens, timeout, retries, fallback model, streaming, system prompt |
| **A live "مرحبا" → reply** | **not verified.** No provider key exists in this environment and no device is attached. An end-to-end test over a loopback socket was written, then removed: Robolectric's `java.net.http.HttpClient` fails against a hand-written socket server (`SocketException`), so it proved nothing and would have been a red test in the suite. |

## 2. Designer

| Requirement | State |
| --- | --- |
| Exit at the physical right edge, no project name/icon | done — pinned right in both directions (`rtl` decides order) |
| No theme button in the bar; AI reachable | already there — the dock holds AI; the bar has undo, redo, play, build, ⋮ |
| ⋮ holds only Projects, Export, Code editor | done — Libraries row removed; Libraries now lives in Settings so the screen stays reachable |
| Phone icon, 5 circular tools, 48dp | already there |
| No fixed order for panels; extra tools in ⋮; three columns on tablet | already there (`DesignerDock`, `expanded`) |
| Tools panels as bottom sheets | already there |
| Properties: sections, sliders with numbers, 3×3 align, half/standard/full, S/M/L, trigger tab | already there (`Inspector.kt`) — not re-checked line by line |
| 50–60 circular buttons | not audited: no exhaustive audit of every control in the editor was done this round |
| Code editor: four files, no button strip, ⋮ menu, preview, numbered lines | not audited this round |

## 3. Projects

| Requirement | State |
| --- | --- |
| No templates; a new project is blank | already there — no template code exists in the tree |
| Create dialog: import, export, code editor | already there (blank, code, import, export) |
| Import/export with three options, third with a professional name | **not done** — two options each (zip, code) |
| Live preview of screens, theme-tinted background | already there |
| Search, AI button, settings button, import, link, + | already there — AI disc and settings circle side by side |
| Local-save note with Export all, Create project button | already there |
| Number of screens, ⋮ on each card | already there |

## 4. Settings, build, install

| Requirement | State |
| --- | --- |
| Developer card with the Syrian flag and the contact rows | already there |
| MCP: add, edit, delete, test, log, approval before a write | already there — `PackageInstaller`-style session flow, `connectServer`, per-tool approval card |
| Install button opens the system installer | implemented (`ApkInstaller`, session + `REQUEST_INSTALL_PACKAGES` + result receiver); **not verified on a device** |
| Libraries kept, only the buttons removed | partially — the screen is intact, its entry point moved to Settings |

## What this round did not touch

- The code editor screen beyond compiling.
- The build pipeline (aapt2, D8/R8, signing) beyond producing both APKs.
- Any visual QA at 320/360/412dp: the layout tests that exist run at fixed qualifiers and pass, but no screenshot review was done.

## Honest summary

The AI screen was rebuilt to the requested shape and the designer bar was corrected. The rest of the
list was either already true in the tree or is listed above as not done. The one acceptance test that
matters most — a real greeting answered by a real provider — could not be run here.
