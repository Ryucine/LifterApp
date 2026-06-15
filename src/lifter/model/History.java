package lifter.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Derives per-exercise progress over time from the recorded sessions. For each
 * session in which an exercise appears, it looks at all the sets done for that
 * exercise and computes the session's estimated 1RM, max weight, and max reps.
 */
public final class History {
    private History() {}

    /** One session's summary for a single exercise. */
    public record DataPoint(LocalDate date, double oneRepMax, double maxWeight, int maxReps) {}

    /** Exercises that appear (with at least one set) in any session, sorted. */
    public static List<String> exercisesWithData(List<Session> sessions) {
        Set<String> names = new TreeSet<>();
        for (Session s : sessions) {
            for (Lift l : s.getLifts()) {
                if (!l.getSets().isEmpty()) names.add(l.getExercise());
            }
        }
        return new ArrayList<>(names);
    }

    /** Sets per muscle on/after {@code from} (open-ended). */
    public static Map<String, Integer> setsByMuscle(List<Session> sessions, LocalDate from) {
        return setsByMuscle(sessions, from, LocalDate.MAX);
    }

    /** Sets done per (primary) muscle group within [{@code from}, {@code to}],
     *  ordered by the catalog's muscle order. Each set counts once, toward its
     *  exercise's first-listed muscle. */
    public static Map<String, Integer> setsByMuscle(List<Session> sessions, LocalDate from, LocalDate to) {
        Map<String, Integer> raw = new HashMap<>();
        for (Session s : sessions) {
            if (s.getDate().isBefore(from) || s.getDate().isAfter(to)) continue;
            for (Lift l : s.getLifts()) {
                Exercise ex = Exercises.byName(l.getExercise());
                String muscle = (ex != null && !ex.getMuscles().isEmpty()) ? ex.getMuscles().get(0) : "Other";
                raw.merge(muscle, l.getSets().size(), Integer::sum);
            }
        }
        Map<String, Integer> ordered = new LinkedHashMap<>();
        for (String m : Exercises.muscleGroups()) {
            if (raw.containsKey(m)) ordered.put(m, raw.get(m));
        }
        if (raw.containsKey("Other")) ordered.put("Other", raw.get("Other"));
        return ordered;
    }

    /** Total training volume per calendar date across all sessions. */
    public static Map<LocalDate, Double> volumeByDate(List<Session> sessions) {
        Map<LocalDate, Double> volume = new HashMap<>();
        for (Session s : sessions) volume.merge(s.getDate(), s.totalVolume(), Double::sum);
        return volume;
    }

    /** Chronological data points for one exercise across all sessions. */
    public static List<DataPoint> forExercise(List<Session> sessions, String exercise) {
        List<DataPoint> points = new ArrayList<>();
        for (Session s : sessions) {
            double oneRm = 0;
            double maxWeight = 0;
            int maxReps = 0;
            boolean found = false;
            for (Lift l : s.getLifts()) {
                if (!l.getExercise().equals(exercise)) continue;
                for (WorkoutSet set : l.getSets()) {
                    found = true;
                    oneRm = Math.max(oneRm, OneRepMax.estimate(set.getWeight(), set.getReps()));
                    maxWeight = Math.max(maxWeight, set.getWeight());
                    maxReps = Math.max(maxReps, set.getReps());
                }
            }
            if (found) points.add(new DataPoint(s.getDate(), oneRm, maxWeight, maxReps));
        }
        points.sort(Comparator.comparing(DataPoint::date));
        return points;
    }
}
