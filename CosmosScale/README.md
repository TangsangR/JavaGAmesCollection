# COSMOS SCALE — Java Desktop Edition

A pure Java (JDK 11+, zero external dependencies) interactive micro-to-cosmos explorer featuring photorealistic transparent PNG planet models, looping ambient cosmic audio & synthesized chimes, a nested Z-axis **Dive Zoom**, and a cinematic **Live Solar System** orrery.

## Requirements
- **JDK 11 or newer** (`java`, `javac`, `jar` in your `PATH`).

## Quick Start

### Windows
Double-click `build_and_run.bat`.

### macOS / Linux
```bash
chmod +x build_and_run.sh
./build_and_run.sh
```

## Included Models & Audio
- **Custom PNG Models (`resources/images/`)**: `app_icon.png`, `earth.png`, `saturn.png`, `jupiter.png`, `sun.png` (blended seamlessly with transparent alpha edges).
- **WAV Audio (`resources/sounds/`)**: `cosmic_drone.wav` (6s looping ambient pad), `ui_tick.wav`, `inspect_open.wav`, `realm_chime.wav`, and `solar_fanfare.wav` (cinematic chord played when entering Live Solar System).

## Key Features
- **Dive Zoom**: Starts on **You (`1.7 m`)** beside your house, clouds, picket fence, Himalayan ridge, and dog. Scroll **IN** to dive into the dog, mouse, ants carrying crumbs in grass, skin & hair, flowing blood cells inside a vein, DNA, water molecules, and hydrogen atom. Scroll **OUT** through house, JWST (`21.2 m` sunshield), airplane, Everest (`8,849 m`), ISS/Hubble, Earth, Moon orbit, and the **Sun (`1,392,000 km`)**.
- **Seamless Cinematic Transition**: Zooming out past the **Sun** automatically switches the top tab to **Live Solar System**, displays **`PRESENTING LIVE SOLAR SYSTEM`** with fanfare audio, and updates the info card to **`SOLAR SYSTEM • 8 Planets • 173 AU`**.
- **Live Solar System**: 8 planets, Earth's Moon, Main Asteroid Belt (`2.0–3.4 AU`) with **Ceres**, **Halley's Comet** and **Hale-Bopp** with dual ion + dust tails, and **Voyager 1 (`173.02 AU`)**.
