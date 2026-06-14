# FocusLock — Architecture

A technical overview of how FocusLock is put together: the package layout, the key components, and the design decisions behind the trickier parts.

---

## Stack & build configuration

- **Kotlin** + **Jetpack Compose** (Material 3) for all in-app UI.
- **Plain Android Views** for system overlays (the block screen and floating exit chip) — Compose inside a window-manager overlay is unreliable, so those are deliberately old-school Views.
- **Persistence:** Jetpack **DataStore (Preferences)** holding a JSON blob serialized with **kotlinx.serialization**.
- **Background work:** a single **foreground `Service`** that ticks every second.
- **Build:** AGP 9.2.x, Kotlin 2.2.x, Compose BOM 2026.02.x, `compileSdk`/`targetSdk` 36, `minSdk` 26, Kotlin DSL + version catalog.

Package root: `com.focuslock.app`.

---

## Package layout

```
com.focuslock.app/
├── data/
│   ├── ModeSettings.kt         # the whole settings model (Task, TimeWindow, ModeSettings, FocusLockSettings)
│   ├── SettingsRepository.kt   # DataStore read/write of the JSON settings blob
│   └── (installed apps)        # enumerating launchable apps + icons
├── monitor/
│   ├── MonitorService.kt       # foreground service; 1s tick; enforcement
│   ├── ScheduleEvaluator.kt    # pure logic: which mode should be active right now
│   ├── ActiveMode.kt           # ModeKind enum + ActiveModeState + the shared StateFlow
│   ├── ModeController.kt       # start/stop a mode, parse time strings, compute end times
│   ├── ForegroundDetector.kt   # which app is in the foreground
│   ├── OverlayManager.kt       # show/hide the block overlay (Views)
│   ├── FloatingExit.kt         # the floating exit chip for Editing (Views)
│   ├── FrictionState.kt        # which friction apps are currently "granted"
│   ├── FocusState.kt           # Focus suppress-until-window-end timestamp
│   ├── BootReceiver.kt         # restart the service on boot
│   └── SystemApps.kt           # launcher/system package sets
├── gate/
│   ├── MathGate.kt             # question generation
│   ├── MathGateScreen.kt       # Compose UI for the gate
│   └── MathGateActivity.kt     # hosts the gate (unlock / exit / exitFocus modes)
├── morning/
│   ├── MorningLockHome.kt      # the Morning lock screen (tasks, clock, close-X, gear)
│   ├── MorningTasks.kt         # per-day routine session: task states, timers, cooldown
│   ├── MorningAudioGate.kt     # wake-up audio gate (needs headphones)
│   ├── HeadphoneDetector.kt    # is a headset connected
│   └── MorningLatch.kt         # persisted "Morning is latched today" flag
├── launcher/
│   ├── LauncherActivity.kt     # THE ROUTER: decides which lock/home screen to show
│   ├── LauncherHome.kt         # Night + Editing lock home (label/accent passed in)
│   ├── FocusLockHome.kt        # Focus lock home (minimal)
│   ├── NormalHome.kt           # the "no active mode" home (clock + app search)
│   ├── NightChecklist.kt       # Night checklist state
│   ├── AllowedAppsPopup.kt     # the allowed-apps picker
│   └── ModeEditGear.kt         # gear → edit other modes while locked in
└── ui/
    ├── MainActivity.kt         # hosts the editors / mode cards
    ├── HomeScreen.kt           # the four mode cards
    ├── Screen.kt               # navigation enum
    ├── screens/                # MorningEditScreen, NightEditScreen, EditingEditScreen, FocusEditScreen
    ├── components/             # shared editor widgets (time picker, task dialog, toggles, app picker)
    └── theme/                  # Color.kt + theme (pure-black monospace aesthetic)
```

---

## How it works at runtime

### The settings model (`data/`)
Everything the user configures lives in one serializable tree:

- `Task(id, name, timerMinutes, days)`
- `TimeWindow(start, end)`
- `ModeSettings(...)` — start/end time, active days, cooldown, exit questions, tasks, allowed apps, friction apps + question count, per-day plans (`tasksByDay`), rest days, and window fields (shared vs. per-day, and Focus's multiple windows).
- `FocusLockSettings(morning, night, editing, focus)` — the four `ModeSettings`.

`SettingsRepository` exposes a `Flow` of this tree from DataStore and writes updates back. JSON is configured with `ignoreUnknownKeys = true`, and because `encodeDefaults` defaults to **false**, default-valued fields aren't persisted — which makes adding new fields backward-compatible.

### The monitor service (`monitor/MonitorService.kt`)
A foreground service runs a coroutine loop that **ticks once per second**:

1. Read the current foreground app (`ForegroundDetector`).
2. Read the current `ActiveMode` state.
3. Ask `ScheduleEvaluator` which mode *should* be active now.
4. Set/clear `ActiveMode` accordingly and **enforce** — if the foreground app isn't allowed (and isn't the launcher, a system app, FocusLock itself, or a granted friction app), show the block overlay; otherwise hide it.

Friction apps are special-cased: instead of a hard block, opening one launches the math gate (debounced) and grants temporary access on success.

### The schedule evaluator (`monitor/ScheduleEvaluator.kt`)
Pure, side-effect-free logic. It resolves "what mode is active right now?" using the settings and the current time, handling:
- per-day vs. shared windows,
- rest days and empty-plan days (mode off),
- windows that cross midnight,
- Monday-first day indexing,
- Focus's multiple windows per day and its post-gate suppression.

Evaluation priority is **Night → Morning → Focus**.

### Active mode state (`monitor/ActiveMode.kt`)
```kotlin
enum class ModeKind { MORNING, NIGHT, EDITING, FOCUS }

data class ActiveModeState(
    val kind: ModeKind,
    val allowedApps: List<String>,
    val endAtMillis: Long,
    val takeOverLauncher: Boolean,
    val manual: Boolean,
    ...
)

object ActiveMode { val state = MutableStateFlow<ActiveModeState?>(null) }
```
This is a process-local `StateFlow`. Both the service and the launcher observe it.

### The launcher router (`launcher/LauncherActivity.kt`)
`LauncherActivity` is registered as a HOME launcher. It's the single place that decides what the home screen shows. It computes an **effective mode** and renders:
- Morning → audio gate (until passed) → `MorningLockHome`
- Focus → `FocusLockHome`
- Night / Editing → `LauncherHome` (with the right label + accent)
- otherwise → `NormalHome`

---

## Notable design decisions

### The Morning "latch" lives in the launcher, not the service
The hardest bug in this project: Morning needs to **stay active after its time window ends** until the user explicitly closes it. The original latch lived in the service (`ActiveMode.manual = true`, never auto-cleared). But the launcher couldn't reliably observe that state at the moment the window ended, so it fell back to the schedule — which goes empty at window end — and closed Morning.

The fix: **`MorningLatch`** is a small, **persisted** flag (SharedPreferences, keyed by epoch-day) owned by the launcher. When Morning's window starts, the launcher latches it; it keeps showing Morning until the user taps the close button (which clears the latch) or the day rolls over. This makes the behavior independent of service timing/lifecycle entirely.

### Overlays use Views, not Compose
The block overlay and the floating exit chip are added directly via the window manager as plain Android Views. Compose hosted inside a window-manager overlay was crash-prone, so those surfaces are intentionally not Compose.

### Self-exemption from blocking
The enforcement check always allows FocusLock's own package (`current == packageName`). That's why you can open the app's editors *over* an active mode — for example, the "edit other modes" gear launches `MainActivity` on top of a running Morning without being blocked.

### Editing uses overlay blocking instead of launcher takeover
Three modes take over the launcher (so Home itself is the locked screen). Editing deliberately doesn't — it leaves your normal home and only covers distracting apps, which suits a lighter manual focus block.

### Idempotent daily sessions
`MorningTasks` and `NightChecklist` build a per-day session that's **idempotent** — recreating the activity or pressing back never resets progress or replays the audio gate.

---

## Things to watch when extending it

- **In-memory `ActiveMode`** is lost if the app process is killed (e.g. aggressive battery management). The Morning latch survives this because it's persisted; other in-memory state does not.
- **DataStore `encodeDefaults = false`**: changing a field's *default* effectively migrates existing data, since default values were never written.
- **Each Compose symbol needs its own import** — a recurring source of build errors during development.
- **`active` is read via `collectAsState()` (a delegated property)** in the launcher, so it can't be smart-cast to non-null; use safe calls (`active?.x`).
- **Per-day vs. shared windows** must be resolved the *same way* everywhere (the scheduler and any UI that checks "are we in the window") or the UI and the actual schedule drift apart.

---

## Permissions used

| Permission | Why |
|------------|-----|
| Usage access | detect the foreground app |
| Display over other apps | draw the block overlay + floating exit |
| Default Home app | launcher takeover during a mode |
| Notifications | foreground-service ongoing notification |
| Boot completed | restart the monitor after reboot |
