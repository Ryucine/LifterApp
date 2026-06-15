package lifter.model;

import java.util.List;

/** A known exercise and the muscle groups it targets. */
public class Exercise {
    private final String name;
    private final List<String> muscles;
    private boolean assisted; // weight entered is assistance; actual = bodyweight - assist

    public Exercise(String name, String... muscles) {
        this.name = name;
        this.muscles = List.of(muscles);
    }

    /** Marks this as an assisted exercise (e.g. assisted pull-ups). Fluent. */
    public Exercise assisted() {
        this.assisted = true;
        return this;
    }

    public boolean isAssisted() { return assisted; }

    public String getName() { return name; }
    public List<String> getMuscles() { return muscles; }

    /** True if this exercise targets the given muscle group. */
    public boolean targets(String muscle) {
        return muscles.contains(muscle);
    }

    /** Filename-friendly form of the name, e.g. "Barbell Bench Press" ->
     *  "barbell-bench-press". Used to find this exercise's image. */
    public String slug() {
        return slugFor(name);
    }

    /** Same slug rule, for when only the exercise name is known. */
    public static String slugFor(String name) {
        return name.toLowerCase().replace(' ', '-');
    }

    /** Shown in the exercise picker list. */
    @Override
    public String toString() {
        return name + "  —  " + String.join(", ", muscles);
    }
}
