package pacman;

import java.awt.Color;

/**
 * Central place for all tunable constants: dimensions, speeds, timings and
 * scoring. Values are taken from the documented behaviour of the original
 * arcade Pac-Man (level 1).
 *
 * Speeds are stored as a fraction of the game's "100%" reference speed, which
 * the arcade hardware defines as ~75.76 pixels/second measured in original
 * 8-pixel tiles. We scale that to the rendered tile size so the relative feel
 * matches the original at any SCALE.
 */
public final class Const {
    private Const() {}

    // ---- Rendering / geometry ------------------------------------------
    /** Render scale. Original tiles are 8px; we draw them SCALE times bigger.
     *  Lower this (e.g. 2) if the window is too tall for your screen. */
    public static final int SCALE = 3;
    public static final int TILE = 8 * SCALE;          // pixels per tile
    public static final int COLS = 28;
    public static final int ROWS = 31;
    public static final int TUNNEL_ROW = 14;

    /** Pixels of empty space above and below the maze for the HUD. */
    public static final int HUD_TOP = 3 * TILE;
    public static final int HUD_BOTTOM = 2 * TILE;

    public static final int PLAY_W = COLS * TILE;
    public static final int PLAY_H = ROWS * TILE;
    public static final int WINDOW_W = PLAY_W;
    public static final int WINDOW_H = HUD_TOP + PLAY_H + HUD_BOTTOM;

    // ---- Speeds (fraction of reference) --------------------------------
    /** Reference 100% speed in pixels/second at the current SCALE. */
    public static final double BASE_PPS = 75.75757 * (TILE / 8.0);

    public static final double PAC_SPEED        = 0.80;
    public static final double PAC_FRIGHT_SPEED = 0.90; // Pac is faster while ghosts are blue
    public static final double GHOST_SPEED        = 0.75;
    public static final double GHOST_FRIGHT_SPEED = 0.50;
    public static final double GHOST_TUNNEL_SPEED = 0.40;
    public static final double GHOST_HOUSE_SPEED  = 0.40; // bobbing / leaving the pen
    public static final double GHOST_EATEN_SPEED  = 1.55; // eyes returning home
    public static final double ELROY1_SPEED = 0.80;
    public static final double ELROY2_SPEED = 0.85;

    public static double pps(double fraction) { return BASE_PPS * fraction; }

    // ---- Mode timing (seconds), level 1 --------------------------------
    /** Alternating scatter/chase durations. A non-positive value = forever. */
    public static final double[] SCATTER_TIMES = { 7, 7, 5, 5 };
    public static final double[] CHASE_TIMES   = { 20, 20, 20, -1 };

    public static final double FRIGHT_TIME = 6.0;
    public static final int    FRIGHT_FLASHES = 5;

    public static final double READY_TIME = 2.2;   // "READY!" before play
    public static final double DEATH_TIME = 1.7;   // death animation length
    public static final double EATEN_PAUSE = 0.55; // freeze while a ghost score shows
    public static final double FORCE_EXIT_TIME = 4.0; // no-dot timer that forces a ghost out

    // ---- Ghost house exit (level 1) ------------------------------------
    public static final int PINKY_DOT_LIMIT = 0;
    public static final int INKY_DOT_LIMIT  = 30;
    public static final int CLYDE_DOT_LIMIT = 60;

    // ---- Cruise Elroy (level 1), dots REMAINING ------------------------
    public static final int ELROY1_DOTS_LEFT = 20;
    public static final int ELROY2_DOTS_LEFT = 10;

    // ---- Fruit (level 1 = cherry) --------------------------------------
    public static final int FRUIT_DOTS_1 = 70;   // dots EATEN to spawn fruit
    public static final int FRUIT_DOTS_2 = 170;
    public static final double FRUIT_TIME = 9.5;
    public static final int FRUIT_POINTS = 100;

    // ---- Scoring -------------------------------------------------------
    public static final int DOT_POINTS = 10;
    public static final int ENERGIZER_POINTS = 50;
    public static final int[] GHOST_POINTS = { 200, 400, 800, 1600 };
    public static final int START_LIVES = 3;
    public static final int EXTRA_LIFE_SCORE = 10000;
    public static final int TOTAL_PELLETS = 244; // 240 dots + 4 energizers

    // ---- Colours (placeholders; real art goes in assets/sprites) -------
    public static final Color WALL      = new Color(33, 33, 222);
    public static final Color DOOR      = new Color(255, 183, 255);
    public static final Color PELLET    = new Color(255, 184, 151);
    public static final Color TEXT      = Color.WHITE;
    public static final Color PACMAN    = new Color(255, 255, 0);
    public static final Color BLINKY    = new Color(255, 0, 0);
    public static final Color PINKY     = new Color(255, 184, 255);
    public static final Color INKY      = new Color(0, 255, 255);
    public static final Color CLYDE     = new Color(255, 184, 82);
    public static final Color FRIGHT    = new Color(36, 36, 255);
    public static final Color FRIGHT_END = new Color(255, 255, 255);
}
