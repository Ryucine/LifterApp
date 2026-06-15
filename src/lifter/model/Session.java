package lifter.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Session {
    private LocalDate date;
    private String name = "";
    private final List<Lift> lifts = new ArrayList<>();

    public Session(LocalDate date) {
        this.date = date;
    }

    public Session(LocalDate date, String name) {
        this.date = date;
        this.name = name == null ? "" : name;
    }

    public LocalDate getDate() { return date; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    public List<Lift> getLifts() { return lifts; }

    public void addLift(Lift lift) { lifts.add(lift); }

    public int setCount() {
        int count = 0;
        for (Lift l : lifts) count += l.getSets().size();
        return count;
    }

    public double totalVolume() {
        double total = 0;
        for (Lift l : lifts) total += l.totalVolume();
        return total;
    }
}
