package lifter.model;

public class WorkoutSet {
    private double weight;
    private int reps;

    public WorkoutSet(double weight, int reps) {
        this.weight = weight;
        this.reps = reps;
    }

    public double getWeight() { return weight; }
    public int getReps() { return reps; }

    public double volume() { return weight * reps; }
}
