package pacman;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Renders the game and drives the main loop. Pure presentation: all rules live
 * in {@link Game}. Sprites are simple vector placeholders unless overridden by
 * images via {@link Assets}.
 */
public class GamePanel extends JPanel {

    private final Game game;
    private final Assets assets = new Assets();
    private Direction input = Direction.NONE;
    private boolean paused = false;
    private double animClock = 0;
    private long lastNano = System.nanoTime();

    private static final int T = Const.TILE;

    public GamePanel() {
        this(new Game(), true);
    }

    public GamePanel(Game game) {
        this(game, true);
    }

    /** @param startLoop false in head-less tests so no timer thread runs. */
    GamePanel(Game game, boolean startLoop) {
        this.game = game;
        setPreferredSize(new java.awt.Dimension(Const.WINDOW_W, Const.WINDOW_H));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { onKey(e.getKeyCode()); }
        });
        if (startLoop) {
            Timer timer = new Timer(1000 / 60, e -> tick());
            timer.start();
        }
    }

    private void onKey(int code) {
        switch (code) {
            case KeyEvent.VK_UP:    case KeyEvent.VK_W: input = Direction.UP; break;
            case KeyEvent.VK_DOWN:  case KeyEvent.VK_S: input = Direction.DOWN; break;
            case KeyEvent.VK_LEFT:  case KeyEvent.VK_A: input = Direction.LEFT; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: input = Direction.RIGHT; break;
            case KeyEvent.VK_P:     paused = !paused; break;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: game.restart(); break;
            default: break;
        }
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = (now - lastNano) / 1_000_000_000.0;
        lastNano = now;
        if (dt > 0.05) dt = 0.05; // avoid huge jumps after a stall
        if (!paused) {
            game.update(dt, input);
            animClock += dt;
        }
        repaint();
    }

    // ====================================================================
    //  Painting
    // ====================================================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.translate(0, Const.HUD_TOP);
        drawMaze(g2);
        drawFruit(g2);
        if (game.phase() != Game.Phase.DYING || true) drawPacman(g2);
        if (game.phase() != Game.Phase.DYING && game.phase() != Game.Phase.LEVEL_CLEARED) {
            for (Ghost ghost : game.ghosts()) drawGhost(g2, ghost);
        }
        drawPopup(g2);
        drawCenterMessages(g2);
        g2.translate(0, -Const.HUD_TOP);

        drawHud(g2);
    }

    // ---- Maze ----------------------------------------------------------

    private void drawMaze(Graphics2D g2) {
        Maze m = game.maze();
        boolean flashOn = game.phase() == Game.Phase.LEVEL_CLEARED
                && ((int) (animClock * 4) % 2 == 0);
        Color wall = flashOn ? Color.WHITE : Const.WALL;

        g2.setColor(wall);
        g2.setStroke(new BasicStroke(Math.max(2f, Const.SCALE * 0.8f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int r = 0; r < Const.ROWS; r++) {
            for (int c = 0; c < Const.COLS; c++) {
                if (!m.isWall(c, r)) continue;
                int x = c * T, y = r * T;
                // Outline only the edges that face an open corridor.
                if (!m.isWall(c, r - 1) && !openAbove(m, c, r)) g2.drawLine(x, y, x + T, y);
                if (!m.isWall(c, r + 1) && !openBelow(m, c, r)) g2.drawLine(x, y + T, x + T, y + T);
                if (!m.isWall(c - 1, r) && !openLeft(m, c, r))  g2.drawLine(x, y, x, y + T);
                if (!m.isWall(c + 1, r) && !openRight(m, c, r)) g2.drawLine(x + T, y, x + T, y + T);
            }
        }

        // Ghost-house door.
        g2.setColor(Const.DOOR);
        g2.setStroke(new BasicStroke(Math.max(3f, Const.SCALE)));
        for (int c = 0; c < Const.COLS; c++) {
            if (m.isDoor(c, 12)) {
                int x = c * T, y = 12 * T;
                g2.drawLine(x, y + T / 2, x + T, y + T / 2);
            }
        }

        // Pellets.
        boolean energizerOn = ((int) (animClock * 5) % 2) == 0;
        g2.setColor(Const.PELLET);
        int dotR = Math.max(2, Const.SCALE);
        for (int r = 0; r < Const.ROWS; r++) {
            for (int c = 0; c < Const.COLS; c++) {
                if (m.hasDot(c, r)) {
                    g2.fillOval(c * T + T / 2 - dotR / 2, r * T + T / 2 - dotR / 2, dotR, dotR);
                } else if (m.hasEnergizer(c, r) && energizerOn) {
                    int er = Math.max(5, Const.SCALE * 3);
                    g2.fillOval(c * T + T / 2 - er / 2, r * T + T / 2 - er / 2, er, er);
                }
            }
        }
    }

    // These keep the door's tile from being outlined like a normal wall.
    private boolean openAbove(Maze m, int c, int r) { return m.isDoor(c, r - 1); }
    private boolean openBelow(Maze m, int c, int r) { return m.isDoor(c, r + 1); }
    private boolean openLeft(Maze m, int c, int r)  { return m.isDoor(c - 1, r); }
    private boolean openRight(Maze m, int c, int r) { return m.isDoor(c + 1, r); }

    // ---- Pac-Man -------------------------------------------------------

    private void drawPacman(Graphics2D g2) {
        PacMan pac = game.pac();
        if (game.phase() == Game.Phase.GAME_OVER) return;
        double cx = pac.x(), cy = pac.y();
        double rad = T * 0.8;

        BufferedImage img = assets.get("pacman");
        if (img != null && game.phase() != Game.Phase.DYING) {
            drawRotated(g2, img, cx, cy, 2 * T, dirAngleDeg(pac.dir()));
            return;
        }

        double mouth; // half-angle of the mouth opening, degrees
        if (game.phase() == Game.Phase.DYING) {
            double progress = 1.0 - game.phaseTimer() / Const.DEATH_TIME;
            mouth = Math.min(180, progress * 180);
        } else if (game.phase() == Game.Phase.READY) {
            mouth = 0;
        } else {
            mouth = (Math.sin(pac.animTimer() * 16) * 0.5 + 0.5) * 40;
        }
        double facing = dirAngleDeg(pac.dir());
        Arc2D.Double wedge = new Arc2D.Double(cx - rad, cy - rad, 2 * rad, 2 * rad,
                facing + mouth, 360 - 2 * mouth, Arc2D.PIE);
        g2.setColor(Const.PACMAN);
        g2.fill(wedge);
    }

    private static double dirAngleDeg(Direction d) {
        switch (d) {
            case RIGHT: return 0;
            case UP:    return 90;
            case LEFT:  return 180;
            case DOWN:  return 270;
            default:    return 0;
        }
    }

    // ---- Ghosts --------------------------------------------------------

    private void drawGhost(Graphics2D g2, Ghost ghost) {
        double cx = ghost.x(), cy = ghost.y();
        boolean eaten = ghost.isEaten();
        boolean frightened = ghost.isFrightened();

        // Choose an override image if one exists.
        String key = ghost.type.name().toLowerCase();
        BufferedImage img = null;
        if (eaten) img = assets.get("eyes");
        else if (frightened) img = assets.get(frightFlashWhite() ? "frightened_end" : "frightened");
        else img = assets.get(key);
        if (img != null) {
            drawRotated(g2, img, cx, cy, 2 * T, 0);
            return;
        }

        Color body;
        if (frightened) body = frightFlashWhite() ? Const.FRIGHT_END : Const.FRIGHT;
        else body = ghost.type.color;

        if (!eaten) drawGhostBody(g2, cx, cy, body);
        drawGhostFace(g2, cx, cy, ghost, frightened, eaten);
    }

    private boolean frightFlashWhite() {
        return game.frightEnding() && ((int) (game.frightTimer() / 0.22) % 2 == 0);
    }

    private void drawGhostBody(Graphics2D g2, double cx, double cy, Color body) {
        double w = T * 1.5, h = T * 1.55;
        double left = cx - w / 2, top = cy - h / 2;
        g2.setColor(body);
        // Dome.
        g2.fill(new Arc2D.Double(left, top, w, w, 0, 180, Arc2D.PIE));
        // Torso + skirt as one path with a zig-zag bottom.
        GeneralPath p = new GeneralPath();
        double bodyTop = top + w / 2;
        double bottom = top + h;
        double bump = h - w / 2;
        p.moveTo(left, bodyTop);
        p.lineTo(left, bottom);
        int feet = 4;
        for (int i = 0; i < feet; i++) {
            double x0 = left + (w * i) / feet;
            double xm = left + (w * (i + 0.5)) / feet;
            double x1 = left + (w * (i + 1)) / feet;
            p.lineTo(xm, bottom - bump * 0.6);
            p.lineTo(x1, bottom);
        }
        p.lineTo(left + w, bodyTop);
        p.closePath();
        g2.fill(p);
    }

    private void drawGhostFace(Graphics2D g2, double cx, double cy, Ghost ghost,
                               boolean frightened, boolean eaten) {
        double eyeR = T * 0.26;
        double dx = eyeR * 0.45 * ghost.dir().dx;
        double dy = eyeR * 0.45 * ghost.dir().dy;
        double exL = cx - T * 0.32, exR = cx + T * 0.32, ey = cy - T * 0.15;

        if (frightened) {
            // Scared face: little square eyes + a wavy mouth.
            g2.setColor(frightFlashWhite() ? new Color(220, 0, 0) : new Color(255, 200, 180));
            double s = eyeR * 0.7;
            g2.fillRect((int) (exL - s / 2), (int) (ey - s / 2), (int) s, (int) s);
            g2.fillRect((int) (exR - s / 2), (int) (ey - s / 2), (int) s, (int) s);
            g2.setStroke(new BasicStroke(Math.max(1.5f, Const.SCALE * 0.6f)));
            GeneralPath mouth = new GeneralPath();
            double my = cy + T * 0.35, mw = T * 1.0, mx = cx - mw / 2;
            mouth.moveTo(mx, my);
            for (int i = 0; i < 4; i++) {
                mouth.lineTo(mx + mw * (i + 0.5) / 4, my - (i % 2 == 0 ? -1 : 1) * T * 0.12);
                mouth.lineTo(mx + mw * (i + 1.0) / 4, my);
            }
            g2.draw(mouth);
            return;
        }

        // White eye whites.
        g2.setColor(Color.WHITE);
        g2.fillOval((int) (exL - eyeR), (int) (ey - eyeR * 1.1), (int) (2 * eyeR), (int) (2.2 * eyeR));
        g2.fillOval((int) (exR - eyeR), (int) (ey - eyeR * 1.1), (int) (2 * eyeR), (int) (2.2 * eyeR));
        // Pupils, looking toward travel direction.
        g2.setColor(new Color(33, 33, 180));
        double pr = eyeR * 0.6;
        g2.fillOval((int) (exL + dx - pr), (int) (ey + dy - pr), (int) (2 * pr), (int) (2 * pr));
        g2.fillOval((int) (exR + dx - pr), (int) (ey + dy - pr), (int) (2 * pr), (int) (2 * pr));
    }

    // ---- Fruit & popups ------------------------------------------------

    private void drawFruit(Graphics2D g2) {
        if (!game.fruitActive()) return;
        BufferedImage img = assets.get("cherry");
        double cx = game.fruitX(), cy = game.fruitY();
        if (img != null) { drawRotated(g2, img, cx, cy, 2 * T, 0); return; }
        // Placeholder cherry: two red balls + stems.
        g2.setColor(new Color(220, 0, 0));
        double r = T * 0.42;
        g2.fillOval((int) (cx - T * 0.5), (int) (cy - r * 0.2), (int) (2 * r), (int) (2 * r));
        g2.fillOval((int) (cx + T * 0.05), (int) (cy), (int) (2 * r), (int) (2 * r));
        g2.setColor(new Color(0, 170, 0));
        g2.setStroke(new BasicStroke(Math.max(2f, Const.SCALE * 0.7f)));
        g2.drawLine((int) cx, (int) (cy - T * 0.45), (int) (cx - T * 0.25), (int) (cy + T * 0.1));
        g2.drawLine((int) cx, (int) (cy - T * 0.45), (int) (cx + T * 0.35), (int) (cy + T * 0.2));
    }

    private void drawPopup(Graphics2D g2) {
        String text = game.popupText();
        if (text == null) return;
        g2.setColor(new Color(0, 255, 255));
        g2.setFont(new Font("Monospaced", Font.BOLD, Math.max(10, T / 2)));
        int w = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, (int) (game.popupX() - w / 2.0), (int) game.popupY());
    }

    private void drawCenterMessages(Graphics2D g2) {
        String msg = null;
        Color color = Color.YELLOW;
        if (game.phase() == Game.Phase.READY) { msg = "READY!"; }
        else if (game.phase() == Game.Phase.GAME_OVER) { msg = "GAME OVER"; color = Color.RED; }
        else if (game.phase() == Game.Phase.LEVEL_CLEARED) { msg = "LEVEL CLEAR!"; color = Color.WHITE; }
        if (paused) { msg = "PAUSED"; color = Color.WHITE; }
        if (msg == null) return;
        g2.setFont(new Font("Monospaced", Font.BOLD, Math.max(14, T)));
        int w = g2.getFontMetrics().stringWidth(msg);
        g2.setColor(color);
        g2.drawString(msg, (Const.PLAY_W - w) / 2, 20 * T - T / 3);
        if (game.phase() == Game.Phase.GAME_OVER || game.phase() == Game.Phase.LEVEL_CLEARED) {
            String hint = "press ENTER to play again";
            g2.setColor(Color.LIGHT_GRAY);
            g2.setFont(new Font("Monospaced", Font.PLAIN, Math.max(9, T / 2)));
            int hw = g2.getFontMetrics().stringWidth(hint);
            g2.drawString(hint, (Const.PLAY_W - hw) / 2, 22 * T);
        }
    }

    // ---- HUD -----------------------------------------------------------

    private void drawHud(Graphics2D g2) {
        g2.setColor(Const.TEXT);
        g2.setFont(new Font("Monospaced", Font.BOLD, Math.max(12, (int) (T * 0.8))));
        g2.drawString("SCORE", T, (int) (T * 1.1));
        g2.drawString(String.format("%06d", game.score()), T, (int) (T * 2.0));

        String hs = "HIGH " + String.format("%06d", game.highScore());
        int hw = g2.getFontMetrics().stringWidth(hs);
        g2.drawString(hs, Const.WINDOW_W - hw - T, (int) (T * 1.6));

        // Lives, bottom-left (reserve Pac icons).
        int baseY = Const.HUD_TOP + Const.PLAY_H + T / 2;
        for (int i = 0; i < Math.max(0, game.lives() - 1); i++) {
            int x = T + i * (int) (T * 1.6);
            g2.setColor(Const.PACMAN);
            g2.fill(new Arc2D.Double(x, baseY, T * 1.2, T * 1.2, 200, 320, Arc2D.PIE));
        }

        // Fruit collected, bottom-right.
        for (int i = 0; i < game.fruitsSpawned(); i++) {
            int x = Const.WINDOW_W - T * 2 - i * (int) (T * 1.6);
            g2.setColor(new Color(220, 0, 0));
            g2.fillOval(x, baseY + T / 4, (int) (T * 0.7), (int) (T * 0.7));
        }
    }

    // ---- Image helper --------------------------------------------------

    private void drawRotated(Graphics2D g2, BufferedImage img, double cx, double cy,
                             double size, double angleDeg) {
        Graphics2D gg = (Graphics2D) g2.create();
        gg.translate(cx, cy);
        if (angleDeg != 0) gg.rotate(-Math.toRadians(angleDeg));
        gg.drawImage(img, (int) (-size / 2), (int) (-size / 2), (int) size, (int) size, null);
        gg.dispose();
    }
}
