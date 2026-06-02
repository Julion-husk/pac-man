package pacman;

/** The four movement directions (plus NONE), with their tile deltas. */
public enum Direction {
    UP(0, -1),
    LEFT(-1, 0),
    DOWN(0, 1),
    RIGHT(1, 0),
    NONE(0, 0);

    public final int dx;
    public final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public Direction opposite() {
        switch (this) {
            case UP:    return DOWN;
            case DOWN:  return UP;
            case LEFT:  return RIGHT;
            case RIGHT: return LEFT;
            default:    return NONE;
        }
    }

    /**
     * Ghost AI evaluates candidate directions in this fixed order so that ties
     * in distance are broken UP > LEFT > DOWN > RIGHT, exactly like the arcade.
     */
    public static final Direction[] PRIORITY = { UP, LEFT, DOWN, RIGHT };
}
