package pacman;

import java.util.Random;

/**
 * The game model and rules engine for level 1. Owns the maze, Pac-Man and the
 * four ghosts and advances them every frame. Knows nothing about rendering or
 * Swing, so it can be driven head-less for testing.
 */
public class Game {

    public enum Phase { READY, PLAYING, DYING, LEVEL_CLEARED, GAME_OVER }

    private final Random rng;
    private Maze maze;
    private PacMan pac;
    private Ghost blinky, pinky, inky, clyde;
    private Ghost[] ghosts;

    private Phase phase = Phase.READY;
    private double phaseTimer;

    // Global scatter/chase wave.
    private boolean scatter = true;
    private int waveIndex = 0;
    private double modeTimer;
    private boolean modeForever = false;

    // Frightened.
    private double frightTimer = 0;
    private boolean frightActive = false;
    private int ghostCombo = 0;

    // House release.
    private double forceExitTimer = 0;
    private boolean useGlobalCounter = false;
    private int globalCounter = 0;

    // Pac eating micro-pause.
    private double pacEatDelay = 0;
    private double eatPauseTimer = 0;

    // Fruit.
    private boolean fruitActive = false;
    private double fruitTimer = 0;
    private int fruitsSpawned = 0;

    // Score popup ("200", "100" ...).
    private String popupText = null;
    private double popupTimer = 0;
    private double popupX, popupY;

    private int score = 0;
    private int highScore = 0;
    private int lives = Const.START_LIVES;
    private boolean extraAwarded = false;

    public Game() { this(System.nanoTime()); }

    public Game(long seed) {
        rng = new Random(seed);
        newGame();
    }

    // ---- Setup ---------------------------------------------------------

    public final void newGame() {
        maze = new Maze();
        pac = new PacMan(maze);
        blinky = new Ghost(maze, this, GhostType.BLINKY, rng);
        pinky  = new Ghost(maze, this, GhostType.PINKY, rng);
        inky   = new Ghost(maze, this, GhostType.INKY, rng);
        clyde  = new Ghost(maze, this, GhostType.CLYDE, rng);
        ghosts = new Ghost[] { blinky, pinky, inky, clyde };

        score = 0;
        lives = Const.START_LIVES;
        extraAwarded = false;
        fruitsSpawned = 0;
        useGlobalCounter = false;
        globalCounter = 0;
        spawnActors();
    }

    /** Position everything for the start of a life and enter READY. */
    private void spawnActors() {
        pac.placeAt(14 * Const.TILE, 23 * Const.TILE + Const.TILE / 2.0, Direction.LEFT, 13, 23);
        pac.requestDirection(Direction.LEFT);
        pac.setDead(false);
        pac.setFrightActive(false);
        for (Ghost g : ghosts) g.reset();

        scatter = true; waveIndex = 0; modeForever = false;
        modeTimer = Const.SCATTER_TIMES[0];
        frightTimer = 0; frightActive = false; ghostCombo = 0;
        forceExitTimer = 0; pacEatDelay = 0; eatPauseTimer = 0;
        fruitActive = false; fruitTimer = 0;
        popupText = null; popupTimer = 0;

        phase = Phase.READY;
        phaseTimer = Const.READY_TIME;
    }

    private void resetAfterDeath() {
        useGlobalCounter = true;
        globalCounter = 0;
        spawnActors();
    }

    // ---- Main update ---------------------------------------------------

    public void update(double dt, Direction input) {
        if (input != Direction.NONE) pac.requestDirection(input);

        switch (phase) {
            case READY:
                phaseTimer -= dt;
                if (phaseTimer <= 0) phase = Phase.PLAYING;
                return;
            case DYING:
                phaseTimer -= dt;
                if (phaseTimer <= 0) {
                    if (lives > 0) resetAfterDeath();
                    else phase = Phase.GAME_OVER;
                }
                return;
            case LEVEL_CLEARED:
                phaseTimer -= dt;
                return;
            case GAME_OVER:
                return;
            default:
                break;
        }

        // PLAYING
        if (popupTimer > 0) popupTimer -= dt;

        if (eatPauseTimer > 0) {       // brief freeze while a ghost score shows
            eatPauseTimer -= dt;
            return;
        }

        updateModeAndFright(dt);

        pac.setFrightActive(frightActive);
        if (pacEatDelay > 0) pacEatDelay -= dt;
        else pac.step(dt);
        consumePellet();

        updateHouse(dt);
        updateElroy();

        for (Ghost g : ghosts) g.step(dt);

        handleCollisions();
        updateFruit(dt);

        if (maze.cleared()) {
            phase = Phase.LEVEL_CLEARED;
            phaseTimer = 4.0;
        }
        if (score > highScore) highScore = score;
    }

    private void updateModeAndFright(double dt) {
        if (frightTimer > 0) {
            frightTimer -= dt;
            if (frightTimer <= 0) {
                frightTimer = 0;
                frightActive = false;
                for (Ghost g : ghosts) g.endFright();
            }
            return; // wave timer is paused while frightened
        }
        if (modeForever) return;
        modeTimer -= dt;
        if (modeTimer <= 0) switchMode();
    }

    private void switchMode() {
        if (scatter) {
            scatter = false;
            double t = Const.CHASE_TIMES[waveIndex];
            if (t <= 0) modeForever = true; else modeTimer = t;
        } else {
            waveIndex++;
            scatter = true;
            modeTimer = Const.SCATTER_TIMES[waveIndex];
        }
        for (Ghost g : ghosts) g.reverseOnModeSwitch();
    }

    private void consumePellet() {
        int c = pac.tileCol();
        int r = pac.tileRow();
        int p = maze.eat(c, r);
        if (p == 0) return;
        if (p == 1) {
            score += Const.DOT_POINTS;
            pacEatDelay = 1.0 / 60.0;
        } else {
            score += Const.ENERGIZER_POINTS;
            pacEatDelay = 3.0 / 60.0;
            startFright();
        }
        onDotEaten();
        checkExtraLife();
        checkFruitSpawn();
    }

    private void startFright() {
        frightTimer = Const.FRIGHT_TIME;
        frightActive = true;
        ghostCombo = 0;
        for (Ghost g : ghosts) g.makeFrightened();
    }

    private void onDotEaten() {
        forceExitTimer = 0;
        if (useGlobalCounter) {
            globalCounter++;
            if (globalCounter == 7) release(pinky);
            else if (globalCounter == 17) release(inky);
            else if (globalCounter == 32) { release(clyde); useGlobalCounter = false; }
        }
    }

    private void updateHouse(double dt) {
        forceExitTimer += dt;
        if (forceExitTimer >= Const.FORCE_EXIT_TIME) {
            Ghost g = firstInHouse();
            if (g != null) g.release();
            forceExitTimer = 0;
        }
        if (!useGlobalCounter) {
            int eaten = maze.dotsEaten();
            release(pinky);                                  // limit 0
            if (eaten >= Const.INKY_DOT_LIMIT) release(inky);
            if (eaten >= Const.CLYDE_DOT_LIMIT) release(clyde);
        }
    }

    private void release(Ghost g) {
        if (g.state() == GhostState.IN_HOUSE) g.release();
    }

    private Ghost firstInHouse() {
        if (pinky.state() == GhostState.IN_HOUSE) return pinky;
        if (inky.state() == GhostState.IN_HOUSE) return inky;
        if (clyde.state() == GhostState.IN_HOUSE) return clyde;
        return null;
    }

    private void updateElroy() {
        int left = maze.pelletsRemaining();
        int stage = 0;
        if (clyde.state() != GhostState.IN_HOUSE) { // Elroy is suppressed until Clyde leaves
            if (left <= Const.ELROY2_DOTS_LEFT) stage = 2;
            else if (left <= Const.ELROY1_DOTS_LEFT) stage = 1;
        }
        blinky.setElroyStage(stage);
    }

    private void handleCollisions() {
        for (Ghost g : ghosts) {
            if (!touching(g)) continue;
            if (g.isFrightened()) {
                eatGhost(g);
            } else if (g.state() == GhostState.NORMAL) {
                pacDies();
                return;
            }
        }
    }

    private boolean touching(Ghost g) {
        if (g.isEaten() || g.state() == GhostState.IN_HOUSE) return false;
        if (pac.tileCol() == g.tileCol() && pac.tileRow() == g.tileRow()) return true;
        double dx = pac.x() - g.x();
        double dy = pac.y() - g.y();
        return dx * dx + dy * dy < (Const.TILE * 0.5) * (Const.TILE * 0.5);
    }

    private void eatGhost(Ghost g) {
        int pts = Const.GHOST_POINTS[Math.min(ghostCombo, Const.GHOST_POINTS.length - 1)];
        score += pts;
        ghostCombo++;
        g.getEaten();
        checkExtraLife();
        popupText = Integer.toString(pts);
        popupX = g.x(); popupY = g.y();
        popupTimer = Const.EATEN_PAUSE;
        eatPauseTimer = Const.EATEN_PAUSE;
    }

    private void pacDies() {
        pac.setDead(true);
        lives--;
        phase = Phase.DYING;
        phaseTimer = Const.DEATH_TIME;
        frightActive = false;
        frightTimer = 0;
    }

    private void checkExtraLife() {
        if (!extraAwarded && score >= Const.EXTRA_LIFE_SCORE) {
            lives++;
            extraAwarded = true;
        }
    }

    private void checkFruitSpawn() {
        int eaten = maze.dotsEaten();
        if (fruitsSpawned == 0 && eaten >= Const.FRUIT_DOTS_1) spawnFruit();
        else if (fruitsSpawned == 1 && eaten >= Const.FRUIT_DOTS_2) spawnFruit();
    }

    private void spawnFruit() {
        fruitsSpawned++;
        fruitActive = true;
        fruitTimer = Const.FRUIT_TIME;
    }

    private void updateFruit(double dt) {
        if (!fruitActive) return;
        fruitTimer -= dt;
        if (fruitTimer <= 0) { fruitActive = false; return; }
        if (pac.tileRow() == 17 && (pac.tileCol() == 13 || pac.tileCol() == 14)) {
            score += Const.FRUIT_POINTS;
            checkExtraLife();
            fruitActive = false;
            popupText = Integer.toString(Const.FRUIT_POINTS);
            popupX = fruitX(); popupY = fruitY();
            popupTimer = 1.6;
        }
    }

    /** Restart after a win or game over. */
    public void restart() {
        if (phase == Phase.GAME_OVER || phase == Phase.LEVEL_CLEARED) newGame();
    }

    // ---- Queries used by ghosts & renderer -----------------------------

    public boolean isChase() { return !scatter; }
    public boolean frightActive() { return frightActive; }
    public double frightTimer() { return frightTimer; }
    /** True during the closing flash of frightened mode. */
    public boolean frightEnding() { return frightActive && frightTimer <= 2.0; }

    public int pacCol() { return pac.tileCol(); }
    public int pacRow() { return pac.tileRow(); }
    public Direction pacDir() { return pac.dir(); }
    public int blinkyCol() { return blinky.tileCol(); }
    public int blinkyRow() { return blinky.tileRow(); }

    public Maze maze() { return maze; }
    public PacMan pac() { return pac; }
    public Ghost[] ghosts() { return ghosts; }
    public Phase phase() { return phase; }
    public double phaseTimer() { return phaseTimer; }
    public int score() { return score; }
    public int highScore() { return highScore; }
    public int lives() { return lives; }

    public boolean fruitActive() { return fruitActive; }
    public double fruitX() { return 14 * Const.TILE; }
    public double fruitY() { return 17 * Const.TILE + Const.TILE / 2.0; }
    public int fruitsSpawned() { return fruitsSpawned; }

    public String popupText() { return popupTimer > 0 ? popupText : null; }
    public double popupX() { return popupX; }
    public double popupY() { return popupY; }
}
