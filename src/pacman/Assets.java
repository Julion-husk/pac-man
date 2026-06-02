package pacman;

import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Optional sprite override loader.
 *
 * Everything renders fine with built-in placeholder shapes. If you drop a PNG
 * into {@code assets/sprites/} (or onto the classpath under {@code /sprites/})
 * matching one of the documented names, it is used automatically instead of
 * the placeholder. See assets/sprites/README.md for the full list.
 */
public class Assets {

    private final String dir;
    private final Map<String, BufferedImage> cache = new HashMap<String, BufferedImage>();
    private final Set<String> missing = new HashSet<String>();

    public Assets() { this("assets/sprites"); }

    public Assets(String dir) { this.dir = dir; }

    /** Returns the image for {@code name} (without extension), or null if none. */
    public BufferedImage get(String name) {
        BufferedImage cached = cache.get(name);
        if (cached != null) return cached;
        if (missing.contains(name)) return null;

        BufferedImage img = null;
        try {
            File f = new File(dir, name + ".png");
            if (f.isFile()) img = ImageIO.read(f);
        } catch (Exception ignored) { /* fall through to placeholder */ }

        if (img == null) {
            try {
                URL u = Assets.class.getResource("/sprites/" + name + ".png");
                if (u != null) img = ImageIO.read(u);
            } catch (Exception ignored) { /* fall through to placeholder */ }
        }

        if (img == null) { missing.add(name); return null; }
        cache.put(name, img);
        return img;
    }

    public boolean has(String name) { return get(name) != null; }
}
