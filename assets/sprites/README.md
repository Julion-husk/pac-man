# Sprites

The game ships with built-in placeholder vector graphics, so it runs with this
folder empty. To use your own art, drop **PNG** files here with the exact names
below. Each one is picked up automatically the next time you run the game —
no code changes needed. If a file is missing, the placeholder is used instead.

| File | Used for | Notes |
| --- | --- | --- |
| `pacman.png` | Pac-Man | Draw him facing **right**; the game rotates it for up/left/down. |
| `blinky.png` | Red ghost | |
| `pinky.png` | Pink ghost | |
| `inky.png` | Cyan ghost | |
| `clyde.png` | Orange ghost | |
| `frightened.png` | Any ghost while blue/edible | |
| `frightened_end.png` | Frightened ghost during the closing flash | optional; falls back to `frightened` |
| `eyes.png` | A ghost that has been eaten (returning home) | |
| `cherry.png` | The bonus fruit | |

## Size & format
- **Square**, transparent background (e.g. `16×16`, `24×24` or `32×32`).
- Each sprite is drawn into a 2-tile box (about **48×48 px** at the default
  `SCALE = 3`), so any square size is scaled to fit — bigger source art just
  looks crisper.

## Tips
- `pacman.png` is rotated by direction, so a single right-facing frame is enough.
  (The built-in placeholder animates its mouth; a static PNG simply won't.)
- Keep the four ghost bodies the same shape/size for a consistent look.
- Want animation frames or a different naming scheme? `src/pacman/Assets.java`
  is the single place that loads images.
