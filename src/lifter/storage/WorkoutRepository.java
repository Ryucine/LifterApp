package lifter.storage;

import lifter.model.Lift;
import lifter.model.Session;
import lifter.model.WorkoutSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads and saves the full list of sessions to a JSON file on disk.
 *
 * Format: an array of sessions, each with a date and a list of lifts; each
 * lift has an exercise name and a list of sets (weight + reps).
 */
public class WorkoutRepository {
    private final Path file;

    public WorkoutRepository(Path file) {
        this.file = file;
    }

    @SuppressWarnings("unchecked")
    public List<Session> load() throws IOException {
        List<Session> sessions = new ArrayList<>();
        if (!Files.exists(file)) return sessions;

        String content = Files.readString(file);
        if (content.isBlank()) return sessions;

        List<Object> array = (List<Object>) Json.parse(content);
        for (Object sessionObj : array) {
            Map<String, Object> sm = (Map<String, Object>) sessionObj;
            Object nameObj = sm.get("name");
            Session session = new Session(
                    LocalDate.parse((String) sm.get("date")),
                    nameObj == null ? "" : (String) nameObj);

            List<Object> lifts = (List<Object>) sm.get("lifts");
            for (Object liftObj : lifts) {
                Map<String, Object> lm = (Map<String, Object>) liftObj;
                Lift lift = new Lift((String) lm.get("exercise"));

                List<Object> sets = (List<Object>) lm.get("sets");
                for (Object setObj : sets) {
                    Map<String, Object> setm = (Map<String, Object>) setObj;
                    lift.addSet(new WorkoutSet(
                            (Double) setm.get("weight"),
                            ((Double) setm.get("reps")).intValue()
                    ));
                }
                session.addLift(lift);
            }
            sessions.add(session);
        }
        return sessions;
    }

    public void save(List<Session> sessions) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < sessions.size(); i++) {
            Session s = sessions.get(i);
            sb.append("  {\n");
            sb.append("    \"date\": \"").append(s.getDate()).append("\",\n");
            sb.append("    \"name\": \"").append(Json.escape(s.getName())).append("\",\n");
            sb.append("    \"lifts\": [\n");

            List<Lift> lifts = s.getLifts();
            for (int j = 0; j < lifts.size(); j++) {
                Lift lift = lifts.get(j);
                sb.append("      {\n");
                sb.append("        \"exercise\": \"").append(Json.escape(lift.getExercise())).append("\",\n");
                sb.append("        \"sets\": [\n");

                List<WorkoutSet> sets = lift.getSets();
                for (int k = 0; k < sets.size(); k++) {
                    WorkoutSet w = sets.get(k);
                    sb.append("          {\"weight\": ").append(w.getWeight())
                            .append(", \"reps\": ").append(w.getReps()).append("}");
                    sb.append(k < sets.size() - 1 ? ",\n" : "\n");
                }

                sb.append("        ]\n");
                sb.append(j < lifts.size() - 1 ? "      },\n" : "      }\n");
            }

            sb.append("    ]\n");
            sb.append(i < sessions.size() - 1 ? "  },\n" : "  }\n");
        }
        sb.append("]\n");
        Files.writeString(file, sb.toString());
    }
}
