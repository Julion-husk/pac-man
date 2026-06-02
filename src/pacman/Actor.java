package pacman;

/**
 * Shared movement for Pac-Man and the ghosts.
 *
 * Position is stored as the actor's centre in pixel coordinates of the play
 * area (tile (c,r) centre = (c*TILE + TILE/2, r*TILE + TILE/2)). The actor is
 * always travelling from one tile centre to an adjacent one; when it reaches a
 * centre it makes a decision ({@link #chooseDirection}) and picks the next
 * tile. This reproduces the arcade rule of choosing a direction upon entering
 * each tile, and keeps everything cleanly grid-aligned.
 */
public abstract class Actor {

    protected final Maze maze;

    protected double x, y;          // centre, in play-area pixels
    protected Direction dir = Direction.LEFT;
    protected boolean moving = true;

    // The tile we are currently moving toward (the "next" centre).
    protected int toCol, toRow;
    // The tile we currently occupy / last left from.
    protected int col, row;

    public Actor(Maze maze) {
        this.maze = maze;
    }

    // ---- Placement -----------------------------------------------------

    /** Place at the centre of tile (c,r). */
    public void placeOnTile(int c, int r, Direction d) {
        this.col = c; this.row = r;
        this.toCol = c; this.toRow = r;
        this.x = c * Const.TILE + Const.TILE / 2.0;
        this.y = r * Const.TILE + Const.TILE / 2.0;
        this.dir = d;
        this.moving = true;
    }

    /** Place at an exact pixel centre, heading toward a chosen tile. */
    public void placeAt(double px, double py, Direction d, int toC, int toR) {
        this.x = px; this.y = py;
        this.dir = d;
        this.col = toC - d.dx; this.row = toR - d.dy;
        this.toCol = toC; this.toRow = toR;
        this.moving = true;
    }

    // ---- Geometry helpers ---------------------------------------------

    public int col() { return col; }
    public int row() { return row; }
    public double x() { return x; }
    public double y() { return y; }
    public Direction dir() { return dir; }

    /** Tile the centre currently falls in. */
    public int tileCol() { return (int) Math.floor(x / Const.TILE); }
    public int tileRow() { return (int) Math.floor(y / Const.TILE); }

    protected static double tileCenter(int t) { return t * Const.TILE + Const.TILE / 2.0; }

    // ---- Subclass hooks ------------------------------------------------

    /** Decide the direction to leave the just-entered tile (col,row).
     *  Return NONE to keep the current direction / stop if blocked. */
    protected abstract Direction chooseDirection();

    /** May this actor move onto tile (c,r)? */
    protected abstract boolean canEnter(int c, int r);

    /** Current speed in pixels/second. */
    protected abstract double speedPps();

    /** Called exactly once each time the actor lands on a new tile centre. */
    protected void onEnterTile() {}

    // ---- The movement step ---------------------------------------------

    public void step(double dt) {
        double remaining = speedPps() * dt;
        int guard = 0;
        while (remaining > 1e-9 && guard++ < 16) {
            double tcx = tileCenter(toCol);
            double tcy = tileCenter(toRow);
            double dx = tcx - x;
            double dy = tcy - y;
            double dist = Math.abs(dx) + Math.abs(dy); // axis-aligned: one term is 0

            if (dist <= remaining + 1e-9) {
                // Arrive at the centre of the target tile.
                x = tcx; y = tcy;
                remaining -= dist;
                arrive();
                if (!moving) break;
            } else {
                x += Math.signum(dx) * Math.min(remaining, Math.abs(dx));
                y += Math.signum(dy) * Math.min(remaining, Math.abs(dy));
                remaining = 0;
            }
        }
    }

    private void arrive() {
        col = toCol;
        row = toRow;
        wrapTunnel();
        onEnterTile();

        Direction chosen = chooseDirection();
        if (chosen != Direction.NONE && canEnter(col + chosen.dx, row + chosen.dy)) {
            dir = chosen;
            setTarget(col + dir.dx, row + dir.dy);
        } else if (canEnter(col + dir.dx, row + dir.dy)) {
            setTarget(col + dir.dx, row + dir.dy);   // keep going straight
        } else {
            moving = false;                          // blocked (Pac at a wall)
            toCol = col; toRow = row;
        }
    }

    private void setTarget(int c, int r) {
        toCol = c; toRow = r; moving = true;
    }

    /** Flip direction immediately (mid-tile), swapping the from/target tiles. */
    protected void reverseNow() {
        Direction nd = dir.opposite();
        if (nd == Direction.NONE) return;
        int fc = col, fr = row;
        col = toCol; row = toRow;
        toCol = fc; toRow = fr;
        dir = nd;
        moving = true;
    }

    /** Wrap horizontally through the warp tunnel. */
    private void wrapTunnel() {
        if (row != Const.TUNNEL_ROW) return;
        if (col < 0) {
            col += Const.COLS;
            x += Const.COLS * Const.TILE;
        } else if (col >= Const.COLS) {
            col -= Const.COLS;
            x -= Const.COLS * Const.TILE;
        }
    }

    /** True when sitting (close enough) on a tile centre. */
    public boolean centered() {
        double cx = tileCenter(col);
        double cy = tileCenter(row);
        return Math.abs(x - cx) < 0.5 && Math.abs(y - cy) < 0.5;
    }
}
