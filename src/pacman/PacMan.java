package pacman;

/** The player. Buffers the most recently requested turn and applies it as soon
 *  as the perpendicular path opens up (classic input "pre-turn"). */
public class PacMan extends Actor {

    private Direction wanted = Direction.LEFT;
    private boolean frightActive = false; // ghosts blue -> Pac moves at the faster rate
    private double animTimer = 0;
    private boolean dead = false;

    public PacMan(Maze maze) {
        super(maze);
    }

    public void requestDirection(Direction d) {
        if (d != Direction.NONE) wanted = d;
    }

    public void setFrightActive(boolean f) { frightActive = f; }
    public void setDead(boolean d) { this.dead = d; }
    public boolean isDead() { return dead; }
    public double animTimer() { return animTimer; }
    public Direction wanted() { return wanted; }

    @Override
    public void step(double dt) {
        // Reversing is allowed instantly, mid-tile, like the arcade.
        if (moving && wanted == dir.opposite()) reverseNow();
        super.step(dt);
        if (moving) animTimer += dt;
        // If stopped at a wall, keep trying to start in the wanted direction.
        if (!moving && canEnter(col + wanted.dx, row + wanted.dy)) {
            dir = wanted;
            placeOnTile(col, row, dir);
            toCol = col + dir.dx;
            toRow = row + dir.dy;
        }
    }

    @Override
    protected Direction chooseDirection() {
        // Prefer the buffered turn the instant it becomes possible.
        if (wanted != Direction.NONE && wanted != dir
                && canEnter(col + wanted.dx, row + wanted.dy)) {
            return wanted;
        }
        return Direction.NONE; // keep current heading (handled by Actor)
    }

    @Override
    protected boolean canEnter(int c, int r) {
        // Pac-Man may never pass the ghost-house door or a wall.
        return !maze.isWall(c, r) && !maze.isDoor(c, r);
    }

    @Override
    protected double speedPps() {
        return Const.pps(frightActive ? Const.PAC_FRIGHT_SPEED : Const.PAC_SPEED);
    }
}
