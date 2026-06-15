package lifter.model;

import java.util.ArrayList;
import java.util.List;

public class Lift {
    private String exercise;
    private final List<WorkoutSet> sets = new ArrayList<>();

    public Lift(String exercise) {
        this.exercise = exercise;
    }

    public String getExercise() { return exercise; }
    public void setExercise(String exercise) { this.exercise = exercise; }

    public List<WorkoutSet> getSets() { return sets; }
    public void addSet(WorkoutSet set) { sets.add(set); }

    public double totalVolume() {
        double total = 0;
        for (WorkoutSet s : sets) total += s.volume();
        return total;
    }
}
