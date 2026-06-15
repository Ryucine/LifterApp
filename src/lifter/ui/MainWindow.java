package lifter.ui;

import lifter.model.History;
import lifter.model.Lift;
import lifter.model.Measurement;
import lifter.model.Session;
import lifter.model.WorkoutFormat;
import lifter.model.WorkoutSet;
import lifter.storage.FormatRepository;
import lifter.storage.MeasurementRepository;
import lifter.storage.WorkoutRepository;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Main application window, organised into three tabs:
 * <ul>
 *   <li><b>View</b> — browse past workouts and edit or delete them.</li>
 *   <li><b>Workouts</b> — manage reusable workout formats and start a workout
 *       from one, or wing a blank workout on the fly.</li>
 *   <li><b>History</b> — placeholder for now.</li>
 * </ul>
 */
public class MainWindow extends JFrame {
    private static final DecimalFormat NUM = new DecimalFormat("#,##0.##");

    private final WorkoutRepository repo;
    private final FormatRepository formatRepo;
    private final MeasurementRepository measurementRepo;
    private final List<Session> sessions;
    private final List<WorkoutFormat> formats;
    private final List<Measurement> measurements;

    private final DefaultTableModel workoutsModel;
    private final DefaultTableModel liftsModel;
    private final JTable workoutsTable;

    private final DefaultListModel<WorkoutFormat> formatsModel = new DefaultListModel<>();
    private final JList<WorkoutFormat> formatsList = new JList<>(formatsModel);

    private final DefaultTableModel measurementsModel =
            readOnlyModel("Date", "Weight (kg)", "Body Fat (kg)", "Body Fat %", "Muscle Mass (kg)");
    private final JTable measurementsTable = styledTable(measurementsModel, Set.of(1, 2, 3, 4));

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private JToggleButton viewButton;

    // History tab
    private enum Metric { ONE_RM, RELATIVE_1RM, MAX_WEIGHT, MAX_REPS }
    private final JButton historyExerciseButton = new JButton("Choose exercise…");
    private final ChartPanel historyChart = new ChartPanel();
    private final JLabel historyImage = new JLabel("", SwingConstants.CENTER);
    private Metric historyMetric = Metric.ONE_RM;
    private String historyExercise; // selected exercise, or null

    private enum TimeWindow { WEEK, MONTH, YEAR }
    private TimeWindow historyWindow = TimeWindow.WEEK;
    private LocalDate bodyAnchor = LocalDate.now(); // a date inside the period being viewed
    private final JLabel bodyPeriodLabel = new JLabel("", SwingConstants.CENTER);
    private static final DateTimeFormatter WEEK_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy");
    private final PieChartPanel bodyPartChart = new PieChartPanel();
    private final BarChartPanel bodyPartBar = new BarChartPanel();
    private final CalendarPanel calendar = new CalendarPanel();

    private enum BodyMetric { WEIGHT, BODY_FAT_MASS, BODY_FAT_PCT, MUSCLE_MASS }
    private BodyMetric bodyMetric = BodyMetric.WEIGHT;
    private final ChartPanel bodyChart = new ChartPanel();

    private String fontFamily = Theme.DEFAULT_FONT_FAMILY;
    private int fontSize = Theme.DEFAULT_FONT_SIZE;
    private boolean fontBold = Theme.DEFAULT_FONT_BOLD;

    public MainWindow(WorkoutRepository repo, FormatRepository formatRepo,
                      MeasurementRepository measurementRepo) throws Exception {
        super("Lifter — Gym Tracker");
        this.repo = repo;
        this.formatRepo = formatRepo;
        this.measurementRepo = measurementRepo;
        this.sessions = repo.load();
        this.formats = formatRepo.load();
        this.measurements = measurementRepo.load();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1040, 620);
        setLocationRelativeTo(null);

        workoutsModel = readOnlyModel("Date", "Workout", "Lifts", "Sets", "Total Volume");
        workoutsTable = styledTable(workoutsModel, Set.of(2, 3, 4));
        workoutsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        workoutsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showLiftsFor(workoutsTable.getSelectedRow());
        });
        liftsModel = readOnlyModel("Exercise", "Set", "Weight (kg)", "Reps", "Volume");
        JTable liftsTable = styledTable(liftsModel, Set.of(2, 3, 4));

        calendar.setOnDayClick(this::onCalendarDay);

        content.add(buildViewTab(liftsTable), "View");
        content.add(buildWorkoutsTab(), "Workouts");
        content.add(buildHistoryTab(), "History");
        content.add(buildSettingsTab(), "Settings");
        add(buildNavBar(), BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);

        refreshWorkouts();
        refreshFormats();
        refreshHistory();
        refreshMeasurements();

        // Force the same full font refresh once at startup — Nimbus otherwise
        // leaves some components in a fallback font until they're interacted with.
        SwingUtilities.invokeLater(this::applyFont);
    }

    /** Full-width segmented tab bar: three equal-width buttons that switch the
     *  card shown below. */
    private JComponent buildNavBar() {
        viewButton = navButton("View", "View");
        JToggleButton workoutsButton = navButton("Workouts", "Workouts");
        JToggleButton historyButton = navButton("History", "History");
        JToggleButton settingsButton = navButton("Settings", "Settings");

        ButtonGroup group = new ButtonGroup();
        group.add(viewButton);
        group.add(workoutsButton);
        group.add(historyButton);
        group.add(settingsButton);
        viewButton.setSelected(true);

        JPanel bar = new JPanel(new GridLayout(1, 4));
        bar.add(viewButton);
        bar.add(workoutsButton);
        bar.add(historyButton);
        bar.add(settingsButton);
        return bar;
    }

    private JToggleButton navButton(String text, String card) {
        JToggleButton button = new JToggleButton(text);
        button.setFocusPainted(false);
        button.setMargin(new Insets(8, 0, 8, 0)); // taller, tab-like
        button.addActionListener(e -> cards.show(content, card));
        return button;
    }

    /** Switch to the View tab (e.g. after adding a workout). */
    private void selectView() {
        viewButton.setSelected(true);
        cards.show(content, "View");
    }

    // --- Settings tab -------------------------------------------------------

    private JComponent buildSettingsTab() {
        String[] families = {"Malgun Gothic", "Segoe UI", "Tahoma", "Arial", "Verdana", "Calibri", "Consolas", "SansSerif", "Serif"};
        JComboBox<String> familyBox = new JComboBox<>(families);
        familyBox.setSelectedItem(fontFamily);
        familyBox.addActionListener(e -> { fontFamily = (String) familyBox.getSelectedItem(); applyFont(); });

        Integer[] sizes = {12, 13, 14, 16, 18, 20, 24};
        JComboBox<Integer> sizeBox = new JComboBox<>(sizes);
        sizeBox.setSelectedItem(fontSize);
        sizeBox.addActionListener(e -> { fontSize = (Integer) sizeBox.getSelectedItem(); applyFont(); });

        JCheckBox boldBox = new JCheckBox("Bold", fontBold);
        boldBox.addActionListener(e -> { fontBold = boldBox.isSelected(); applyFont(); });

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 10));
        form.add(new JLabel("Font:"));
        form.add(familyBox);
        form.add(new JLabel("Size:"));
        form.add(sizeBox);
        form.add(new JLabel(""));
        form.add(boldBox);

        JPanel appearance = new JPanel(new BorderLayout());
        appearance.setBorder(BorderFactory.createTitledBorder("Appearance"));
        appearance.add(form, BorderLayout.NORTH);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT));
        left.add(appearance);

        JPanel tab = new JPanel(new BorderLayout());
        tab.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        tab.add(left, BorderLayout.NORTH);
        return tab;
    }

    private void applyFont() {
        // Keep UIManager in sync so newly created components/dialogs use the font.
        Theme.applyFont(fontFamily, fontSize, fontBold);
        // Set the font directly on every component in every open window. This is
        // reliable across look-and-feels (Nimbus caches styles, so reinstalling
        // the UI alone often doesn't actually change the visible font).
        Font font = new Font(fontFamily, fontBold ? Font.BOLD : Font.PLAIN, fontSize);
        for (Window window : Window.getWindows()) {
            applyFontToTree(window, font);
            window.invalidate();
            window.validate();
            window.repaint();
        }
    }

    private static void applyFontToTree(Component comp, Font font) {
        comp.setFont(font);
        // A JMenu's items live in its popup, not in getComponents(), so recurse them.
        if (comp instanceof JMenu) {
            JMenu menu = (JMenu) comp;
            for (int i = 0; i < menu.getItemCount(); i++) {
                JMenuItem item = menu.getItem(i);
                if (item != null) applyFontToTree(item, font);
            }
        }
        if (comp instanceof Container) {
            for (Component child : ((Container) comp).getComponents()) {
                applyFontToTree(child, font);
            }
        }
    }

    // --- View tab -----------------------------------------------------------

    private JComponent buildViewTab(JTable liftsTable) {
        CardLayout viewCards = new CardLayout();
        JPanel viewContent = new JPanel(viewCards);
        viewContent.add(buildWorkoutsView(liftsTable), "Workouts");
        viewContent.add(buildInBodyView(), "InBody");

        JToggleButton workoutsBtn = subNavButton("Workouts");
        workoutsBtn.setSelected(true);
        workoutsBtn.addActionListener(e -> viewCards.show(viewContent, "Workouts"));
        JToggleButton inBodyBtn = subNavButton("InBody");
        inBodyBtn.addActionListener(e -> viewCards.show(viewContent, "InBody"));
        ButtonGroup group = new ButtonGroup();
        group.add(workoutsBtn);
        group.add(inBodyBtn);

        JPanel subNav = new JPanel(new GridLayout(1, 2, 4, 0));
        subNav.add(workoutsBtn);
        subNav.add(inBodyBtn);

        JPanel tab = new JPanel(new BorderLayout(0, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        tab.add(subNav, BorderLayout.NORTH);
        tab.add(viewContent, BorderLayout.CENTER);
        return tab;
    }

    private JComponent buildWorkoutsView(JTable liftsTable) {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                titledScroll("Workouts", workoutsTable),
                titledScroll("Lifts in selected workout", liftsTable));
        split.setResizeWeight(0.5);

        JButton editButton = new JButton("Edit Workout");
        editButton.addActionListener(e -> onEditWorkout());
        JButton deleteButton = new JButton("Delete Workout");
        deleteButton.addActionListener(e -> onDeleteWorkout());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(editButton);
        buttons.add(deleteButton);

        JPanel view = new JPanel(new BorderLayout(0, 6));
        view.add(split, BorderLayout.CENTER);
        view.add(buttons, BorderLayout.SOUTH);
        return view;
    }

    private JComponent buildInBodyView() {
        JButton addButton = new JButton("Log Measurement");
        addButton.addActionListener(e -> onLogMeasurement());
        JButton editButton = new JButton("Edit");
        editButton.addActionListener(e -> onEditMeasurement());
        JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(e -> onDeleteMeasurement());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(addButton);
        buttons.add(editButton);
        buttons.add(deleteButton);

        JPanel view = new JPanel(new BorderLayout(0, 6));
        view.add(titledScroll("InBody measurements", measurementsTable), BorderLayout.CENTER);
        view.add(buttons, BorderLayout.SOUTH);
        return view;
    }

    // edit the selected workout
    private void onEditWorkout() {
        int row = workoutsTable.getSelectedRow();
        if (row < 0 || row >= sessions.size()) {
            info("Select a workout to edit.");
            return;
        }
        Session edited = new AddWorkoutDialog(this, sessions, latestBodyweight()).showDialog(sessions.get(row));
        if (edited == null) return; // cancelled
        sessions.set(row, edited);
        saveAndRefresh(edited);
    }

    // delete it, after a confirm
    private void onDeleteWorkout() {
        int row = workoutsTable.getSelectedRow();
        if (row < 0 || row >= sessions.size()) {
            info("Select a workout to delete.");
            return;
        }
        Session s = sessions.get(row);
        String label = s.getName().isBlank() ? "the workout" : "\"" + s.getName() + "\"";
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete " + label + " on " + s.getDate() + " (" + s.getLifts().size() + " lifts)?",
                "Delete Workout", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return; // changed mind

        sessions.remove(row);
        saveSessions();
        refreshWorkouts();
        refreshHistory();
        if (workoutsTable.getRowCount() > 0) workoutsTable.setRowSelectionInterval(0, 0);
    }

    // --- Workouts tab -------------------------------------------------------

    private JComponent buildWorkoutsTab() {
        formatsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton start = new JButton("Start Selected Format");
        start.addActionListener(e -> onStartFormat());
        JButton wing = new JButton("Wing It (blank workout)");
        wing.addActionListener(e -> onWingIt());

        JButton newFormat = new JButton("New Format");
        newFormat.addActionListener(e -> onNewFormat());
        JButton editFormat = new JButton("Edit Format");
        editFormat.addActionListener(e -> onEditFormat());
        JButton deleteFormat = new JButton("Delete Format");
        deleteFormat.addActionListener(e -> onDeleteFormat());
        JButton moveUp = new JButton("↑");
        moveUp.setToolTipText("Move format up");
        moveUp.addActionListener(e -> moveFormat(-1));
        JButton moveDown = new JButton("↓");
        moveDown.setToolTipText("Move format down");
        moveDown.addActionListener(e -> moveFormat(1));

        JPanel startBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        startBar.add(new JLabel("Start a workout:"));
        startBar.add(start);
        startBar.add(wing);

        JPanel manageBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        manageBar.add(new JLabel("Manage formats:"));
        manageBar.add(newFormat);
        manageBar.add(editFormat);
        manageBar.add(deleteFormat);
        manageBar.add(moveUp);
        manageBar.add(moveDown);

        JPanel south = new JPanel(new GridLayout(2, 1, 0, 4));
        south.setBorder(BorderFactory.createEmptyBorder(6, 10, 10, 10));
        south.add(startBar);
        south.add(manageBar);

        JPanel listPanel = titledScroll("Workout Formats", formatsList);
        listPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));

        JPanel tab = new JPanel(new BorderLayout());
        tab.add(listPanel, BorderLayout.CENTER);
        tab.add(south, BorderLayout.SOUTH);
        return tab;
    }

    // start a workout off the picked format
    private void onStartFormat() {
        WorkoutFormat format = formatsList.getSelectedValue();
        if (format == null) {
            info("Select a format to start, or use \"Wing It\".");
            return;
        }
        Session workout = new AddWorkoutDialog(this, sessions, latestBodyweight()).showFromFormat(format);
        if (workout == null) return;
        addAndShowWorkout(workout);
    }

    // blank workout, no format
    private void onWingIt() {
        Session workout = new AddWorkoutDialog(this, sessions, latestBodyweight()).showDialog(null);
        if (workout == null) return;
        addAndShowWorkout(workout);
    }

    // save it + flip to View
    private void addAndShowWorkout(Session workout) {
        sessions.add(workout);
        saveAndRefresh(workout);
        selectView();
    }

    // new format
    private void onNewFormat() {
        WorkoutFormat format = new FormatDialog(this).showDialog(null);
        if (format == null) return;
        formats.add(format);
        saveFormats();
        refreshFormats();
        formatsList.setSelectedValue(format, true);
    }

    // edit the picked format
    private void onEditFormat() {
        WorkoutFormat selected = formatsList.getSelectedValue();
        if (selected == null) {
            info("Select a format to edit.");
            return;
        }
        WorkoutFormat edited = new FormatDialog(this).showDialog(selected);
        if (edited == null) return;
        formats.set(formats.indexOf(selected), edited);
        saveFormats();
        refreshFormats();
        formatsList.setSelectedValue(edited, true);
    }

    // delete it, with a confirm
    private void onDeleteFormat() {
        WorkoutFormat selected = formatsList.getSelectedValue();
        if (selected == null) {
            info("Select a format to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete the format \"" + selected.getName() + "\"?",
                "Delete Format", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        formats.remove(selected);
        saveFormats();
        refreshFormats();
    }

    // bump format up/down, save the new order
    private void moveFormat(int delta) {
        int i = formatsList.getSelectedIndex();
        int j = i + delta;
        if (i < 0 || j < 0 || j >= formats.size()) return;
        WorkoutFormat tmp = formats.get(i);
        formats.set(i, formats.get(j));
        formats.set(j, tmp);
        saveFormats();
        refreshFormats();
        formatsList.setSelectedIndex(j);
    }

    private void refreshFormats() {
        formatsModel.clear();
        for (WorkoutFormat f : formats) formatsModel.addElement(f);
    }

    // --- History tab --------------------------------------------------------

    private JComponent buildHistoryTab() {
        CardLayout subCards = new CardLayout();
        JPanel subContent = new JPanel(subCards);
        subContent.add(buildProgressView(), "Progress");
        subContent.add(buildBodyPartsView(), "Body Parts");
        subContent.add(buildCalendarView(), "Calendar");
        subContent.add(buildBodyView(), "Body");

        JToggleButton progress = subNavButton("Progress");
        progress.setSelected(true);
        progress.addActionListener(e -> subCards.show(subContent, "Progress"));
        JToggleButton bodyParts = subNavButton("Body Parts");
        bodyParts.addActionListener(e -> subCards.show(subContent, "Body Parts"));
        JToggleButton calendarTab = subNavButton("Calendar");
        calendarTab.addActionListener(e -> subCards.show(subContent, "Calendar"));
        JToggleButton bodyTab = subNavButton("Body (InBody)");
        bodyTab.addActionListener(e -> subCards.show(subContent, "Body"));
        ButtonGroup group = new ButtonGroup();
        group.add(progress);
        group.add(bodyParts);
        group.add(calendarTab);
        group.add(bodyTab);

        JPanel subNav = new JPanel(new GridLayout(1, 4, 4, 0));
        subNav.add(progress);
        subNav.add(bodyParts);
        subNav.add(calendarTab);
        subNav.add(bodyTab);

        JPanel tab = new JPanel(new BorderLayout(0, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        tab.add(subNav, BorderLayout.NORTH);
        tab.add(subContent, BorderLayout.CENTER);
        return tab;
    }

    private static JToggleButton subNavButton(String text) {
        JToggleButton button = new JToggleButton(text);
        button.setFocusPainted(false);
        return button;
    }

    /** Progress sub-view: per-exercise line chart of a chosen metric. */
    private JComponent buildProgressView() {
        historyExerciseButton.addActionListener(e -> {
            String chosen = new ExercisePicker(historyExerciseButton).pick(historyExercise);
            if (chosen != null) {
                historyExercise = chosen;
                updateHistoryChart();
            }
        });

        JToggleButton oneRm = new JToggleButton("Estimated 1RM", true);
        oneRm.addActionListener(e -> { historyMetric = Metric.ONE_RM; updateHistoryChart(); });
        JToggleButton relative = new JToggleButton("Relative 1RM");
        relative.addActionListener(e -> { historyMetric = Metric.RELATIVE_1RM; updateHistoryChart(); });
        JToggleButton maxWeight = new JToggleButton("Max Weight");
        maxWeight.addActionListener(e -> { historyMetric = Metric.MAX_WEIGHT; updateHistoryChart(); });
        JToggleButton maxReps = new JToggleButton("Max Reps");
        maxReps.addActionListener(e -> { historyMetric = Metric.MAX_REPS; updateHistoryChart(); });
        ButtonGroup metricGroup = new ButtonGroup();
        metricGroup.add(oneRm);
        metricGroup.add(relative);
        metricGroup.add(maxWeight);
        metricGroup.add(maxReps);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.add(new JLabel("Exercise:"));
        controls.add(historyExerciseButton);
        controls.add(new JLabel("    Metric:"));
        controls.add(oneRm);
        controls.add(relative);
        controls.add(maxWeight);
        controls.add(maxReps);

        JPanel imagePanel = new JPanel(new BorderLayout());
        imagePanel.setBorder(BorderFactory.createTitledBorder("Exercise"));
        imagePanel.setPreferredSize(new Dimension(170, 0));
        imagePanel.add(historyImage, BorderLayout.CENTER);

        JPanel view = new JPanel(new BorderLayout());
        view.add(controls, BorderLayout.NORTH);
        view.add(historyChart, BorderLayout.CENTER);
        view.add(imagePanel, BorderLayout.EAST);
        return view;
    }

    /** Body Parts sub-view: sets per body part for a navigable week/month/year. */
    private JComponent buildBodyPartsView() {
        JToggleButton week = new JToggleButton("Week", true);
        week.addActionListener(e -> { historyWindow = TimeWindow.WEEK; updateBodyPartChart(); });
        JToggleButton month = new JToggleButton("Month");
        month.addActionListener(e -> { historyWindow = TimeWindow.MONTH; updateBodyPartChart(); });
        JToggleButton year = new JToggleButton("Year");
        year.addActionListener(e -> { historyWindow = TimeWindow.YEAR; updateBodyPartChart(); });
        ButtonGroup windowGroup = new ButtonGroup();
        windowGroup.add(week);
        windowGroup.add(month);
        windowGroup.add(year);

        JButton prev = new JButton("◀");
        prev.setToolTipText("Previous period");
        prev.addActionListener(e -> shiftBody(-1));
        JButton next = new JButton("▶");
        next.setToolTipText("Next period");
        next.addActionListener(e -> shiftBody(1));
        JButton current = new JButton("Current");
        current.setToolTipText("Jump to the period containing today");
        current.addActionListener(e -> { bodyAnchor = LocalDate.now(); updateBodyPartChart(); });
        bodyPeriodLabel.setPreferredSize(new Dimension(170, 24));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.add(new JLabel("Show:"));
        controls.add(week);
        controls.add(month);
        controls.add(year);
        controls.add(new JLabel("   "));
        controls.add(prev);
        controls.add(bodyPeriodLabel);
        controls.add(next);
        controls.add(current);

        JPanel charts = new JPanel(new GridLayout(1, 2, 8, 0));
        charts.add(bodyPartChart);
        charts.add(bodyPartBar);

        JPanel view = new JPanel(new BorderLayout());
        view.add(controls, BorderLayout.NORTH);
        view.add(charts, BorderLayout.CENTER);
        return view;
    }

    /** Step the viewed period back (-1) or forward (+1), not past the present. */
    private void shiftBody(int dir) {
        bodyAnchor = switch (historyWindow) {
            case WEEK -> bodyAnchor.plusWeeks(dir);
            case MONTH -> bodyAnchor.plusMonths(dir);
            case YEAR -> bodyAnchor.plusYears(dir);
        };
        if (bodyAnchor.isAfter(LocalDate.now())) bodyAnchor = LocalDate.now();
        updateBodyPartChart();
    }

    /** Body (InBody) sub-view: log measurements and chart weight / body fat / muscle. */
    private JComponent buildBodyView() {
        JToggleButton weight = new JToggleButton("Weight", true);
        weight.addActionListener(e -> { bodyMetric = BodyMetric.WEIGHT; updateBodyChart(); });
        JToggleButton fatMass = new JToggleButton("Body Fat Mass");
        fatMass.addActionListener(e -> { bodyMetric = BodyMetric.BODY_FAT_MASS; updateBodyChart(); });
        JToggleButton fatPct = new JToggleButton("Body Fat %");
        fatPct.addActionListener(e -> { bodyMetric = BodyMetric.BODY_FAT_PCT; updateBodyChart(); });
        JToggleButton muscle = new JToggleButton("Muscle Mass");
        muscle.addActionListener(e -> { bodyMetric = BodyMetric.MUSCLE_MASS; updateBodyChart(); });
        ButtonGroup metricGroup = new ButtonGroup();
        metricGroup.add(weight);
        metricGroup.add(fatMass);
        metricGroup.add(fatPct);
        metricGroup.add(muscle);

        JButton log = new JButton("Log Measurement");
        log.addActionListener(e -> onLogMeasurement());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.add(new JLabel("Metric:"));
        controls.add(weight);
        controls.add(fatMass);
        controls.add(fatPct);
        controls.add(muscle);
        controls.add(new JLabel("    "));
        controls.add(log);

        JPanel view = new JPanel(new BorderLayout());
        view.add(controls, BorderLayout.NORTH);
        view.add(bodyChart, BorderLayout.CENTER);
        return view;
    }

    /** Calendar sub-view: workout days marked, dot size scaled by volume. */
    private JComponent buildCalendarView() {
        JPanel view = new JPanel(new BorderLayout());
        view.add(calendar, BorderLayout.CENTER);
        return view;
    }

    /** Refresh all three history sub-views from current data. */
    private void refreshHistory() {
        List<String> names = History.exercisesWithData(sessions);
        if ((historyExercise == null || !names.contains(historyExercise)) && !names.isEmpty()) {
            historyExercise = names.get(0);
        }
        updateHistoryChart();
        updateBodyPartChart();
        updateBodyChart();
        calendar.setVolumes(History.volumeByDate(sessions));
    }

    private void updateBodyPartChart() {
        LocalDate from;
        LocalDate to;
        String periodName;
        switch (historyWindow) {
            case WEEK -> {
                LocalDate monday = bodyAnchor.minusDays(bodyAnchor.getDayOfWeek().getValue() - 1);
                from = monday;
                to = monday.plusDays(6);
                periodName = "week of " + monday.format(WEEK_FMT);
            }
            case MONTH -> {
                YearMonth ym = YearMonth.from(bodyAnchor);
                from = ym.atDay(1);
                to = ym.atEndOfMonth();
                periodName = ym.format(MONTH_FMT);
            }
            default -> { // YEAR
                from = LocalDate.of(bodyAnchor.getYear(), 1, 1);
                to = LocalDate.of(bodyAnchor.getYear(), 12, 31);
                periodName = String.valueOf(bodyAnchor.getYear());
            }
        }
        bodyPeriodLabel.setText(periodName);

        Map<String, Integer> counts = History.setsByMuscle(sessions, from, to);
        List<String> labels = new ArrayList<>(counts.keySet());
        int[] values = new int[labels.size()];
        for (int i = 0; i < labels.size(); i++) values[i] = counts.get(labels.get(i));
        bodyPartChart.setData("Sets by body part — " + periodName, labels, values);
        bodyPartBar.setData("Sets by body part — " + periodName, labels, values);
    }

    /** Latest logged bodyweight, or 0 if none (used for assisted exercises). */
    private double latestBodyweight() {
        return measurements.stream()
                .max(Comparator.comparing(Measurement::getDate))
                .map(Measurement::getWeight)
                .orElse(0.0);
    }

    private void onLogMeasurement() {
        Measurement m = new MeasurementDialog(this).showDialog();
        if (m == null) return;
        measurements.add(m);
        saveAndRefreshMeasurements();
    }

    private void onEditMeasurement() {
        int row = measurementsTable.getSelectedRow();
        if (row < 0 || row >= measurements.size()) {
            info("Select a measurement to edit.");
            return;
        }
        Measurement edited = new MeasurementDialog(this).showDialog(measurements.get(row));
        if (edited == null) return;
        measurements.set(row, edited);
        saveAndRefreshMeasurements();
    }

    private void onDeleteMeasurement() {
        int row = measurementsTable.getSelectedRow();
        if (row < 0 || row >= measurements.size()) {
            info("Select a measurement to delete.");
            return;
        }
        Measurement m = measurements.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete the measurement from " + m.getDate() + "?",
                "Delete Measurement", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        measurements.remove(row);
        saveAndRefreshMeasurements();
    }

    private void saveAndRefreshMeasurements() {
        try {
            measurementRepo.save(measurements);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not save measurement: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refreshMeasurements();
        updateBodyChart();
    }

    /** Rebuild the InBody table (newest first; row order matches the list). */
    private void refreshMeasurements() {
        measurements.sort(Comparator.comparing(Measurement::getDate).reversed());
        measurementsModel.setRowCount(0);
        for (Measurement m : measurements) {
            measurementsModel.addRow(new Object[]{
                    m.getDate().toString(),
                    NUM.format(m.getWeight()),
                    NUM.format(m.getBodyFatMass()),
                    NUM.format(m.getBodyFatPercent()) + "%",
                    NUM.format(m.getMuscleMass())
            });
        }
    }

    private void updateBodyChart() {
        List<Measurement> sorted = new ArrayList<>(measurements);
        sorted.sort(Comparator.comparing(Measurement::getDate));
        List<LocalDate> dates = new ArrayList<>();
        double[] values = new double[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) {
            Measurement m = sorted.get(i);
            dates.add(m.getDate());
            values[i] = switch (bodyMetric) {
                case WEIGHT -> m.getWeight();
                case BODY_FAT_MASS -> m.getBodyFatMass();
                case BODY_FAT_PCT -> m.getBodyFatPercent();
                case MUSCLE_MASS -> m.getMuscleMass();
            };
        }
        String name = switch (bodyMetric) {
            case WEIGHT -> "Weight (kg)";
            case BODY_FAT_MASS -> "Body Fat Mass (kg)";
            case BODY_FAT_PCT -> "Body Fat (%)";
            case MUSCLE_MASS -> "Muscle Mass (kg)";
        };
        bodyChart.setSeries(dates, values, name);
    }

    // click a day - edit that day's workout or add one on it
    private void onCalendarDay(LocalDate date) {
        Session existing = null;
        for (Session s : sessions) {
            if (s.getDate().equals(date)) { existing = s; break; } // first one on that day
        }
        if (existing != null) {
            Session edited = new AddWorkoutDialog(this, sessions, latestBodyweight()).showDialog(existing);
            if (edited == null) return;
            sessions.set(sessions.indexOf(existing), edited);
            saveAndRefresh(edited);
            selectView();
        } else {
            Session workout = new AddWorkoutDialog(this, sessions, latestBodyweight()).showBlankOn(date);
            if (workout == null) return;
            sessions.add(workout);
            saveAndRefresh(workout);
            selectView();
        }
    }

    private void updateHistoryChart() {
        String exercise = historyExercise;
        historyExerciseButton.setText(exercise == null ? "Choose exercise…" : exercise);
        if (exercise == null) {
            historyChart.clear();
            historyImage.setIcon(null);
            historyImage.setText("");
            return;
        }
        ImageIcon image = ExerciseImages.thumbnail(exercise, 128);
        historyImage.setIcon(image);
        historyImage.setText(image == null ? "(no image)" : null);
        List<History.DataPoint> points = History.forExercise(sessions, exercise);
        List<LocalDate> dates = new ArrayList<>();
        List<Double> valueList = new ArrayList<>();
        for (History.DataPoint p : points) {
            Double value = switch (historyMetric) {
                case ONE_RM -> p.oneRepMax();
                case MAX_WEIGHT -> p.maxWeight();
                case MAX_REPS -> (double) p.maxReps();
                case RELATIVE_1RM -> {
                    double bw = bodyweightAt(p.date());
                    yield bw > 0 ? p.oneRepMax() / bw : null; // skip points with no bodyweight
                }
            };
            if (value == null) continue;
            dates.add(p.date());
            valueList.add(value);
        }
        double[] values = new double[valueList.size()];
        for (int i = 0; i < values.length; i++) values[i] = valueList.get(i);

        String metricName = switch (historyMetric) {
            case ONE_RM -> "Estimated 1RM (kg)";
            case RELATIVE_1RM -> "Relative 1RM (× bodyweight)";
            case MAX_WEIGHT -> "Max Weight (kg)";
            case MAX_REPS -> "Max Reps";
        };
        historyChart.setSeries(dates, values, exercise + " — " + metricName);
    }

    /** Bodyweight on a date: the most recent measurement on or before it, or the
     *  earliest available if none precede it, or 0 if there are no measurements. */
    private double bodyweightAt(LocalDate date) {
        Measurement best = null;
        for (Measurement m : measurements) {
            if (!m.getDate().isAfter(date) && (best == null || m.getDate().isAfter(best.getDate()))) {
                best = m;
            }
        }
        if (best == null) {
            for (Measurement m : measurements) {
                if (best == null || m.getDate().isBefore(best.getDate())) best = m;
            }
        }
        return best == null ? 0 : best.getWeight();
    }

    // --- shared data + table helpers ---------------------------------------

    // save + redraw, keep the given workout selected
    private void saveAndRefresh(Session toSelect) {
        saveSessions();
        refreshWorkouts();
        refreshHistory();
        int index = sessions.indexOf(toSelect);
        if (index >= 0) workoutsTable.setRowSelectionInterval(index, index);
    }

    private void saveSessions() {
        try {
            repo.save(sessions);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not save workouts: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveFormats() {
        try {
            formatRepo.save(formats);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not save formats: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Rebuilds the workouts table. Row order matches {@code sessions} order. */
    private void refreshWorkouts() {
        sessions.sort(Comparator.comparing(Session::getDate).reversed());
        workoutsModel.setRowCount(0);
        for (Session s : sessions) {
            workoutsModel.addRow(new Object[]{
                    s.getDate().toString(),
                    s.getName(),
                    String.valueOf(s.getLifts().size()),
                    String.valueOf(s.setCount()),
                    NUM.format(s.totalVolume())
            });
        }
        showLiftsFor(workoutsTable.getSelectedRow());
    }

    private void showLiftsFor(int workoutRow) {
        liftsModel.setRowCount(0);
        if (workoutRow < 0 || workoutRow >= sessions.size()) return;
        for (Lift lift : sessions.get(workoutRow).getLifts()) {
            int setNumber = 1;
            for (WorkoutSet w : lift.getSets()) {
                liftsModel.addRow(new Object[]{
                        setNumber == 1 ? lift.getExercise() : "",  // show name once per lift
                        String.valueOf(setNumber),
                        NUM.format(w.getWeight()),
                        String.valueOf(w.getReps()),
                        NUM.format(w.volume())
                });
                setNumber++;
            }
        }
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message, "No selection", JOptionPane.INFORMATION_MESSAGE);
    }

    private static DefaultTableModel readOnlyModel(Object... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    /**
     * A table with taller rows, a bold header, cell padding, and the given
     * columns right-aligned (for numbers). Keeps the look-and-feel's own
     * row striping by reusing its renderer and only adjusting alignment.
     */
    private static JTable styledTable(DefaultTableModel model, Set<Integer> rightAlignedColumns) {
        JTable table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (c instanceof JLabel) {
                    JLabel label = (JLabel) c;
                    label.setHorizontalAlignment(
                            rightAlignedColumns.contains(column) ? SwingConstants.RIGHT : SwingConstants.LEFT);
                    label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        };
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowGrid(true);
        table.setGridColor(Theme.GRID);
        table.setIntercellSpacing(new Dimension(1, 1));
        return table;
    }

    private static JPanel titledScroll(String title, Component view) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(new JScrollPane(view), BorderLayout.CENTER);
        return panel;
    }
}
