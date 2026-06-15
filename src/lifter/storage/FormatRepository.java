package lifter.storage;

import lifter.model.PlannedLift;
import lifter.model.WorkoutFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads and saves workout formats (templates) to a JSON file.
 *
 * Format: an array of formats, each with a name and a list of planned lifts
 * (exercise + set count).
 */
public class FormatRepository {
    private final Path file;

    public FormatRepository(Path file) {
        this.file = file;
    }

    @SuppressWarnings("unchecked")
    public List<WorkoutFormat> load() throws IOException {
        List<WorkoutFormat> formats = new ArrayList<>();
        if (!Files.exists(file)) return formats;

        String content = Files.readString(file);
        if (content.isBlank()) return formats;

        List<Object> array = (List<Object>) Json.parse(content);
        for (Object formatObj : array) {
            Map<String, Object> fm = (Map<String, Object>) formatObj;
            WorkoutFormat format = new WorkoutFormat((String) fm.get("name"));

            List<Object> lifts = (List<Object>) fm.get("lifts");
            for (Object liftObj : lifts) {
                Map<String, Object> lm = (Map<String, Object>) liftObj;
                format.addLift(new PlannedLift(
                        (String) lm.get("exercise"),
                        ((Double) lm.get("sets")).intValue()
                ));
            }
            formats.add(format);
        }
        return formats;
    }

    public void save(List<WorkoutFormat> formats) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < formats.size(); i++) {
            WorkoutFormat f = formats.get(i);
            sb.append("  {\n");
            sb.append("    \"name\": \"").append(Json.escape(f.getName())).append("\",\n");
            sb.append("    \"lifts\": [\n");

            List<PlannedLift> lifts = f.getLifts();
            for (int j = 0; j < lifts.size(); j++) {
                PlannedLift l = lifts.get(j);
                sb.append("      {\"exercise\": \"").append(Json.escape(l.getExercise()))
                        .append("\", \"sets\": ").append(l.getSets()).append("}");
                sb.append(j < lifts.size() - 1 ? ",\n" : "\n");
            }

            sb.append("    ]\n");
            sb.append(i < formats.size() - 1 ? "  },\n" : "  }\n");
        }
        sb.append("]\n");
        Files.writeString(file, sb.toString());
    }
}
