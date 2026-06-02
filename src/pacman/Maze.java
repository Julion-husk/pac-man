package pacman;

/**
 * The level-1 maze: walls, pellets, the ghost house and the warp tunnel.
 *
 * The layout below is a faithful reconstruction of the classic single-screen
 * Pac-Man maze (28x31). It is verified at construction to contain exactly
 * 240 dots and 4 energizers (244 pellets total), matching the original.
 *
 * Legend:
 *   '#' wall      '.' dot        'o' energizer
 *   ' ' open path with no pellet '-' ghost-house door (ghosts only)
 */
public class Maze {

    private static final String[] LAYOUT = {
        "############################", // 0
        "#............##............#", // 1
        "#.####.#####.##.#####.####.#", // 2
        "#o####.#####.##.#####.####o#", // 3
        "#.####.#####.##.#####.####.#", // 4
        "#..........................#", // 5
        "#.####.##.########.##.####.#", // 6
        "#.####.##.########.##.####.#", // 7
        "#......##....##....##......#", // 8
        "######.##### ## #####.######", // 9
        "######.##### ## #####.######", // 10
        "######.##          ##.######", // 11
        "######.## ###--### ##.######", // 12
        "######.## #      # ##.######", // 13
        "       ## #      # ##       ", // 14  <- warp tunnel row
        "######.## #      # ##.######", // 15
        "######.## ######## ##.######", // 16
        "######.##          ##.######", // 17
        "######.## ######## ##.######", // 18
        "######.## ######## ##.######", // 19
        "#............##............#", // 20
        "#.####.#####.##.#####.####.#", // 21
        "#.####.#####.##.#####.####.#", // 22
        "#o..##................##..o#", // 23
        "###.##.##.########.##.##.###", // 24
        "###.##.##.########.##.##.###", // 25
        "#......##....##....##......#", // 26
        "#.##########.##.##########.#", // 27
        "#.##########.##.##########.#", // 28
        "#..........................#", // 29
        "############################"  // 30
    };

    private final char[][] grid = new char[Const.ROWS][Const.COLS];
    private final boolean[][] dot = new boolean[Const.ROWS][Const.COLS];
    private final boolean[][] energizer = new boolean[Const.ROWS][Const.COLS];
    private final int[][] doorDist = new int[Const.ROWS][Const.COLS];
    private int pelletsRemaining;
    private int dotsEaten;

    public Maze() {
        reset();
        verify();
        buildDoorDistance();
    }

    /** Restore all pellets (used at level (re)start). */
    public final void reset() {
        pelletsRemaining = 0;
        dotsEaten = 0;
        for (int r = 0; r < Const.ROWS; r++) {
            String row = LAYOUT[r];
            for (int c = 0; c < Const.COLS; c++) {
                char ch = row.charAt(c);
                grid[r][c] = ch;
                dot[r][c] = (ch == '.');
                energizer[r][c] = (ch == 'o');
                if (dot[r][c] || energizer[r][c]) pelletsRemaining++;
            }
        }
    }

    private void verify() {
        int dots = 0, energizers = 0;
        for (int r = 0; r < Const.ROWS; r++) {
            if (LAYOUT[r].length() != Const.COLS) {
                throw new IllegalStateException("Row " + r + " has length "
                        + LAYOUT[r].length() + ", expected " + Const.COLS);
            }
            for (int c = 0; c < Const.COLS; c++) {
                char ch = LAYOUT[r].charAt(c);
                if (ch == '.') dots++;
                else if (ch == 'o') energizers++;
            }
        }
        if (LAYOUT.length != Const.ROWS) {
            throw new IllegalStateException("Maze has " + LAYOUT.length + " rows");
        }
        if (dots != 240 || energizers != 4) {
            throw new IllegalStateException(
                    "Maze pellet count wrong: " + dots + " dots, " + energizers + " energizers");
        }
    }

    // ---- Tile queries --------------------------------------------------

    public char tileAt(int col, int row) {
        if (row < 0 || row >= Const.ROWS) return '#';
        if (col < 0 || col >= Const.COLS) {
            // Off the side only exists on the tunnel row (as open warp space).
            return (row == Const.TUNNEL_ROW) ? ' ' : '#';
        }
        return grid[row][col];
    }

    public boolean isWall(int col, int row) {
        return tileAt(col, row) == '#';
    }

    public boolean isDoor(int col, int row) {
        return tileAt(col, row) == '-';
    }

    /** Tiles where ghosts are never allowed to choose the UP direction. */
    public boolean isNoUpTile(int col, int row) {
        return (row == 11 || row == 23) && (col == 12 || col == 15);
    }

    /** The slow tube sections at the far ends of the warp tunnel. */
    public boolean isTunnelSlow(int col, int row) {
        return row == Const.TUNNEL_ROW && (col <= 5 || col >= Const.COLS - 6);
    }

    // ---- Pellets -------------------------------------------------------

    public boolean hasDot(int col, int row) {
        return inBounds(col, row) && dot[row][col];
    }

    public boolean hasEnergizer(int col, int row) {
        return inBounds(col, row) && energizer[row][col];
    }

    /** Eat whatever pellet is on the tile. Returns 0 none / 1 dot / 2 energizer. */
    public int eat(int col, int row) {
        if (!inBounds(col, row)) return 0;
        if (dot[row][col]) {
            dot[row][col] = false;
            pelletsRemaining--;
            dotsEaten++;
            return 1;
        }
        if (energizer[row][col]) {
            energizer[row][col] = false;
            pelletsRemaining--;
            dotsEaten++;
            return 2;
        }
        return 0;
    }

    private boolean inBounds(int col, int row) {
        return col >= 0 && col < Const.COLS && row >= 0 && row < Const.ROWS;
    }

    public int pelletsRemaining() { return pelletsRemaining; }
    public int dotsEaten() { return dotsEaten; }
    public int dotsRemaining() { return pelletsRemaining; }
    public boolean cleared() { return pelletsRemaining == 0; }

    // ---- Eyes pathfinding ----------------------------------------------

    /** Steps from (col,row) back to the tile above the ghost-house door. */
    public int doorDistance(int col, int row) {
        if (!inBounds(col, row)) return Integer.MAX_VALUE;
        return doorDist[row][col];
    }

    /** BFS distance field to (13,11) over walkable tiles, used by eaten eyes. */
    private void buildDoorDistance() {
        for (int[] r : doorDist) java.util.Arrays.fill(r, Integer.MAX_VALUE);
        int startCol = 13, startRow = 11;
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<int[]>();
        doorDist[startRow][startCol] = 0;
        q.add(new int[] { startCol, startRow });
        int[][] deltas = { {0, -1}, {-1, 0}, {0, 1}, {1, 0} };
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int c = cur[0], r = cur[1];
            for (int[] d : deltas) {
                int nc = c + d[0];
                int nr = r + d[1];
                if (nr == Const.TUNNEL_ROW) {            // tunnel wrap
                    if (nc < 0) nc += Const.COLS;
                    else if (nc >= Const.COLS) nc -= Const.COLS;
                }
                if (!inBounds(nc, nr)) continue;
                if (grid[nr][nc] == '#' || grid[nr][nc] == '-') continue;
                if (doorDist[nr][nc] != Integer.MAX_VALUE) continue;
                doorDist[nr][nc] = doorDist[r][c] + 1;
                q.add(new int[] { nc, nr });
            }
        }
    }
}
