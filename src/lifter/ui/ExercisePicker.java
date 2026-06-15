package lifter.ui;

import lifter.model.Exercise;
import lifter.model.Exercises;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

// exercise search popup - muscle buttons + search box, double click or choose
public class ExercisePicker {
    private final Component parent;

    private final DefaultListModel<Exercise> listModel = new DefaultListModel<>();
    private final JList<Exercise> list = new JList<>(listModel);
    private final JTextField searchField = new JTextField();
    private String selectedMuscle; // null = all

    private String result;

    public ExercisePicker(Component parent) {
        this.parent = parent;
    }

    // open it, returns chosen name or null. current = preselect that one
    public String pick(String current) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Choose Exercise", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(buildContent(dialog, current));
        dialog.setSize(480, 540);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true); // blocks
        return result;
    }

    private JPanel buildContent(JDialog dialog, String current) {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    javax.swing.JList<?> jlist, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(jlist, value, index, selected, focus);
                if (value instanceof Exercise) {
                    Exercise exercise = (Exercise) value;
                    setIcon(ExerciseImages.thumbnail(exercise)); // null = no picture
                    setIconTextGap(10);
                }
                return this;
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) choose(dialog);
            }
        });

        searchField.getDocument().addDocumentListener((SimpleDocumentListener) e -> refilter());

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(buildFilterButtons(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildButtons(dialog), BorderLayout.SOUTH);

        refilter();
        if (current != null) preselect(current);
        return root;
    }

    // muscle filter buttons + an "all"
    private JPanel buildFilterButtons() {
        ButtonGroup grp = new ButtonGroup();
        JPanel panel = new JPanel(new GridLayout(0, 4, 4, 4)); // wraps

        JToggleButton all = new JToggleButton("All", true);
        all.setFocusPainted(false);
        all.addActionListener(e -> { selectedMuscle = null; refilter(); });
        grp.add(all);
        panel.add(all);

        for (String muscle : Exercises.muscleGroups()) {
            JToggleButton b = new JToggleButton(muscle);
            b.setFocusPainted(false);
            b.addActionListener(e -> { selectedMuscle = muscle; refilter(); });
            grp.add(b);
            panel.add(b);
        }
        return panel;
    }

    private JPanel buildCenter() {
        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.add(new JLabel("Search:"), BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.add(searchRow, BorderLayout.NORTH);
        center.add(new JScrollPane(list), BorderLayout.CENTER);
        return center;
    }

    private JPanel buildButtons(JDialog dialog) {
        JButton choose = new JButton("Choose");
        choose.addActionListener(e -> choose(dialog));
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> { result = null; dialog.dispose(); });

        JPanel panel = new JPanel();
        panel.setLayout(new GridLayout(1, 2, 8, 0));
        panel.setPreferredSize(new Dimension(0, 34));
        panel.add(choose);
        panel.add(cancel);
        return panel;
    }

    // rebuild list from muscle + search filters
    private void refilter() {
        String q = searchField.getText().trim().toLowerCase();
        listModel.clear();
        for (Exercise e : Exercises.CATALOG) {
            boolean muscleOk = selectedMuscle == null || e.targets(selectedMuscle);
            boolean nameOk = q.isEmpty() || e.getName().toLowerCase().contains(q);
            if (muscleOk && nameOk) listModel.addElement(e);
        }
        if (!listModel.isEmpty()) list.setSelectedIndex(0);
    }

    // find + select the matching one
    private void preselect(String name) {
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getName().equals(name)) {
                list.setSelectedIndex(i);
                list.ensureIndexIsVisible(i);
                return;
            }
        }
    }

    private void choose(JDialog dialog) {
        Exercise sel = list.getSelectedValue();
        if (sel == null) return; // nothing picked
        result = sel.getName();
        dialog.dispose();
    }

    // lambda-as-documentlistener so search just calls refilter
    @FunctionalInterface
    private interface SimpleDocumentListener extends DocumentListener {
        void changed(DocumentEvent e);

        default void insertUpdate(DocumentEvent e) { changed(e); }
        default void removeUpdate(DocumentEvent e) { changed(e); }
        default void changedUpdate(DocumentEvent e) { changed(e); }
    }
}
