# 🔨 Whack-a-Mole: Meadow Deluxe

A fast, custom-painted arcade whack-a-mole built with **Java Swing + Java2D** —
no external libraries, no assets to install. Fully scaled UI, synthesized
sound effects, and three procedurally generated music tracks.

> Part of the [JavaGAmesCollection](../README.md).

---

## Features

- **3 game modes**
  - **Classic Frenzy** — 60 seconds, every mole type, levels ramp up.
  - **Survival** — endless, 3 hearts; bombs and escaped moles cost hearts (Heart moles heal).
  - **Zen Garden** — 90 seconds, no bombs, gentler pace.
- **Mole cast** — Normal (+10), Golden (+50, fast), Bomb (never whack!), Frost
  (freezes time & moles), Double (x2 points), Heart (+3s or +1 heart in Survival).
- **Streak system** — chain hits within a 4-second window:
  - 5 in a row → **x2**, 10 → **x3 + Frenzy**, 15 → **x4**, 20 → **x5**, 25 → **x6**.
  - 5+ is an **ULTRA STREAK** with a HUD callout.
  - Escaped moles do **not** break your streak — only a whiff (empty click) or
    letting the streak timer run out does.
  - Rising-pitch achievement chime on every hit, special fanfare on 5-streak
    milestones.
- **Alive moles** — breathing, bobbing, swaying, blinking eyes that look around,
  stretch on rise and squash-jiggle on impact.
- **Animated hammer** — wind-up → fast downward strike → rebound, with motion
  streaks, impact ring, and head squash. The head lands exactly on the cursor.
- **Background music** — one synthesized OST per mode, looping seamlessly:
  - Classic Frenzy — *Meadow Stroll* (warm, chilled, 84 bpm).
  - Survival — *Heartbeat Chase* (slow tense pulse breaking into a rapid 156 bpm chase).
  - Zen Garden — *Garden Breeze* (soft pads + pentatonic bells, 58 bpm).
- **Audio panel** — independent **SFX** and **MUSIC** volume together with a
  master mute, in 10% steps.
- **Responsive scaling** — logical 840×730 canvas scales uniformly to any window
  size / fullscreen resolution; resizing and maximizing keep everything aligned.
- **High scores** — saved per mode & difficulty to
  `%USERPROFILE%\.whackamole_deluxe.properties`.

---

## Controls

| Action | Input |
|---|---|
| Whack | Left click |
| Pause / Resume | `SPACE` or `ESC` |
| Audio settings | **AUDIO** chip (top-right) |
| Menu navigation | On-screen buttons |

---

## Running & Building

**Play the release build:**

- `release/Whack-a-Mole Deluxe/Whack-a-Mole Deluxe.exe` (bundled runtime, no Java needed), or
- `java -jar release/whackamole-deluxe.jar` (Java 11+).

**Rebuild from source** (needs JDK 17+):

```bat
cd dev
build-and-package.bat
```

This compiles `dev/src/WhackAMoleDeluxe.java`, regenerates the jar, and packages
the native app image into `release/`. See [`dev/README-DEV.md`](dev/README-DEV.md)
for developer notes.

---

## Folder Layout

```
WhackAMoleDeluxe/
├── README.md              ← you are here
├── dev/                   ← source, tools, build script, intermediates
│   ├── src/WhackAMoleDeluxe.java
│   ├── tools/IconGen.java
│   ├── build-and-package.bat
│   └── README-DEV.md
└── release/               ← player-facing build
    ├── whackamole-deluxe.jar
    ├── READ-ME-FIRST.txt
    └── Whack-a-Mole Deluxe/   ← native .exe + bundled runtime
```

---

*Built with Java, stubbornness, and way too many late-night ideas.* 🎮
