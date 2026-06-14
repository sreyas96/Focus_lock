# FocusLock — Features & How to Use

This is the full walkthrough: what each mode does, how to set it up, and how it behaves in daily use.

---

## First-time setup

1. Install the app (`./gradlew installDebug` or run from Android Studio).
2. Open FocusLock. Grant the permissions it asks for:
   - **Usage access** (detect foreground app)
   - **Display over other apps** (show block screen + floating exit)
   - **Set as default Home app** (launcher takeover)
   - **Notifications** (the always-on monitor notification)
3. On Samsung/One UI, turn **off** battery optimization for FocusLock so it isn't killed in the background.
4. From the home screen (the four mode cards), tap a mode to open its editor and configure it.

The home screen shows four cards — **Morning, Night, Editing, Focus**. Tapping a card opens that mode's editor. The bottom-right gear opens app settings.

---

## 🌅 Morning mode

**Goal:** protect your morning. It starts on its own and won't let you wander into your phone until you've actually engaged with your routine.

### How it behaves
- **Auto-starts** when the current time enters the Morning window.
- On the **first unlock of the day**, an **audio gate** plays a wake-up sound — you need headphones/earbuds connected to pass it (a nudge to actually get up).
- Shows your **routine tasks** in order. Each task can have an optional **timer** and there can be a **cooldown** between tasks.
- **Latches:** once the window starts, Morning stays active **even after the window ends**. It will *not* auto-close.
- When the window is over, a small **✕ (close)** appears top-right. Tapping it asks "Exit Morning mode?" — confirm to end it. **This is the only way to leave Morning.**

### How to set it up
In the Morning editor you can configure:
- **Time window** — either one shared window for every day, or a **per-day** window.
- **Daily plan** — same tasks every day, or different tasks per day. A **rest day** turns Morning off for that day; an empty day is also off.
- **Tasks** — name, optional timer (minutes), and which days they apply to.
- **Cooldown** — minutes to wait between finishing one task and starting the next.
- **Allowed apps** — up to **20** apps you can still open while locked in.
- **Per-app friction** — mark apps that should require passing a **math gate** before opening.

Use the **Preview** button to see the lock screen exactly as it'll appear, without arming anything.

---

## 🌙 Night mode

**Goal:** wind down. Lighter than Morning — a checklist instead of timed tasks, and it ends on its own.

### How it behaves
- **Auto-starts** in its window and **auto-closes** when the window ends.
- Shows a **checklist** — tap items to tick them off. No timers, no cooldown.
- Optional **"No screens after"** cutoff time.

### How to set it up
- **Time window** — shared or per-day.
- **Rest days** — turn Night off on chosen days.
- **Checklist items** — same every day or per-day.
- **No screens after** — a hard cutoff time.
- **Allowed apps** — up to **20**.

Night also has a **Preview** button.

---

## ✏️ Editing mode

**Goal:** a manual focus session with **overlay blocking** (it does *not* take over the launcher — it just blocks distracting apps on top of your normal home).

### How it behaves
- You **start it manually** and **exit manually**.
- Blocked apps get covered by a block overlay when you open them.
- A **floating exit chip** stays on screen; tapping it requires passing a **math gate** to leave.
- Apps you tagged with **per-app friction** show a math gate before opening.

### How to set it up
- **Allowed apps** — up to **10**.
- **Friction apps** + **number of math questions** for the per-app gate.
- **Exit questions** — how many math questions to answer to leave the mode.

---

## 🎯 Focus mode

**Goal:** kill midday doomscrolling. The strictest exit — always a math gate.

### How it behaves
- Can **auto-start** on **multiple windows per day**, or you can **Start Now** with a preset duration.
- **Start Now** presets: **15 / 30 / 45 / 60 / 90 / 120** minutes, or a **custom** number of minutes.
- Minimal lock home (clock + allowed apps + exit).
- **Exit always requires 6 math questions.** After passing, it won't immediately re-lock — it stays off until the current window ends.

### How to set it up
- **Windows** — multiple time windows per day; "same window every day" toggle and rest days.
- **Allowed apps** — up to **10**.

---

## Features that span the modes

### Allowed apps
Each mode keeps its own list of apps you can still launch while locked in (max 20 for Morning/Night, 10 for Editing/Focus). On the lock screens, tap **Allowed apps** to pick one.

### Math friction gates
Two kinds:
- **Per-app friction** — opening a tagged app pops a math gate first. Configurable question count.
- **Exit gate** — leaving Editing and Focus requires passing math questions (Focus is fixed at 6).

The point is to add just enough friction that mindless opening/quitting becomes a deliberate choice.

### Edit other modes while locked in (the gear)
While locked into **Morning** or **Night**, a **gear button** opens a small menu to edit the *other* three modes. The mode you're currently in is intentionally **excluded**, so you can't weaken or close the mode you committed to. (Editing and Focus don't need this — they're exitable by design.)

### Preview
Morning and Night have a **Preview** button in their editors that shows the real lock screen harmlessly — no blocking, exit any time — so you can check the look and wording before it goes live.

### Launcher takeover vs. overlay
- **Morning, Night, Focus** take over the **home launcher** — pressing Home shows the lock home, so there's nothing to escape to.
- **Editing** uses an **overlay** instead, leaving your normal home in place and just blocking distracting apps.

### Survives reboot
A boot receiver restarts the monitor service after the phone restarts, so schedules keep working.

---

## Everyday flow

1. Configure each mode once in its editor.
2. Morning/Night/Focus then **arm themselves** on schedule — you don't have to do anything.
3. When a mode is active, your phone shows that mode's lock home: clock, allowed apps, and the relevant tasks/checklist.
4. Leave a mode only through its intended exit:
   - **Morning** → the ✕ that appears after the window ends.
   - **Night** → ends itself at the window's end.
   - **Editing/Focus** → the math exit gate.

---

## Troubleshooting

- **A mode didn't start on schedule** → check that the day isn't a rest day, the day's task/checklist plan isn't empty, and the time window is correct (per-day vs. shared).
- **The mode got killed in the background** → disable battery optimization for FocusLock (especially on Samsung/One UI).
- **Apps aren't being blocked** → confirm Usage access and "Display over other apps" are granted, and that FocusLock is set as the default Home app for launcher-takeover modes.
