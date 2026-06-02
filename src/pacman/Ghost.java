package pacman;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A ghost. Implements the four arcade personalities, the scatter/chase/
 * frightened/eaten lifecycle, the ghost-house exit animation and the exact
 * tile-by-tile targeting rules described in the Pac-Man Dossier.
 */
public class Ghost extends Actor {

    // Pen geometry (pixels).
    private static final double DOOR_X = 14 * Const.TILE;                    // between cols 13/14
    private static final double ABOVE_DOOR_Y = 11 * Const.TILE + Const.TILE / 2.0;
    private static final double HOME_Y = 14 * Const.TILE + Const.TILE / 2.0;

    public final GhostType type;
    private final Game game;
    private final Random rng;

    private GhostState state = GhostState.IN_HOUSE;
    private final double homeX;
    private double bobTimer;
    private int elroyStage = 0; // Blinky only: 0 none, 1, 2

    public Ghost(Maze maze, Game game, GhostType type, Random rng) {
        super(maze);
        this.game = game;
        this.type = type;
        this.rng = rng;
        switch (type) {
            case INKY:  homeX = 12 * Const.TILE; break; // col 11.5
            case CLYDE: homeX = 16 * Const.TILE; break; // col 15.5
            default:    homeX = DOOR_X;           break; // Pinky / Blinky
        }
    }

    // ---- Reset at (re)start --------------------------------------------

    public void reset() {
        elroyStage = 0;
        bobTimer = 0;
        if (type == GhostType.BLINKY) {
            // Starts already outside, on top of the door, heading left.
            state = GhostState.NORMAL;
            placeAt(DOOR_X, ABOVE_DOOR_Y, Direction.LEFT, 13, 11);
        } else {
            state = GhostState.IN_HOUSE;
            x = homeX;
            y = HOME_Y;
            dir = (type == GhostType.PINKY) ? Direction.DOWN : Direction.UP;
            col = (int) Math.floor(x / Const.TILE);
            row = 14;
            toCol = col; toRow = row;
        }
    }

    public GhostState state() { return state; }
    public boolean isFrightened() { return state == GhostState.FRIGHTENED; }
    public boolean isEaten() { return state == GhostState.EATEN || state == GhostState.ENTERING; }
    public boolean isThreat() {
        return state == GhostState.NORMAL || state == GhostState.LEAVING || state == GhostState.FRIGHTENED;
    }
    public void setElroyStage(int s) { elroyStage = s; }
    public int elroyStage() { return elroyStage; }

    // ---- External events (from Game) -----------------------------------

    /** Release from the pen. */
    public void release() {
        if (state == GhostState.IN_HOUSE) state = GhostState.LEAVING;
    }

    public void makeFrightened() {
        if (state == GhostState.NORMAL) {
            reverseNow();
            state = GhostState.FRIGHTENED;
        }
    }

    public void endFright() {
        if (state == GhostState.FRIGHTENED) state = GhostState.NORMAL;
    }

    /** Reverse on a scatter<->chase switch (only ghosts out in the maze). */
    public void reverseOnModeSwitch() {
        if (state == GhostState.NORMAL || state == GhostState.FRIGHTENED) reverseNow();
    }

    public void getEaten() {
        state = GhostState.EATEN;
    }

    // ---- Per-frame update ----------------------------------------------

    @Override
    public void step(double dt) {
        switch (state) {
            case IN_HOUSE: bob(dt); break;
            case LEAVING:  leave(dt); break;
            case ENTERING: enter(dt); break;
            default:
                super.step(dt);
                if (state == GhostState.EATEN && row == 11 && (col == 13 || col == 14)) {
                    state = GhostState.ENTERING;
                }
        }
    }

    private void bob(double dt) {
        bobTimer += dt;
        x = homeX;
        y = HOME_Y + Math.sin(bobTimer * 5.5) * (Const.TILE * 0.28);
        col = (int) Math.floor(x / Const.TILE);
        row = 14;
    }

    private void leave(double dt) {
        double s = Const.pps(Const.GHOST_HOUSE_SPEED) * dt;
        if (Math.abs(x - DOOR_X) > 0.5) {
            x = approach(x, DOOR_X, s);
            y = approach(y, HOME_Y, s);
        } else {
            x = DOOR_X;
            if (y > ABOVE_DOOR_Y + 0.5) {
                y = approach(y, ABOVE_DOOR_Y, s);
            } else {
                // Emerge into the corridor and hand over to the maze AI.
                state = game.frightActive() ? GhostState.FRIGHTENED : GhostState.NORMAL;
                placeAt(DOOR_X, ABOVE_DOOR_Y, Direction.LEFT, 13, 11);
                if (state == GhostState.FRIGHTENED) dir = Direction.LEFT;
            }
        }
        col = (int) Math.floor(x / Const.TILE);
        row = (int) Math.floor(y / Const.TILE);
    }

    private void enter(double dt) {
        double s = Const.pps(Const.GHOST_HOUSE_SPEED * 1.6) * dt; // eyes dip in a little quicker
        if (y < HOME_Y - 0.5) {
            if (Math.abs(x - DOOR_X) > 0.5 && y <= ABOVE_DOOR_Y + 0.5) {
                x = approach(x, DOOR_X, s);
            } else {
                x = DOOR_X;
                y = approach(y, HOME_Y, s);
            }
        } else {
            // Regenerated: walk back out.
            x = DOOR_X; y = HOME_Y;
            state = GhostState.LEAVING;
        }
        col = (int) Math.floor(x / Const.TILE);
        row = 14;
    }

    private static double approach(double a, double b, double maxStep) {
        if (Math.abs(b - a) <= maxStep) return b;
        return a + Math.signum(b - a) * maxStep;
    }

    // ---- Movement decisions (tile-stepper hooks) -----------------------

    @Override
    protected Direction chooseDirection() {
        if (state == GhostState.FRIGHTENED) return randomTurn();
        if (state == GhostState.EATEN)      return towardDoor();
        // NORMAL: greedy step toward the personality's target tile.
        int[] t = targetTile();
        return bestToward(t[0], t[1], true);
    }

    @Override
    protected boolean canEnter(int c, int r) {
        if (state == GhostState.ENTERING) return false; // freeze stepper; enter() drives us
        if (maze.isWall(c, r)) return false;
        if (maze.isDoor(c, r)) return false; // door is only used by the pen animations
        return true;
    }

    @Override
    protected double speedPps() {
        if (state == GhostState.EATEN) return Const.pps(Const.GHOST_EATEN_SPEED);
        boolean slow = maze.isTunnelSlow(col, row);
        if (state == GhostState.FRIGHTENED) {
            return Const.pps(slow ? Math.min(Const.GHOST_TUNNEL_SPEED, Const.GHOST_FRIGHT_SPEED)
                                  : Const.GHOST_FRIGHT_SPEED);
        }
        double base = Const.GHOST_SPEED;
        if (type == GhostType.BLINKY && elroyStage > 0) {
            base = (elroyStage == 2) ? Const.ELROY2_SPEED : Const.ELROY1_SPEED;
        }
        if (slow) base = Math.min(base, Const.GHOST_TUNNEL_SPEED);
        return Const.pps(base);
    }

    // ---- Targeting -----------------------------------------------------

    /** The tile this ghost currently steers toward. */
    public int[] targetTile() {
        boolean chasing = game.isChase() || (type == GhostType.BLINKY && elroyStage > 0);
        if (!chasing) return new int[] { type.scatterCol, type.scatterRow };
        return chaseTarget();
    }

    private int[] chaseTarget() {
        int pc = game.pacCol();
        int pr = game.pacRow();
        Direction pd = game.pacDir();
        switch (type) {
            case BLINKY:
                return new int[] { pc, pr };
            case PINKY: {
                int[] a = ahead(pc, pr, pd, 4);
                return a;
            }
            case INKY: {
                int[] a = ahead(pc, pr, pd, 2);
                int bx = game.blinkyCol(), by = game.blinkyRow();
                return new int[] { 2 * a[0] - bx, 2 * a[1] - by };
            }
            case CLYDE:
            default: {
                int dc = col - pc, dr = row - pr;
                if (dc * dc + dr * dr > 64) return new int[] { pc, pr }; // >8 tiles: chase
                return new int[] { type.scatterCol, type.scatterRow };   // close: retreat
            }
        }
    }

    /** Tile n ahead of Pac-Man, reproducing the original "up" overflow bug
     *  (facing up also shifts the target n tiles to the left). */
    private static int[] ahead(int pc, int pr, Direction pd, int n) {
        int c = pc + pd.dx * n;
        int r = pr + pd.dy * n;
        if (pd == Direction.UP) c -= n;
        return new int[] { c, r };
    }

    private Direction bestToward(int tc, int tr, boolean respectNoUp) {
        Direction best = Direction.NONE;
        double bestDist = Double.MAX_VALUE;
        for (Direction d : Direction.PRIORITY) {
            if (d == dir.opposite()) continue;
            int nc = col + d.dx, nr = row + d.dy;
            if (!canEnter(nc, nr)) continue;
            if (d == Direction.UP && respectNoUp && maze.isNoUpTile(col, row)) continue;
            double dist = (nc - tc) * (double) (nc - tc) + (nr - tr) * (double) (nr - tr);
            if (dist < bestDist) { bestDist = dist; best = d; }
        }
        return (best == Direction.NONE) ? dir.opposite() : best; // dead-end safety
    }

    private Direction randomTurn() {
        List<Direction> options = new ArrayList<Direction>(4);
        for (Direction d : Direction.PRIORITY) {
            if (d == dir.opposite()) continue;
            int nc = col + d.dx, nr = row + d.dy;
            if (!canEnter(nc, nr)) continue;
            if (d == Direction.UP && maze.isNoUpTile(col, row)) continue;
            options.add(d);
        }
        if (options.isEmpty()) return dir.opposite();
        return options.get(rng.nextInt(options.size()));
    }

    /** Eyes head home using a precomputed shortest-path field (robust return). */
    private Direction towardDoor() {
        Direction best = Direction.NONE;
        int bestDist = Integer.MAX_VALUE;
        for (Direction d : Direction.PRIORITY) {
            int nc = col + d.dx, nr = row + d.dy;
            // honour the tunnel wrap when probing neighbours
            if (nr == Const.TUNNEL_ROW) {
                if (nc < 0) nc += Const.COLS;
                else if (nc >= Const.COLS) nc -= Const.COLS;
            }
            if (maze.isWall(nc, nr) || maze.isDoor(nc, nr)) continue;
            int dist = maze.doorDistance(nc, nr);
            // Prefer not to reverse, but allow it if it is strictly better.
            if (d == dir.opposite()) dist += 1;
            if (dist < bestDist) { bestDist = dist; best = d; }
        }
        return (best == Direction.NONE) ? dir.opposite() : best;
    }
}
