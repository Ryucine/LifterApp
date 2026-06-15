package lifter.model;

import java.util.ArrayList;
import java.util.List;

public class WorkoutFormat {
    private String name;
    private final List<PlannedLift> lifts = new ArrayList<>();

    public WorkoutFormat(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<PlannedLift> getLifts() { return lifts; }
    public void addLift(PlannedLift lift) { lifts.add(lift); }

    public int totalSets() {
        int total = 0;
        for (PlannedLift l : lifts) total += l.getSets();
        return total;
    }

    @Override
    public String toString() {
        String liftWord = lifts.size() == 1 ? " lift" : " lifts";
        return name + "  —  " + lifts.size() + liftWord + ", " + totalSets() + " sets";
    }
}
