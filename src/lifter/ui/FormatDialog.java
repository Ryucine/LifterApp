package lifter.ui;

import lifter.model.PlannedLift;
import lifter.model.WorkoutFormat;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

// new/edit a workout format - name + table of (exercise, sets)
public class FormatDialog {
    private final Component parent;

    public FormatDialog(Component parent) {
        this.parent = parent;
    }

    // initial != null => editing. returns null if cancelled
    public WorkoutFormat showDialog(WorkoutFormat initial) {
        boolean editing = initial != null;
        String title = editing ? "Edit Format" : "New Format";

        JTextField nameField = new JTextField(editing ? initial.getName() : "", 18);

        DefaultTableModel liftModel = new DefaultTableModel(new Object[]{"Exercise", "Sets"}, 0);
        if (editing) {
            for (PlannedLift l : initial.getLifts()) {
                liftModel.addRow(new Object[]{l.getExercise(), String.valueOf(l.getSets())});
            }
        } else {
            liftModel.addRow(new Object[]{"", ""});
        }

        JTable liftTable = new JTable(liftModel);
        liftTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        liftTable.setRowHeight(34);
        liftTable.setShowGrid(true);
        liftTable.setGridColor(Theme.GRID);
        liftTable.setIntercellSpacing(new Dimension(1, 1));

        liftTable.getColumnModel().getColumn(0).setCellEditor(new ExerciseCellEditor());
        // pic next to exercise name
        liftTable.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                String name = value == null ? "" : value.toString();
                setIcon(name.isBlank() ? null : ExerciseImages.thumbnail(name, 28));
                setIconTextGap(8);
                return this;
            }
        });

        JButton addRow = new JButton("Add Lift");
        addRow.addActionListener(e -> liftModel.addRow(new Object[]{"", ""}));
        JButton removeRow = new JButton("Remove Selected");
        removeRow.addActionListener(e -> {
            int row = liftTable.getSelectedRow();
            if (row >= 0) liftModel.removeRow(row);
        });
        JButton moveUp = new JButton("↑");
        moveUp.setToolTipText("Move lift up");
        moveUp.addActionListener(e -> moveRow(liftTable, liftModel, -1));
        JButton moveDown = new JButton("↓");
        moveDown.setToolTipText("Move lift down");
        moveDown.addActionListener(e -> moveRow(liftTable, liftModel, 1));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Format name:"));
        top.add(nameField);

        JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        rowButtons.add(addRow);
        rowButtons.add(removeRow);
        rowButtons.add(moveUp);
        rowButtons.add(moveDown);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(liftTable), BorderLayout.CENTER);
        panel.add(rowButtons, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(440, 300));

        // keep showing till valid or cancelled
        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    parent, panel, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) return null;

            if (liftTable.isEditing()) liftTable.getCellEditor().stopCellEditing();

            try {
                String name = nameField.getText().trim();
                if (name.isEmpty()) throw new IllegalArgumentException("Give the format a name.");

                WorkoutFormat format = new WorkoutFormat(name);
                for (int i = 0; i < liftModel.getRowCount(); i++) {
                    String ex = cell(liftModel.getValueAt(i, 0));
                    String setsStr = cell(liftModel.getValueAt(i, 1));
                    if (ex.isEmpty() && setsStr.isEmpty()) continue; // blank row, skip

                    if (ex.isEmpty())
                        throw new IllegalArgumentException("Row " + (i + 1) + ": exercise is required.");
                    int sets = Integer.parseInt(setsStr);
                    if (sets <= 0)
                        throw new IllegalArgumentException("Row " + (i + 1) + ": sets must be a positive whole number.");

                    format.addLift(new PlannedLift(ex, sets));
                }

                if (format.getLifts().isEmpty())
                    throw new IllegalArgumentException("Add at least one lift.");

                return format;
            } catch (NumberFormatException ex) {
                warn("Sets must be a whole number.");
            } catch (IllegalArgumentException ex) {
                warn(ex.getMessage());
            }
        }
    }

    // shuffle a row up/down
    private static void moveRow(JTable table, DefaultTableModel model, int delta) {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        int i = table.getSelectedRow();
        int j = i + delta;
        if (i < 0 || j < 0 || j >= model.getRowCount()) return;
        model.moveRow(i, i, j);
        table.setRowSelectionInterval(j, j);
    }

    private static String cell(Object v) {
        return v == null ? "" : v.toString().trim();
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(parent, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }
}
