package pacman;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Head-less rendering smoke test: paints every frame to an off-screen image
 * for ~60 simulated seconds and fails if any draw call throws. Driving Pac
 * to the left immediately eats an energizer, so frightened/eaten/dying draw
 * paths are all exercised. No window is opened.
 *
 * Run:  java -cp out pacman.RenderSmokeTest
 */
public class RenderSmokeTest {

    public static void main(String[] args) {
        Game game = new Game(99L);
        GamePanel panel = new GamePanel(game, false);
        panel.setSize(Const.WINDOW_W, Const.WINDOW_H);

        BufferedImage img = new BufferedImage(Const.WINDOW_W, Const.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        double dt = 1.0 / 60.0;
        int frames = (int) (60 / dt);
        boolean ok = true;

        try {
            for (int i = 0; i < frames; i++) {
                game.update(dt, Direction.LEFT);
                Graphics2D g2 = img.createGraphics();
                panel.paint(g2);
                g2.dispose();
            }
        } catch (Throwable t) {
            ok = false;
            t.printStackTrace();
        }

        System.out.println(ok
                ? "RENDER SMOKE TEST PASSED (" + frames + " frames painted, no exceptions)"
                : "RENDER SMOKE TEST FAILED");
        System.exit(ok ? 0 : 1);
    }
}
