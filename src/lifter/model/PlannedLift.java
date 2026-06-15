package lifter.model;

public class PlannedLift {
    private String exercise;
    private int sets;

    public PlannedLift(String exercise, int sets) {
        this.exercise = exercise;
        this.sets = sets;
    }

    public String getExercise() { return exercise; }
    public void setExercise(String exercise) { this.exercise = exercise; }

    public int getSets() { return sets; }
    public void setSets(int sets) { this.sets = sets; }
}
