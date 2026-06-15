package lifter.ui;

import lifter.model.Exercise;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads exercise thumbnails from the {@code images/} folder next to the app.
 *
 * Each exercise looks for {@code images/<slug>.png} (or .jpg/.jpeg/.gif), where
 * the slug comes from {@link Exercise#slug()} — e.g. "Barbell Bench Press" uses
 * {@code images/barbell-bench-press.png}. Missing images return {@code null}
 * (no picture shown), so the app works whether or not images are present.
 *
 * Results are cached, so dropping in a new image takes effect on next launch.
 */
public final class ExerciseImages {
    private ExerciseImages() {}

    private static final int DEFAULT_SIZE = 48;
    private static final String DIR = "images";
    private static final String[] EXTENSIONS = {"png", "jpg", "jpeg", "gif"};
    private static final Map<String, ImageIcon> CACHE = new HashMap<>();

    /** Square thumbnail for the exercise, or null if no image file exists. */
    public static ImageIcon thumbnail(Exercise exercise) {
        return bySlug(exercise.slug(), DEFAULT_SIZE);
    }

    public static ImageIcon thumbnail(Exercise exercise, int size) {
        return bySlug(exercise.slug(), size);
    }

    /** Thumbnail by exercise name (for views that only have the name). */
    public static ImageIcon thumbnail(String exerciseName, int size) {
        return bySlug(Exercise.slugFor(exerciseName), size);
    }

    private static ImageIcon bySlug(String slug, int size) {
        String key = slug + "@" + size;
        if (CACHE.containsKey(key)) return CACHE.get(key); // cached value may be null
        ImageIcon icon = load(slug, size);
        CACHE.put(key, icon);
        return icon;
    }

    private static ImageIcon load(String slug, int size) {
        for (String ext : EXTENSIONS) {
            File file = new File(DIR, slug + "." + ext);
            if (!file.isFile()) continue;
            ImageIcon raw = new ImageIcon(file.getAbsolutePath());
            if (raw.getIconWidth() <= 0) continue; // unreadable / not an image
            Image scaled = raw.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        }
        return null;
    }
}
