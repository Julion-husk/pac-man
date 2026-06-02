package pacman;

import java.awt.GraphicsEnvironment;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Entry point. Opens the game in a pop-up Swing window.
 *
 * This needs a real display (your local desktop). It will not open a window in
 * a head-less / remote-without-X / web-IDE session; in that case it prints an
 * explanation instead of crashing.
 */
public class Main {

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("No display available (head-less environment).");
            System.out.println("Run this on your local machine's desktop. To verify the game");
            System.out.println("logic without a window, run:  java -cp out pacman.SelfTest");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Pac-Man");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            GamePanel panel = new GamePanel(new Game());
            frame.setContentPane(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setResizable(true);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}
