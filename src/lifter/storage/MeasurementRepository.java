package lifter.storage;

import lifter.model.Measurement;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads and saves InBody measurements to a JSON file: an array of
 * {date, weight, bodyFat, muscleMass}.
 */
public class MeasurementRepository {
    private final Path file;

    public MeasurementRepository(Path file) {
        this.file = file;
    }

    @SuppressWarnings("unchecked")
    public List<Measurement> load() throws IOException {
        List<Measurement> measurements = new ArrayList<>();
        if (!Files.exists(file)) return measurements;

        String content = Files.readString(file);
        if (content.isBlank()) return measurements;

        List<Object> array = (List<Object>) Json.parse(content);
        for (Object obj : array) {
            Map<String, Object> m = (Map<String, Object>) obj;
            measurements.add(new Measurement(
                    LocalDate.parse((String) m.get("date")),
                    num(m.get("weight")),
                    num(m.get("bodyFatMass")),
                    num(m.get("muscleMass"))
            ));
        }
        return measurements;
    }

    public void save(List<Measurement> measurements) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < measurements.size(); i++) {
            Measurement m = measurements.get(i);
            sb.append("  {\"date\": \"").append(m.getDate())
                    .append("\", \"weight\": ").append(m.getWeight())
                    .append(", \"bodyFatMass\": ").append(m.getBodyFatMass())
                    .append(", \"muscleMass\": ").append(m.getMuscleMass()).append("}");
            sb.append(i < measurements.size() - 1 ? ",\n" : "\n");
        }
        sb.append("]\n");
        Files.writeString(file, sb.toString());
    }

    private static double num(Object value) {
        return value == null ? 0 : ((Double) value);
    }
}
