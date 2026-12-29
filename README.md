<div align="center">

# 🎮 JavaGAmesCollection

### *"Small games, big dream.. one idea at a time."*

> A growing shelf of playable experiments written in Java. No giant engines, no
> thousand-file frameworks — just clean code, custom-painted pixels, and the joy
> of making something you can actually double-click and play.

![Java](https://img.shields.io/badge/Made%20with-Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/UI-Java%20Swing-5382A1?style=for-the-badge)
![Collection](https://img.shields.io/badge/Games-3%20and%20counting-2EA043?style=for-the-badge)
![Platform](https://img.shields.io/badge/Plays%20on-Windows%20%7C%20Any%20JVM-181717?style=for-the-badge)

```
   ╔══════════════════════════════════════════════════════════╗
   ║   J A V A   G A M E S   C O L L E C T I O N               ║
   ║   ~ a little arcade built out of curiosity ~              ║
   ╚══════════════════════════════════════════════════════════╝
                       ( •_• )🫳   🎲   🔨( •_• )
```

</div>

---

## The Idea

This repo is a personal arcade cabinet made with **Java**. Every game here starts
as an idea, turns into a one-passion-project in Swing, and ends up in two tidy
places: the working source files where all the messy creative stuff happens, and
the ready-to-play **`release/`** shelf for anyone who just wants to play.

The plan is simple and deliberate: **more games are coming in the future.** Each
new game gets its own folder at the root of this collection, with its code on one
side and a finished build on the other. Think of it as a gallery that never quite
closes — new exhibits show up whenever inspiration (and caffeine) strikes.

---

## What's on the Shelf

| Game | What it is | Folder |
|---|---|---|
| 🌌 **Cosmos Scale** | An interactive micro-to-cosmos explorer: dive from yourself down to atoms and back out to the Sun, then roll straight into a live Solar System orrery. | [`CosmosScale/`](CosmosScale/) |
| 🐅 **Bagh Chal** | The classic Nepali asymmetric strategy board game — 4 Tigers vs 20 Goats — with an Alpha-Beta AI, local 2-player mode, and an illustrated how-to-play guide. | [`BaghChal/`](BaghChal/) |
| 🔨 **Whack-a-Mole Deluxe** | A fast, custom-painted arcade whack-a-mole with modes, streaks, bombs, and a cast of Goofy moles. | [`WhackAMoleDeluxe/`](WhackAMoleDeluxe/) |

Each game folder has its own `README.md` with controls, features, and build steps,
so pick one and jump straight in.

---

## What It Uses

Nothing fancy, on purpose. Everything here is built with:

- **Java 11+** — no external libraries, no build tools to install, just `javac` and `jar`
- **Java Swing + Java2D** — custom-painted scenes, animations, and UI from scratch
- **Local assets** — hand-made PNG art and WAV audio (or synthesized sound) living right inside each game's `resources/`
- **`javax.sound.sampled`** — sound effects and ambient loops without any audio dependencies
- **`jpackage`** — Windows `.exe` builds with a bundled Java runtime, so players don't need Java installed

Every game ships in two forms: a portable `.jar` for anyone with Java, and a
ready-to-run Windows app image in `release/` for everyone else.

---

## Repository Layout

```
JavaGAmesCollection/
├── README.md                      ← you are here
├── CosmosScale/                   ← one folder per game
├── BaghChal/
└── WhackAMoleDeluxe/
```

And inside a typical game folder:

```
<Game>/
├── src/                           ← Java source, split into packages
├── resources/                     ← images, sounds, fonts
├── build_and_run.bat / .sh         ← one-command compile + launch
├── manifest.txt                   ← JAR entry point
├── README.md                      ← game-specific guide
├── .gitignore                     ← ignores build output
└── release/                       ← ready for players
    ├── <Game>.jar                 ← portable JAR (Java 11+)
    ├── READ-ME-FIRST.txt          ← player guide (where present)
    └── <Game>/                    ← Windows .exe + bundled runtime
        ├── <Game>.exe
        └── app/ · runtime/
```

**The rule for every future game:** one top-level folder named after the game,
with the source on one side and a tidy `release/` shelf on the other. Clean,
predictable, and easy to browse. (`WhackAMoleDeluxe/` is the older layout with a
`dev/` folder — kept as-is for history.)

---

## Quick Start

### ⬇️ Download an installer (easiest)

Every game has a one-click Windows installer on the
**[Releases page](https://github.com/TangsangR/JavaGAmesCollection/releases/latest)** —
each setup bundles its own Java runtime, so nothing else needs installing.

| Game | Installer |
|---|---|
| 🐯 Bagh Chal | [`BaghChal-Setup.exe`](https://github.com/TangsangR/JavaGAmesCollection/releases/latest/download/BaghChal-Setup.exe) |
| 🔨 Whack-a-Mole Deluxe | [`WhackAMoleDeluxe-Setup.exe`](https://github.com/TangsangR/JavaGAmesCollection/releases/latest/download/WhackAMoleDeluxe-Setup.exe) |
| 🌌 Cosmos Scale | [`CosmosScale-Setup.exe`](https://github.com/TangsangR/JavaGAmesCollection/releases/latest/download/CosmosScale-Setup.exe) |

> These builds are unsigned, so Windows SmartScreen may warn on first run:
> **More info → Run anyway**.

### 🎮 Or run it straight from the repo

**Just want to play?** Open the game's `release/` folder:

- Double-click the `.exe` inside the app subfolder — **no Java needed**, the
  runtime is bundled right there (keep the folder together), or
- run `java -jar <Game>.jar` if you already have Java 11+ installed.

> First time on Windows? SmartScreen may warn about an unsigned app:
> **More info → Run anyway**.

**Want to tinker?** Grab JDK 11+ and run `build_and_run.bat` on Windows or
`./build_and_run.sh` on macOS/Linux inside any game folder. It compiles the
source, copies the resources, and launches the game in one go.

---

## Still Cooking 🍳

This collection is a work in progress by design. Future slots on the shelf might
hold:

- More arcade classics, puzzle bites, board games, and tiny experiments — all in Java
- A shared launcher / hub so you can pick a game from one menu
- Better cross-platform builds and little quality-of-life touches across games

No promises on dates — only that the collection will keep growing.

---

<div align="center">

*Built with Java, stubbornness, and way too many late-night ideas.*  
**More games on the way. Pull up a chair.** 🎮

</div>
