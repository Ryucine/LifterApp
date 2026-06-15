package lifter.ui;

import lifter.model.Measurement;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Modal form for logging an InBody measurement. Re-prompts on invalid input. */
public class MeasurementDialog {
    private final Component parent;

    public MeasurementDialog(Component parent) {
        this.parent = parent;
    }

    /** Shows the form for a new measurement. */
    public Measurement showDialog() {
        return showDialog(null);
    }

    /** Shows the form; prefilled when editing. Returns null if cancelled. */
    public Measurement showDialog(Measurement initial) {
        boolean editing = initial != null;
        String title = editing ? "Edit Measurement" : "Log Measurement";

        JTextField dateField = new JTextField(
                editing ? initial.getDate().toString() : LocalDate.now().toString());
        JTextField weightField = new JTextField(editing ? trim(initial.getWeight()) : "");
        JTextField bodyFatField = new JTextField(editing ? trim(initial.getBodyFatMass()) : "");
        JTextField muscleField = new JTextField(editing ? trim(initial.getMuscleMass()) : "");

        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        panel.add(new JLabel("Date (YYYY-MM-DD):"));
        panel.add(dateField);
        panel.add(new JLabel("Weight (kg):"));
        panel.add(weightField);
        panel.add(new JLabel("Body fat mass (kg):"));
        panel.add(bodyFatField);
        panel.add(new JLabel("Muscle mass (kg):"));
        panel.add(muscleField);

        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    parent, panel, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) return null;

            try {
                LocalDate date = LocalDate.parse(dateField.getText().trim());
                double weight = parsePositive(weightField.getText(), "Weight");
                double bodyFatMass = parseOptional(bodyFatField.getText(), "Body fat mass");
                double muscleMass = parseOptional(muscleField.getText(), "Muscle mass");
                return new Measurement(date, weight, bodyFatMass, muscleMass);
            } catch (DateTimeParseException ex) {
                warn("Invalid date. Use the format YYYY-MM-DD (e.g. 2026-06-15).");
            } catch (IllegalArgumentException ex) {
                warn(ex.getMessage());
            }
        }
    }

    private static double parsePositive(String text, String field) {
        String t = text.trim();
        if (t.isEmpty()) throw new IllegalArgumentException(field + " is required.");
        double v;
        try {
            v = Double.parseDouble(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a number.");
        }
        if (v <= 0) throw new IllegalArgumentException(field + " must be positive.");
        return v;
    }

    private static double parseOptional(String text, String field) {
        String t = text.trim();
        if (t.isEmpty()) return 0;
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a number.");
        }
    }

    /** Show a whole number without a trailing ".0" when prefilling. */
    private static String trim(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(parent, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }
}
