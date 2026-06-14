# FocusLock

**A native Android app-blocker and launcher replacement that helps you control how — and when — you use your phone.**

FocusLock is a focus/digital-wellbeing app for Android, built from scratch in Kotlin and Jetpack Compose. Instead of a single on/off blocker, it offers **four distinct modes** for different parts of your day, each with its own rules, friction, and lock screen. It can take over as your home launcher, so the blocked state *is* your home screen — there's no app to "close."

Built and tested on a **Samsung Galaxy S24+** (One UI, Android 14+).

> Status: working personal project. All four modes are functional on a physical device.

---

## Why it exists

Most blockers are easy to bypass — you just turn them off. FocusLock adds **friction** and **schedules** so the easy path is to stay focused:

- It can **auto-start** on a schedule and (for Morning mode) **stay locked until you deliberately exit**, not just until a timer runs out.
- It puts **math gates** in front of the "off" switch and in front of distracting apps.
- It replaces your **home launcher** during a mode, so there's no normal home screen to escape to — only the apps you allowed.

---

## The four modes

| Mode | Purpose | Starts | Ends |
|------|---------|--------|------|
| **🌅 Morning** | Protect your morning routine | Auto, on a schedule | **Latches** — stays until you tap the close (✕). Never auto-closes. |
| **🌙 Night** | Wind down before bed | Auto, on a schedule | Auto-closes at the end of its window |
| **✏️ Editing** | A manual focus block with overlay blocking | Manual (Start) | Manual exit through a math gate |
| **🎯 Focus** | Midday anti-doomscroll | Auto (multiple windows) **or** Start Now with a preset duration | Math gate (6 questions) or window end |

Each mode has its own configurable allowed-apps list, time windows, and friction.

---

## Key features

- **Launcher takeover** — Morning, Night, and Focus replace the home screen with a distraction-free lock home showing only your allowed apps and a clock.
- **Schedule-driven activation** — per-day time windows, rest days, and per-day task/checklist plans.
- **Morning "latch"** — Morning auto-starts and then stays put after its window ends; the only way out is the explicit close button.
- **Math friction gates** — optional math questions in front of specific apps and in front of exiting a mode (configurable difficulty/count).
- **Morning routine tasks** — ordered tasks with optional per-task timers and cooldowns, plus a headphone "wake-up audio" gate on the first unlock of the day.
- **Night checklist** — a simple tap-to-tick wind-down checklist and an optional "no screens after" cutoff.
- **Edit-from-inside gear** — while locked into Morning or Night, a gear button lets you edit the *other* modes without being able to change or close the one you're in.
- **Preview** — see exactly what a Morning/Night lock screen will look like, harmlessly, before it goes live.
- **Survives reboot** — a boot receiver restarts the monitor service after a restart.

---

## Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3), with plain Android Views for system overlays
- **Persistence:** Jetpack DataStore (Preferences) + kotlinx.serialization (JSON)
- **Background:** a foreground `Service` that ticks once per second to evaluate the schedule and enforce blocking
- **Build:** Android Gradle Plugin 9.2.x, Kotlin 2.2.x, Compose BOM 2026.02.x, `compileSdk`/`targetSdk` 36, `minSdk` 26 (Kotlin DSL + version catalog)

---

## Build & install

You'll need Android Studio (recent stable) and a device or emulator running Android 8.0+ (API 26+).

```bash
# from the project root, with a device connected over USB and debugging enabled
./gradlew installDebug      # macOS / Linux
.\gradlew installDebug      # Windows PowerShell
```

Or open the project in Android Studio and hit **Run**.

### Permissions to grant after first launch

FocusLock needs a few sensitive permissions to do its job. Grant them from the app or from system settings:

1. **Usage access** — to detect which app is in the foreground.
2. **Display over other apps** (draw overlays) — to show the block screen and floating exit button.
3. **Set as default Home app** — so it can take over the launcher during a mode.
4. **Notifications** — the monitor runs as a foreground service with an ongoing notification.

On Samsung/One UI, also exclude FocusLock from battery optimization so the service isn't killed.

---

## Repository layout

```
app/src/main/java/com/focuslock/app/
├── data/        # settings model + DataStore repository, installed-apps
├── monitor/     # foreground service, schedule evaluator, active-mode state, overlays, boot receiver
├── gate/        # math gate (friction + exit)
├── morning/     # Morning lock home, routine tasks, audio gate, latch
├── launcher/    # the home/lock router + Night/Editing/Focus/Normal home screens
└── ui/          # MainActivity, mode cards, per-mode editors, theme
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for how the pieces fit together, and [FEATURES.md](FEATURES.md) for a full walkthrough of every mode and how to use it.

---

## Notes

This is a personal project built for my own phone, developed iteratively and tested on real hardware. It isn't published on the Play Store and isn't intended as a polished consumer release — but every feature listed here works on-device. Contributions/forks welcome if you find it useful.
