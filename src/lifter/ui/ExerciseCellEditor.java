package lifter.ui;

import javax.swing.AbstractCellEditor;
import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellEditor;
import java.awt.Component;

/**
 * A table cell editor for exercise names: editing the cell opens the
 * {@link ExercisePicker} window, and the chosen exercise becomes the cell value.
 */
public class ExerciseCellEditor extends AbstractCellEditor implements TableCellEditor {
    private final JButton button = new JButton();
    private String value = "";

    public ExerciseCellEditor() {
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.addActionListener(e -> openPicker());
    }

    private void openPicker() {
        String chosen = new ExercisePicker(button).pick(value.isBlank() ? null : value);
        if (chosen != null) value = chosen;
        fireEditingStopped();
    }

    @Override
    public Component getTableCellEditorComponent(JTable table, Object v, boolean isSelected, int row, int column) {
        value = v == null ? "" : v.toString();
        button.setText(value.isBlank() ? "Choose exercise…" : value);
        // Open the picker as soon as the cell enters edit mode.
        SwingUtilities.invokeLater(button::doClick);
        return button;
    }

    @Override
    public Object getCellEditorValue() {
        return value;
    }
}
