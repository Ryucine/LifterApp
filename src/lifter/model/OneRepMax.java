package lifter.model;

/**
 * Estimates a one-rep max from a weight and rep count using a fixed
 * reps-to-percentage table (1 rep = 100% of 1RM, 30 reps = 50%).
 *
 * 1RM = weight / (percent / 100). Rep counts above 30 are treated as 30.
 */
public final class OneRepMax {
    private OneRepMax() {}

    // PERCENT[reps] = percentage of 1RM that rep count represents. Index 0 unused.
    private static final int[] PERCENT = {
            0, 100, 97, 94, 92, 89, 86, 83, 81, 78, 75,
            73, 71, 70, 68, 67, 65, 64, 63, 61, 60,
            59, 58, 57, 56, 55, 54, 53, 52, 51, 50
    };

    public static double estimate(double weight, int reps) {
        if (reps <= 0 || weight <= 0) return 0;
        int r = Math.min(reps, PERCENT.length - 1);
        return weight * 100.0 / PERCENT[r];
    }
}
