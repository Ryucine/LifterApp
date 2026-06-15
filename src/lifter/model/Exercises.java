package lifter.model;

import java.util.ArrayList;
import java.util.List;

/**
 * EDIT THIS LIST to change what's available: each entry is an exercise name
 * followed by the muscle groups it targets. The filter buttons in the picker
 * are derived automatically from the muscle groups used here (in first-seen
 * order), so adding an exercise with a new muscle group adds a filter for it.
 */
public final class Exercises {
    private Exercises() {}

    public static final List<Exercise> CATALOG = List.of(
            // Push
            new Exercise("Barbell Bench Press", "Chest", "Triceps", "Shoulders"),
            new Exercise("Incline Dumbbell Bench Press", "Chest", "Shoulders"),
            new Exercise("Machine Lateral Raise", "Shoulders"),
            new Exercise("Cable Fly", "Chest"),
            new Exercise("Lying Tricep Extensions", "Triceps"),
            new Exercise("Overhead Press", "Shoulders", "Triceps"),
            new Exercise("Dumbbell Lateral Raise", "Shoulders"),
            new Exercise("Pec Deck Fly", "Chest"),
            new Exercise("Overhead Tricep Extensions", "Triceps"),
            // Pull
            new Exercise("Assisted Pull-Ups", "Back", "Biceps").assisted(),
            new Exercise("Seated Rows", "Back", "Biceps"),
            new Exercise("Lat Pullovers", "Back"),
            new Exercise("Machine Preacher Curls", "Biceps"),
            new Exercise("Hammer Curls", "Biceps"),
            new Exercise("Reverse Pec Deck Flies", "Shoulders"),
            new Exercise("Chest Supported T-Bar Rows", "Back"),
            new Exercise("Cable Rows", "Back", "Biceps"),
            new Exercise("Lat Pulldowns", "Back", "Biceps"),
            new Exercise("Bayesian Cable Curls", "Biceps"),
            new Exercise("Cable Rear Delt Flies", "Shoulders"),
            // Legs
            new Exercise("Barbell Back Squats", "Quads", "Glutes"),
            new Exercise("Romanian Deadlifts", "Hamstrings", "Glutes"),
            new Exercise("Leg Extensions", "Quads"),
            new Exercise("Leg Curls", "Hamstrings"),
            new Exercise("Decline Crunches", "Abs"),
            new Exercise("Deadlifts", "Back", "Hamstrings", "Glutes"),
            new Exercise("Leg Presses", "Quads", "Glutes"),
            new Exercise("Hip Abductions", "Glutes"),
            new Exercise("Hip Adductions", "Glutes"),
            new Exercise("Decline Leg Raises", "Abs")
    );

    /** The catalog exercise with this name, or null if not found. */
    public static Exercise byName(String name) {
        for (Exercise e : CATALOG) {
            if (e.getName().equals(name)) return e;
        }
        return null;
    }

    /** Muscle groups used in the catalog, in first-seen order (for filters). */
    public static List<String> muscleGroups() {
        List<String> groups = new ArrayList<>();
        for (Exercise e : CATALOG) {
            for (String muscle : e.getMuscles()) {
                if (!groups.contains(muscle)) groups.add(muscle);
            }
        }
        return groups;
    }
}
