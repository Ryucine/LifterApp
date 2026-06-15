package lifter.ui;

import lifter.model.Exercise;
import lifter.model.Exercises;
import lifter.model.Lift;
import lifter.model.PlannedLift;
import lifter.model.Session;
import lifter.model.WorkoutFormat;
import lifter.model.WorkoutSet;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

// add/edit a whole workout. lifts on the left, picked exercise + sets table on the right
public class AddWorkoutDialog {
    private static final Color GHOST = new Color(0x80, 0x86, 0x90); // grey hint text

    private final Component parent;
    private final List<Session> history;     // past sessions, for the prev-lift hints
    private final double bodyweight;          // latest bw, 0 if none
    private Session editingSession;           // one being edited (skip it in history)
    private LocalDate presetDate;             // default date for a new one

    // current dialog state
    private final DefaultListModel<LiftDraft> liftListModel = new DefaultListModel<>();
    private final JList<LiftDraft> liftList = new JList<>(liftListModel);
    private final JButton exerciseButton = new JButton();
    private final JLabel exerciseImage = new JLabel();
    private final JLabel assistNote = new JLabel();
    private final JTable setsTable = new JTable();
    private LiftDraft current;       // lift currently shown on the right
    private String workoutName;      // known name, or null to prompt (winged workout)

    public AddWorkoutDialog(Component parent, List<Session> history, double bodyweight) {
        this.parent = parent;
        this.history = history;
        this.bodyweight = bodyweight;
    }

    // a lift being built - name + raw set rows
    private static final class LiftDraft {
        String exercise;
        final DefaultTableModel sets = new DefaultTableModel(new Object[]{"Weight (kg)", "Reps"}, 0);
        List<WorkoutSet> previous = List.of(); // last time, for hints

        LiftDraft(String exercise) { this.exercise = exercise; }

        @Override
        public String toString() {
            String name = exercise == null || exercise.isBlank() ? "(new lift)" : exercise;
            return name + "  —  " + sets.getRowCount() + (sets.getRowCount() == 1 ? " set" : " sets");
        }
    }

    // initial != null => edit. null => brand new. returns null if cancelled
    public Session showDialog(Session initial) {
        String title = initial != null ? "Edit Workout" : "Add Workout";
        editingSession = initial;
        // edit keeps name, winging asks at the end
        workoutName = initial != null ? initial.getName() : null;
        LocalDate date = initial != null ? initial.getDate()
                : (presetDate != null ? presetDate : LocalDate.now());
        JTextField dateField = new JTextField(date.toString(), 12);
        buildLiftList(initial);
        return run(title, dateField);
    }

    // blank one on a given day (calendar click)
    public Session showBlankOn(LocalDate date) {
        presetDate = date;
        return showDialog(null);
    }

    // start from a format - exercises filled, weights/reps blank
    public Session showFromFormat(WorkoutFormat format) {
        workoutName = format.getName(); // use the format name
        JTextField dateField = new JTextField(LocalDate.now().toString(), 12);
        buildLiftListFromFormat(format);
        return run("Add Workout", dateField);
    }

    private Session run(String title, JTextField dateField) {
        JPanel panel = buildPanel(dateField);
        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    parent, panel, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) return null;

            if (setsTable.isEditing()) setsTable.getCellEditor().stopCellEditing();

            try {
                Session session = buildSession(dateField.getText().trim());
                String name = resolveName();
                if (name == null) continue; // didn't name it, back to form
                session.setName(name);
                return session;
            } catch (DateTimeParseException ex) {
                warn("Invalid date. Use the format YYYY-MM-DD (e.g. 2026-06-14).");
            } catch (NumberFormatException ex) {
                warn("Weight and reps must be numbers.");
            } catch (IllegalArgumentException ex) {
                warn(ex.getMessage());
            }
        }
    }

    // --- building the working state and UI ---------------------------------

    private void buildLiftList(Session initial) {
        liftListModel.clear();
        if (initial != null) {
            for (Lift lift : initial.getLifts()) {
                LiftDraft draft = new LiftDraft(lift.getExercise());
                draft.previous = previousSetsFor(lift.getExercise());
                for (WorkoutSet w : lift.getSets()) {
                    double shown = toDisplayWeight(lift.getExercise(), w.getWeight());
                    draft.sets.addRow(new Object[]{trim(shown), String.valueOf(w.getReps())});
                }
                liftListModel.addElement(draft);
            }
        }
        if (liftListModel.isEmpty()) liftListModel.addElement(newLift());
    }

    private void buildLiftListFromFormat(WorkoutFormat format) {
        liftListModel.clear();
        if (format != null) {
            for (PlannedLift planned : format.getLifts()) {
                LiftDraft draft = new LiftDraft(planned.getExercise());
                draft.previous = previousSetsFor(planned.getExercise());
                int rows = Math.max(1, planned.getSets());
                for (int i = 0; i < rows; i++) {
                    draft.sets.addRow(new Object[]{"", ""}); // empty rows to fill in
                }
                liftListModel.addElement(draft);
            }
        }
        if (liftListModel.isEmpty()) liftListModel.addElement(newLift());
    }

    private JPanel buildPanel(JTextField dateField) {
        liftList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liftList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            current = liftList.getSelectedValue();
            loadCurrent();
        });

        exerciseButton.setHorizontalAlignment(SwingConstants.LEFT);
        exerciseButton.addActionListener(e -> {
            if (current == null) return;
            String chosen = new ExercisePicker(exerciseButton).pick(current.exercise);
            if (chosen != null) {
                current.exercise = chosen;
                current.previous = previousSetsFor(chosen);
                updateExerciseButton();
                refreshLiftRow();
                setsTable.repaint(); // redraw hints
            }
        });

        setsTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        setsTable.setRowHeight(24);
        setsTable.setShowGrid(true);
        setsTable.setGridColor(Theme.GRID);
        setsTable.setIntercellSpacing(new Dimension(1, 1));
        // grey hint = last time's weight/reps in empty cells
        setsTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean selected, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
                String text = value == null ? "" : value.toString();
                if (text.isEmpty() && current != null && row < current.previous.size()) {
                    WorkoutSet prev = current.previous.get(row);
                    String hint = col == 0
                            ? trim(toDisplayWeight(current.exercise, prev.getWeight()))
                            : String.valueOf(prev.getReps());
                    setText(hint);
                    if (!selected) setForeground(GHOST);
                }
                return c;
            }
        });

        // tab off the last reps cell -> jump to next lift's first weight
        var defaultTab = setsTable.getActionMap().get("selectNextColumnCell");
        setsTable.getActionMap().put("selectNextColumnCell", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = setsTable.isEditing() ? setsTable.getEditingRow() : setsTable.getSelectedRow();
                int col = setsTable.isEditing() ? setsTable.getEditingColumn() : setsTable.getSelectedColumn();
                if (col == 1 && row == setsTable.getRowCount() - 1 && advanceToNextLift()) return;
                if (defaultTab != null) defaultTab.actionPerformed(e);
            }
        });

        JButton addLift = new JButton("Add Lift");
        addLift.addActionListener(e -> {
            liftListModel.addElement(newLift());
            liftList.setSelectedIndex(liftListModel.size() - 1);
        });
        JButton removeLift = new JButton("Remove Lift");
        removeLift.addActionListener(e -> {
            int i = liftList.getSelectedIndex();
            if (i < 0) return;
            liftListModel.remove(i);
            if (liftListModel.isEmpty()) liftListModel.addElement(newLift());
            liftList.setSelectedIndex(Math.min(i, liftListModel.size() - 1));
        });
        JButton moveUp = new JButton("↑");
        moveUp.setToolTipText("Move lift up");
        moveUp.addActionListener(e -> moveLift(-1));
        JButton moveDown = new JButton("↓");
        moveDown.setToolTipText("Move lift down");
        moveDown.addActionListener(e -> moveLift(1));

        JButton addSet = new JButton("Add Set");
        addSet.addActionListener(e -> {
            if (current != null) current.sets.addRow(new Object[]{"", ""});
            refreshLiftRow();
        });
        JButton removeSet = new JButton("Remove Set");
        removeSet.addActionListener(e -> {
            int r = setsTable.getSelectedRow();
            if (current != null && r >= 0) current.sets.removeRow(r);
            refreshLiftRow();
        });

        JPanel liftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        liftButtons.add(addLift);
        liftButtons.add(removeLift);
        liftButtons.add(moveUp);
        liftButtons.add(moveDown);
        JPanel leftPanel = new JPanel(new BorderLayout(0, 6));
        leftPanel.setBorder(BorderFactory.createTitledBorder("Lifts"));
        leftPanel.add(new JScrollPane(liftList), BorderLayout.CENTER);
        leftPanel.add(liftButtons, BorderLayout.SOUTH);

        JPanel exerciseRow = new JPanel(new BorderLayout(6, 0));
        exerciseRow.add(new JLabel("Exercise:"), BorderLayout.WEST);
        exerciseRow.add(exerciseButton, BorderLayout.CENTER);
        exerciseRow.add(exerciseImage, BorderLayout.EAST);
        JPanel setButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        setButtons.add(addSet);
        setButtons.add(removeSet);
        assistNote.setForeground(GHOST);
        JPanel exerciseHeader = new JPanel(new BorderLayout(0, 2));
        exerciseHeader.add(exerciseRow, BorderLayout.NORTH);
        exerciseHeader.add(assistNote, BorderLayout.SOUTH);

        JPanel rightPanel = new JPanel(new BorderLayout(0, 6));
        rightPanel.setBorder(BorderFactory.createTitledBorder("Sets for selected lift"));
        rightPanel.add(exerciseHeader, BorderLayout.NORTH);
        rightPanel.add(new JScrollPane(setsTable), BorderLayout.CENTER);
        rightPanel.add(setButtons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        split.setResizeWeight(0.4);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Date (YYYY-MM-DD):"));
        top.add(dateField);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(top, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(620, 360));

        liftList.setSelectedIndex(0); // fires loadCurrent()
        return panel;
    }

    // --- keep the right side in sync with the selected lift ---

    private void loadCurrent() {
        if (current == null) {
            setsTable.setModel(new DefaultTableModel(new Object[]{"Weight (kg)", "Reps"}, 0));
        } else {
            setsTable.setModel(current.sets);
        }
        updateExerciseButton();
    }

    // exercise name on the button + pic + assist note
    private void updateExerciseButton() {
        String exercise = current == null || current.exercise == null ? "" : current.exercise;
        exerciseButton.setText(exercise.isBlank() ? "Choose exercise…" : exercise);
        exerciseButton.setEnabled(current != null);
        exerciseImage.setIcon(exercise.isBlank() ? null : ExerciseImages.thumbnail(exercise, 56));
        assistNote.setText(assistedActive(exercise)
                ? "Assisted: enter assist weight; actual = bodyweight (" + trim(bodyweight) + " kg) − assist"
                : " ");
    }

    // assisted exercise + we know bodyweight -> field means assist weight
    private boolean assistedActive(String exercise) {
        if (bodyweight <= 0 || exercise == null || exercise.isBlank()) return false;
        Exercise e = Exercises.byName(exercise);
        return e != null && e.isAssisted();
    }

    // what you type -> what we store (actual lifted)
    private double toStoredWeight(String exercise, double entered) {
        return assistedActive(exercise) ? Math.max(0, bodyweight - entered) : entered;
    }

    // stored -> what to show (assist, if assisted)
    private double toDisplayWeight(String exercise, double stored) {
        return assistedActive(exercise) ? Math.max(0, bodyweight - stored) : stored;
    }

    // poke the row so its label redraws
    private void refreshLiftRow() {
        int i = liftList.getSelectedIndex();
        if (i >= 0) liftListModel.set(i, liftListModel.get(i));
    }

    // jump to next lift + focus first weight cell, false if none
    private boolean advanceToNextLift() {
        int idx = liftList.getSelectedIndex();
        if (idx < 0 || idx + 1 >= liftListModel.size()) return false;
        if (setsTable.isEditing()) setsTable.getCellEditor().stopCellEditing();
        liftList.setSelectedIndex(idx + 1); // swaps the table to next lift
        SwingUtilities.invokeLater(() -> {
            if (setsTable.getRowCount() > 0) {
                setsTable.changeSelection(0, 0, false, false);
                if (setsTable.editCellAt(0, 0)) {
                    Component editor = setsTable.getEditorComponent();
                    if (editor != null) editor.requestFocusInWindow();
                }
            }
        });
        return true;
    }

    // bump the lift up/down
    private void moveLift(int delta) {
        int i = liftList.getSelectedIndex();
        int j = i + delta;
        if (i < 0 || j < 0 || j >= liftListModel.size()) return;
        LiftDraft draft = liftListModel.remove(i);
        liftListModel.add(j, draft);
        liftList.setSelectedIndex(j);
    }

    // sets from the last session that had this exercise (skip the one we're editing)
    private List<WorkoutSet> previousSetsFor(String exercise) {
        if (history == null || exercise == null || exercise.isBlank()) return List.of();
        Session best = null;
        for (Session s : history) {
            if (s == editingSession) continue;
            boolean has = false;
            for (Lift l : s.getLifts()) {
                if (l.getExercise().equalsIgnoreCase(exercise)) { has = true; break; }
            }
            if (has && (best == null || s.getDate().isAfter(best.getDate()))) best = s;
        }
        if (best == null) return List.of();
        for (Lift l : best.getLifts()) {
            if (l.getExercise().equalsIgnoreCase(exercise)) return l.getSets();
        }
        return List.of();
    }

    private static LiftDraft newLift() {
        LiftDraft draft = new LiftDraft("");
        draft.sets.addRow(new Object[]{"", ""});
        return draft;
    }

    // --- validate + build the session ---

    private Session buildSession(String dateText) {
        LocalDate date = LocalDate.parse(dateText);
        Session session = new Session(date);

        for (int i = 0; i < liftListModel.size(); i++) {
            LiftDraft draft = liftListModel.get(i);
            String exercise = draft.exercise == null ? "" : draft.exercise.trim();

            Lift lift = new Lift(exercise);
            for (int r = 0; r < draft.sets.getRowCount(); r++) {
                String weightStr = cell(draft.sets.getValueAt(r, 0));
                String repsStr = cell(draft.sets.getValueAt(r, 1));
                if (weightStr.isEmpty() && repsStr.isEmpty()) continue; // blank row

                double entered = Double.parseDouble(weightStr);
                int reps = Integer.parseInt(repsStr);
                if (reps <= 0)
                    throw new IllegalArgumentException(label(exercise, i) + ": reps must be a positive whole number.");
                lift.addSet(new WorkoutSet(toStoredWeight(exercise, entered), reps));
            }

            // totally empty lift -> drop. half done -> complain
            if (exercise.isEmpty() && lift.getSets().isEmpty()) continue;
            if (exercise.isEmpty())
                throw new IllegalArgumentException("Lift " + (i + 1) + " is missing its exercise name.");
            if (lift.getSets().isEmpty())
                throw new IllegalArgumentException(label(exercise, i) + " needs at least one set.");

            session.addLift(lift);
        }

        if (session.getLifts().isEmpty())
            throw new IllegalArgumentException("Add at least one lift with one set.");
        return session;
    }

    // known name, else ask. null if they cancel the prompt
    private String resolveName() {
        if (workoutName != null) return workoutName;
        String input = JOptionPane.showInputDialog(
                liftList, "Name this workout:", "Name Workout", JOptionPane.QUESTION_MESSAGE);
        if (input == null) return null; // bailed
        input = input.trim();
        return input.isEmpty() ? "Workout" : input;
    }

    private static String label(String exercise, int index) {
        return exercise.isEmpty() ? "Lift " + (index + 1) : "\"" + exercise + "\"";
    }

    private static String cell(Object v) {
        return v == null ? "" : v.toString().trim();
    }

    // drop the ".0" on whole numbers
    private static String trim(double weight) {
        return weight == Math.rint(weight) ? String.valueOf((long) weight) : String.valueOf(weight);
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(parent, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }
}
