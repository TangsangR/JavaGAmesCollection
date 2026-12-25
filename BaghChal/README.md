# Bagh Chal (बाघचाल) — Java Desktop Game

A pure Java (JDK 11+, zero external dependencies) edition of **Bagh Chal**, the classic asymmetric strategy board game from Nepal. Features custom embossed PNG game piece icons, synthesized WAV sound effects, a responsive animated UI, an Alpha-Beta Minimax AI, local 2-player Pass & Play, and an illustrated **How to Play** guide.

## Requirements
- **Java Development Kit (JDK) 11 or newer** (`java`, `javac`, `jar` available in your `PATH`).
- Zero external libraries or internet access required.

## Quick Start

### Windows
Double-click `build_and_run.bat` (or run it from Command Prompt / PowerShell).

### macOS / Linux
```bash
chmod +x build_and_run.sh
./build_and_run.sh
```

### Manual Build
```bash
mkdir -p out
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -d out @sources.txt
rm sources.txt
cp -r resources/* out/
jar cfm BaghChal.jar manifest.txt -C out .
java -jar BaghChal.jar
```

## Features
- **Authentic Bagh Chal Rules**: Exact 5×5 Alquerque-style board (25 intersections, 56 connecting edges — diagonals only on alternating even-sum nodes), 4 Tigers vs. 20 Goats, Phase 1 (Placement) & Phase 2 (Movement), optional straight-line single jumps, win/trapped checks, and threefold repetition draw detection.
- **3 Game Modes**:
  - **Play as Goats** (vs AI Tigers)
  - **Play as Tigers** (vs AI Goats)
  - **Pass & Play** (2 Players on one device)
- **3 AI Difficulties**: Easy, Medium, and Hard (Alpha-Beta Minimax running asynchronously via `SwingWorker` so the UI never stutters).
- **Smooth 60 / 120 FPS Loop**: Configurable FPS target toggle, hardware-accelerated Java2D hints, cubic ease-out slide animations, parabolic capture jump arc, particle bursts, micro screen-shake, and victory confetti.
- **Custom Art & Audio**: Transparent 256×256 PNG embossed medallions (`tiger_token.png`, `goat_token.png`, `app_icon.png`) and 9 preloaded 16-bit PCM WAV sound effects with live mute and volume controls.
- **Interactive How to Play Guide**: Multi-tab illustrated guide with live mini-board diagrams covering Setup, Diagonals & Phases, Capturing, and Strategy.
- **Move Log & Undo**: Track every move in algebraic board notation (`A1`–`E5`) and undo moves cleanly.

## Project Structure
```
BaghChal/
├── src/baghchal/
│   ├── Main.java                 # Entry point, CardLayout, HiDPI & GL hints
│   ├── game/
│   │   ├── Piece.java            # EMPTY, TIGER, GOAT
│   │   ├── Move.java             # Placement, slide, capture + notation
│   │   ├── GameMode.java         # PVE_GOAT, PVE_TIGER, PVP
│   │   ├── Difficulty.java       # EASY, MEDIUM, HARD
│   │   └── GameState.java        # Exact 5x5 rules engine & repetition check
│   ├── ai/
│   │   └── BaghChalAI.java       # Alpha-Beta Minimax + move ordering
│   ├── audio/
│   │   └── SoundManager.java     # Preloaded javax.sound.sampled.Clip pool
│   └── ui/
│       ├── Theme.java            # Palette, fonts, backdrop & card helpers
│       ├── AssetManager.java     # PNG loader with procedural fallback
│       ├── Particle.java         # VFX particle struct
│       ├── StyledButton.java     # Animated custom Swing buttons
│       ├── MainMenuPanel.java    # Animated menu, mode/difficulty selectors
│       ├── HowToPlayPanel.java   # Tabbed guide with live diagrams
│       ├── BoardPanel.java       # 60+/120 FPS interactive board & animations
│       └── GameScreenPanel.java  # HUD sidebar, move log, victory overlay
├── resources/
│   ├── images/                   # Transparent PNG tokens & app icons
│   └── sounds/                   # 16-bit PCM WAV sound effects
├── manifest.txt
├── build_and_run.sh
└── build_and_run.bat
```

## Note
Because `javac` is not bundled inside this build environment, please run `build_and_run.sh` or `build_and_run.bat` locally with JDK 11+ to compile and launch `BaghChal.jar`.
