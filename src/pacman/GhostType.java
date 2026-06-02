package pacman;

import java.awt.Color;

/** Per-ghost identity: colour, scatter corner, pen start and exit order. */
public enum GhostType {
    //         colour          scatterCol scatterRow  dotLimit
    BLINKY(Const.BLINKY,  25, 0,   0),
    PINKY (Const.PINKY,    2, 0,   Const.PINKY_DOT_LIMIT),
    INKY  (Const.INKY,    27, 31,  Const.INKY_DOT_LIMIT),
    CLYDE (Const.CLYDE,    0, 31,  Const.CLYDE_DOT_LIMIT);

    public final Color color;
    public final int scatterCol;
    public final int scatterRow;
    public final int dotLimit;

    GhostType(Color color, int scatterCol, int scatterRow, int dotLimit) {
        this.color = color;
        this.scatterCol = scatterCol;
        this.scatterRow = scatterRow;
        this.dotLimit = dotLimit;
    }
}
