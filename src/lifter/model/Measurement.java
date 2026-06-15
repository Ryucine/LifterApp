package lifter.model;

import java.time.LocalDate;

public class Measurement {
    private LocalDate date;
    private double weight;
    private double bodyFatMass;
    private double muscleMass;

    public Measurement(LocalDate date, double weight, double bodyFatMass, double muscleMass) {
        this.date = date;
        this.weight = weight;
        this.bodyFatMass = bodyFatMass;
        this.muscleMass = muscleMass;
    }

    public LocalDate getDate() { return date; }
    public double getWeight() { return weight; }
    public double getBodyFatMass() { return bodyFatMass; }
    public double getMuscleMass() { return muscleMass; }

    public double getBodyFatPercent() {
        return weight > 0 ? bodyFatMass / weight * 100.0 : 0;
    }
}
