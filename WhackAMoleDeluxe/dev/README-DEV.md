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
  hide uses ease-in cubic; hammer swing is a sine curve over 10 frames.
- Sound: synthesized PCM sine/noise bursts through `SourceDataLine`
  (`playSeq` / `playNoise`) — no audio assets needed. `soundOn` toggles.
- High scores persist to `%USERPROFILE%\.whackamole_deluxe.properties`
  (key = `MODE.DIFF`), so the exe/jar saves scores no matter where it runs.

## Roadmap ideas
Boss mole with armor, hopping moles, day/night themes, mouse-speed
power swings, upgrade shop between rounds, JSON leaderboard export.
