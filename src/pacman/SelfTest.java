package pacman;

import java.util.Random;

/**
 * Head-less validation of the game model (no window required). Builds the
 * maze, checks invariants, then auto-plays many frames to make sure the whole
 * simulation runs without errors and exercises every mechanic.
 *
 * Run:  java -cp out pacman.SelfTest
 */
public class SelfTest {

    private static int failures = 0;

    public static void main(String[] args) {
        testMaze();
        testDirections();
        testSimulation();

        System.out.println(failures == 0
                ? "\nALL CHECKS PASSED"
                : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "  ok   " : "  FAIL ") + name);
        if (!ok) failures++;
    }

    private static void testMaze() {
        System.out.println("Maze:");
        Maze m = new Maze();
        check("244 pellets (240 dots + 4 energizers)", m.pelletsRemaining() == 244);
        check("door distance at (13,11) is 0", m.doorDistance(13, 11) == 0);
        check("door distance reachable from tunnel", m.doorDistance(0, 14) < Integer.MAX_VALUE);
        check("walls are not walkable", m.doorDistance(0, 0) == Integer.MAX_VALUE);
        check("no-up tiles present", m.isNoUpTile(12, 11) && m.isNoUpTile(15, 23));
        check("tunnel row is open at the edges",
                !m.isWall(0, Const.TUNNEL_ROW) && !m.isWall(27, Const.TUNNEL_ROW));
        check("energizers at the four corners",
                m.hasEnergizer(1, 3) && m.hasEnergizer(26, 3)
                        && m.hasEnergizer(1, 23) && m.hasEnergizer(26, 23));
    }

    private static void testDirections() {
        System.out.println("Directions:");
        check("opposite(UP)=DOWN", Direction.UP.opposite() == Direction.DOWN);
        check("opposite(LEFT)=RIGHT", Direction.LEFT.opposite() == Direction.RIGHT);
        check("priority is UP,LEFT,DOWN,RIGHT",
                Direction.PRIORITY[0] == Direction.UP && Direction.PRIORITY[1] == Direction.LEFT
                        && Direction.PRIORITY[2] == Direction.DOWN && Direction.PRIORITY[3] == Direction.RIGHT);
    }

    private static void testSimulation() {
        System.out.println("Simulation (BFS auto-play, up to 600s):");
        Game game = new Game(12345L);
        double dt = 1.0 / 60.0;
        int steps = (int) (600 / dt);

        int ghostsOutMax = 0;
        boolean frightSeen = false, eatenSeen = false, blinkyElroySeen = false;
        boolean deathSeen = false, fruitSeen = false, clearedSeen = false;
        int minPellets = 244;

        for (int i = 0; i < steps; i++) {
            Direction in = autoInput(game);
            game.update(dt, in);

            int out = 0;
            for (Ghost g : game.ghosts()) {
                GhostState s = g.state();
                if (s == GhostState.NORMAL || s == GhostState.FRIGHTENED) out++;
                if (s == GhostState.FRIGHTENED) frightSeen = true;
                if (s == GhostState.EATEN || s == GhostState.ENTERING) eatenSeen = true;
            }
            ghostsOutMax = Math.max(ghostsOutMax, out);
            if (game.ghosts()[0].elroyStage() > 0) blinkyElroySeen = true;
            if (game.fruitActive()) fruitSeen = true;
            if (game.phase() == Game.Phase.DYING) deathSeen = true;
            if (game.phase() == Game.Phase.LEVEL_CLEARED) clearedSeen = true;
            minPellets = Math.min(minPellets, game.maze().pelletsRemaining());

            // Sanity: actors stay inside the playfield bounds at all times.
            if (badPosition(game.pac())) { check("pac stayed in bounds", false); break; }
            for (Ghost g : game.ghosts()) {
                if (badPosition(g)) { check("ghost stayed in bounds", false); i = steps; break; }
            }
            if (game.phase() == Game.Phase.LEVEL_CLEARED) { clearedSeen = true; break; }
        }

        System.out.println("    score=" + game.score()
                + "  pelletsLeft(min)=" + minPellets
                + "  maxGhostsOut=" + ghostsOutMax
                + "  cleared=" + clearedSeen);
        check("Pac-Man scored points", game.score() > 0);
        check("pellets were eaten", minPellets < 244);
        check("all four ghosts left the house", ghostsOutMax == 4);
        check("frightened mode triggered by an energizer", frightSeen);
        check("a ghost was eaten and returned as eyes", eatenSeen);
        check("fruit appeared", fruitSeen);
        check("Blinky entered Cruise Elroy", blinkyElroySeen);
        check("level was cleared (all 244 pellets eaten)", clearedSeen);
        System.out.println("    (death seen=" + deathSeen + ")");
    }

    private static boolean badPosition(Actor a) {
        return a.x() < -Const.TILE || a.x() > Const.PLAY_W + Const.TILE
                || a.y() < -Const.TILE || a.y() > Const.PLAY_H + Const.TILE;
    }

    /** Heads to the nearest pellet via BFS, routing around dangerous ghosts so
     *  Pac survives long enough to clear the whole board. */
    private static Direction autoInput(Game game) {
        Direction d = bfsToPellet(game, true);     // avoid ghosts if possible
        if (d == Direction.NONE) d = bfsToPellet(game, false); // otherwise just go
        if (d == Direction.NONE) d = anyOpen(game);
        return d;
    }

    private static Direction bfsToPellet(Game game, boolean avoid) {
        Maze m = game.maze();
        int sc = game.pac().tileCol(), sr = game.pac().tileRow();
        if (sr < 0 || sr >= Const.ROWS || sc < 0 || sc >= Const.COLS) return Direction.NONE;

        boolean[] danger = avoid ? dangerMap(game) : new boolean[Const.COLS * Const.ROWS];
        int n = Const.COLS * Const.ROWS;
        int[] parent = new int[n];
        java.util.Arrays.fill(parent, -2);
        int start = sr * Const.COLS + sc;
        parent[start] = -1;
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<int[]>();
        q.add(new int[] { sc, sr });

        int goal = -1;
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int c = cur[0], r = cur[1];
            int idx = r * Const.COLS + c;
            if (idx != start && (m.hasDot(c, r) || m.hasEnergizer(c, r))) { goal = idx; break; }
            for (Direction dd : Direction.PRIORITY) {
                int nc = c + dd.dx, nr = r + dd.dy;
                if (nr == Const.TUNNEL_ROW) {
                    if (nc < 0) nc += Const.COLS; else if (nc >= Const.COLS) nc -= Const.COLS;
                }
                if (nr < 0 || nr >= Const.ROWS || nc < 0 || nc >= Const.COLS) continue;
                if (m.isWall(nc, nr) || m.isDoor(nc, nr)) continue;
                int nidx = nr * Const.COLS + nc;
                if (parent[nidx] != -2) continue;
                if (danger[nidx]) continue;
                parent[nidx] = idx;
                q.add(new int[] { nc, nr });
            }
        }
        if (goal == -1) return Direction.NONE;

        int node = goal;
        while (parent[node] != start && parent[node] >= 0) node = parent[node];
        if (parent[node] != start) return Direction.NONE;
        return dirBetween(sc, sr, node % Const.COLS, node / Const.COLS);
    }

    private static boolean[] dangerMap(Game game) {
        boolean[] danger = new boolean[Const.COLS * Const.ROWS];
        for (Ghost g : game.ghosts()) {
            if (g.state() != GhostState.NORMAL) continue; // frightened = edible, eyes = harmless
            mark(danger, g.tileCol(), g.tileRow());
            for (Direction d : Direction.PRIORITY) mark(danger, g.tileCol() + d.dx, g.tileRow() + d.dy);
        }
        return danger;
    }

    private static void mark(boolean[] danger, int c, int r) {
        if (r == Const.TUNNEL_ROW) {
            if (c < 0) c += Const.COLS; else if (c >= Const.COLS) c -= Const.COLS;
        }
        if (c >= 0 && c < Const.COLS && r >= 0 && r < Const.ROWS) danger[r * Const.COLS + c] = true;
    }

    private static Direction dirBetween(int sc, int sr, int nc, int nr) {
        if (sr == Const.TUNNEL_ROW && Math.abs(nc - sc) > 1) {
            return nc > sc ? Direction.LEFT : Direction.RIGHT; // wrapped through tunnel
        }
        if (nc > sc) return Direction.RIGHT;
        if (nc < sc) return Direction.LEFT;
        if (nr > sr) return Direction.DOWN;
        if (nr < sr) return Direction.UP;
        return Direction.NONE;
    }

    private static Direction anyOpen(Game game) {
        Maze m = game.maze();
        int c = game.pac().tileCol(), r = game.pac().tileRow();
        Direction rev = game.pac().dir().opposite();
        Direction fallback = Direction.NONE;
        for (Direction d : Direction.PRIORITY) {
            int nc = c + d.dx, nr = r + d.dy;
            if (nr == Const.TUNNEL_ROW) {
                if (nc < 0) nc += Const.COLS; else if (nc >= Const.COLS) nc -= Const.COLS;
            }
            if (m.isWall(nc, nr) || m.isDoor(nc, nr)) continue;
            if (d != rev) return d;
            fallback = d;
        }
        return fallback;
    }
}
