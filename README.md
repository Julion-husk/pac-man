# Pac-Man (Java)

A from-scratch, single-level Pac-Man in pure Java (Swing). The ghosts use the
real arcade AI — scatter/chase waves, per-ghost targeting, the frightened and
"eyes" states, the ghost-house release order and Cruise Elroy.

The artwork is intentionally **placeholder vector graphics** so you can drop in
your own sprites later (see [`assets/sprites/README.md`](assets/sprites/README.md)).

## Run it

You need a JDK (8 or newer — `javac`/`java` on your PATH) and a desktop.

### In VS Code (pop-up window)
This **works**: the game opens as its own pop-up OS window.

1. Open this folder in VS Code with the **Extension Pack for Java** installed.
2. Open `src/pacman/Main.java` and click **Run** above `main(...)`
   (or press **F5** — a launch config is included).

A separate "Pac-Man" window appears. Click it so it has keyboard focus.

> ⚠️ A window can only appear if VS Code is running on your **local desktop**.
> It will **not** appear in **vscode.dev / github.dev (web)**, or over a
> **remote / SSH / Dev-Container / WSL session without an X server**, because
> those have no display. In that case run it locally, or just verify the logic
> head-less with `java -cp out pacman.SelfTest`.

### From a terminal
```bash
./run.sh        # macOS / Linux
run.bat         # Windows
```
or manually:
```bash
javac -d out src/pacman/*.java
java -cp out pacman.Main
```

## Controls
| Key | Action |
| --- | --- |
| Arrow keys / WASD | Move Pac-Man |
| P | Pause / resume |
| Enter or Space | Restart after game over / level clear |

## Gameplay
- Eat all **240 dots + 4 energizers** to clear the level.
- Energizers turn the ghosts blue for a few seconds — eat them for
  **200 → 400 → 800 → 1600** points.
- A cherry (100 pts) appears below the pen after 70 and 170 dots.
- 3 lives; an extra life at 10,000 points.

## Ghost behaviour (researched from the original)
| Ghost | Chase target | Scatter corner |
| --- | --- | --- |
| **Blinky** (red) | Pac-Man's tile | top-right |
| **Pinky** (pink) | 4 tiles ahead of Pac-Man* | top-left |
| **Inky** (cyan) | Blinky → (2 tiles ahead of Pac)* vector, doubled | bottom-right |
| **Clyde** (orange) | Pac's tile if >8 tiles away, else his corner | bottom-left |

\* The original "facing-up" target overflow bug is reproduced for Pinky and Inky.

Other faithful details: scatter/chase waves (7s/20s…), ghosts reverse on every
mode switch, the four "no-up" tiles, the warp-tunnel slowdown, frightened-mode
random turns with the closing flash, ghost-house dot counters (Pinky 0, Inky 30,
Clyde 60) with a 4-second force timer, and Cruise Elroy speed-ups for Blinky.

## Project layout
```
src/pacman/      all game code (package `pacman`)
  Main.java        window + entry point
  GamePanel.java   rendering + input + game loop
  Game.java        rules engine (modes, scoring, lives, collisions)
  Maze.java        the level-1 maze (verified: exactly 240 dots + 4 energizers)
  Actor.java       grid movement / cornering / tunnel
  PacMan.java      player
  Ghost.java       the four ghost personalities + lifecycle
  ...              Direction, GhostType, GhostState, Const, Assets
  SelfTest.java        head-less logic test (java -cp out pacman.SelfTest)
  RenderSmokeTest.java head-less render test
assets/sprites/  drop your PNGs here to replace the placeholders
```

## Tuning
`src/pacman/Const.java` holds everything: `SCALE` (lower to **2** if the window
is too tall for your screen), speeds, timings and scoring.
