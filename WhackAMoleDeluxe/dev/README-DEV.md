# Whack-a-Mole Deluxe — dev notes

## Layout
- `src/WhackAMoleDeluxe.java` — the entire game (single file, Java Swing).
  `_old_v1/` holds the first prototype for reference.
- `tools/IconGen.java` — dev tool that generates `icon/icon.ico`
  (PNG-compressed 256px ICO) for the native launcher.
- `build-and-package.bat` — one-click rebuild of everything:
  compile -> icon -> jar -> native app image.
- `out/`, `out_tools/`, `dist/` — build intermediates (safe to delete).

## Rebuilding
Run `build-and-package.bat` (needs a JDK 17+ on PATH; made with JDK 27).
Outputs land in `../release/`:
- `whackamole-deluxe.jar` — portable, runs with `java -jar`
- `Whack-a-Mole Deluxe/` — end-user folder with
  `Whack-a-Mole Deluxe.exe` (bundles a trimmed JRE via
  `jpackage --add-modules java.base,java.desktop`, so players
  need no Java installed)

## Design notes
- All UI is custom-painted inside `GamePanel`; screens are a simple
  state machine: `Screen { MENU, SETUP, HELP, GAME, GAMEOVER }`.
  Buttons are hit-tested rectangles (`MenuButton`) with animated hover.
- Main loop: `animTimer` at 16 ms (~60 fps). Mole pop uses ease-out-back,
  hide uses ease-in cubic; moles also breathe/bob/sway and squash on impact.
- Streaks: a 4-second window (`STREAK_WINDOW = 240` ticks) refreshed on every
  hit; escapes don't break it, only a whiff or timeout does. Multipliers scale
  x2 at 5, x3 at 10 (+Frenzy), x4 at 15, x5 at 20, x6 at 25; 5+ is ULTRA STREAK.
- Hammer: 12-tick wind-up → fast strike → cubic rebound; head lands on cursor
  with motion streaks, impact ring and squash.
- Rendering: everything is drawn in a logical 840x730 canvas that is uniformly
  scaled and letterboxed into the real panel; mouse input is mapped back to
  logical coordinates, so any window size/fullscreen stays aligned.
- Sound: synthesized PCM sine/noise bursts through `SourceDataLine`
  (`playSeq` / `playNoise`) — no audio assets needed. `soundOn` is the master
  mute; `sfxVolume` and `musicVolume` are independent (Audio panel UI).
- Music: three procedurally synthesized looping OSTs (`musicChill`,
  `musicSurvival`, `musicZen`) selected per mode by `updateMusic()`. Music gain
  is adjusted live through the line's `MASTER_GAIN` control.
- High scores persist to `%USERPROFILE%\.whackamole_deluxe.properties`
  (key = `MODE.DIFF`), so the exe/jar saves scores no matter where it runs.
- Installer: built with Inno Setup (`ISCC.exe`) from a temporary `.iss` script
  that packages `release/Whack-a-Mole Deluxe` into
  `../installers/WhackAMoleDeluxe-Setup.exe`.

## Roadmap ideas
Boss mole with armor, hopping moles, day/night themes, mouse-speed
power swings, upgrade shop between rounds, JSON leaderboard export.
