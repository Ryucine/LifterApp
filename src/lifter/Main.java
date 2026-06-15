package lifter;

import lifter.storage.FormatRepository;
import lifter.storage.MeasurementRepository;
import lifter.storage.WorkoutRepository;
import lifter.ui.MainWindow;
import lifter.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Paths;

/** Application entry point. Wires storage to the UI on the Swing thread. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Theme.apply();
                WorkoutRepository repo = new WorkoutRepository(Paths.get("workouts.json"));
                FormatRepository formatRepo = new FormatRepository(Paths.get("formats.json"));
                MeasurementRepository measurementRepo = new MeasurementRepository(Paths.get("measurements.json"));
                new MainWindow(repo, formatRepo, measurementRepo).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Failed to start Lifter: " + e.getMessage(),
                        "Lifter", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
