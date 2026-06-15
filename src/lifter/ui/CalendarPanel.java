package lifter.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A month calendar that marks workout days with a dot (larger for more volume),
 * writes that day's volume on the cell, and lets you click a day to act on it.
 */
public class CalendarPanel extends JPanel {
    private static final String[] WEEKDAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private YearMonth month = YearMonth.now();
    private Map<LocalDate, Double> volumes = Map.of();
    private double maxVolume = 0;
    private Consumer<LocalDate> onDayClick;

    // grid geometry from the last paint, for hit-testing clicks
    private int gridTop, cellW, cellH, firstDow, daysInMonth;

    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);

    public CalendarPanel() {
        setLayout(new BorderLayout(0, 6));

        JButton prev = new JButton("<");
        prev.addActionListener(e -> { month = month.minusMonths(1); updateHeader(); repaint(); });
        JButton next = new JButton(">");
        next.addActionListener(e -> { month = month.plusMonths(1); updateHeader(); repaint(); });
        monthLabel.setFont(monthLabel.getFont().deriveFont(Font.BOLD));

        JPanel header = new JPanel(new BorderLayout());
        header.add(prev, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);

        JComponent grid = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                paintGrid((Graphics2D) g, getWidth(), getHeight());
            }
        };
        grid.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                LocalDate date = dateAt(e.getX(), e.getY());
                if (date != null && onDayClick != null) onDayClick.accept(date);
            }
        });

        add(header, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
        updateHeader();
    }

    public void setVolumes(Map<LocalDate, Double> volumes) {
        this.volumes = volumes;
        this.maxVolume = volumes.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        repaint();
    }

    /** Called with the clicked date (whether or not it has a workout). */
    public void setOnDayClick(Consumer<LocalDate> onDayClick) {
        this.onDayClick = onDayClick;
    }

    private void updateHeader() {
        monthLabel.setText(month.format(MONTH_FMT));
    }

    /** Map a pixel in the grid to a date in the current month, or null. */
    private LocalDate dateAt(int px, int py) {
        if (cellW <= 0 || cellH <= 0 || py < gridTop) return null;
        int col = px / cellW;
        int row = (py - gridTop) / cellH;
        if (col < 0 || col > 6 || row < 0) return null;
        int day = row * 7 + col - (firstDow - 1) + 1;
        if (day < 1 || day > daysInMonth) return null;
        return month.atDay(day);
    }

    private void paintGrid(Graphics2D g, int w, int h) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        Color fg = getForeground();
        Font small = getFont().deriveFont(getFont().getSize2D() - 2f);

        int cols = 7;
        int headerH = fm.getHeight() + 6;
        firstDow = month.atDay(1).getDayOfWeek().getValue(); // Mon=1..Sun=7
        daysInMonth = month.lengthOfMonth();
        int cellsCount = (firstDow - 1) + daysInMonth;
        int rows = Math.max(1, (int) Math.ceil(cellsCount / 7.0));

        cellW = w / cols;
        gridTop = headerH;
        cellH = (h - gridTop) / rows;
        if (cellW < 10 || cellH < 10) return;

        // weekday headers
        g.setColor(fg);
        for (int c = 0; c < cols; c++) {
            String d = WEEKDAYS[c];
            g.drawString(d, c * cellW + (cellW - fm.stringWidth(d)) / 2, fm.getAscent());
        }

        // cell separators (grid)
        g.setColor(Theme.GRID);
        for (int c = 0; c <= cols; c++) {
            int x = Math.min(c * cellW, cols * cellW - 1);
            g.drawLine(x, gridTop, x, gridTop + rows * cellH);
        }
        for (int r = 0; r <= rows; r++) {
            g.drawLine(0, gridTop + r * cellH, cols * cellW, gridTop + r * cellH);
        }

        LocalDate today = LocalDate.now();
        for (int day = 1; day <= daysInMonth; day++) {
            int index = (firstDow - 1) + (day - 1);
            int col = index % 7;
            int row = index / 7;
            int cellX = col * cellW;
            int cellY = gridTop + row * cellH;
            int cx = cellX + cellW / 2;
            int cy = cellY + cellH / 2;

            LocalDate date = month.atDay(day);
            Double vol = volumes.get(date);
            if (vol != null && vol > 0) {
                int min = 6;
                int max = Math.max(min + 2, Math.min(cellW, cellH) / 2 - 10);
                double frac = maxVolume > 0 ? vol / maxVolume : 1.0;
                int r = (int) Math.round(min + frac * (max - min));
                g.setColor(Theme.ACCENT);
                g.fillOval(cx - r, cy - r, r * 2, r * 2);

                // volume in kg, near the top of the cell
                g.setFont(small);
                g.setColor(fg);
                String kg = String.format("%,d kg", Math.round(vol));
                FontMetrics sfm = g.getFontMetrics();
                g.drawString(kg, cx - sfm.stringWidth(kg) / 2, cellY + sfm.getAscent() + 4);
                g.setFont(getFont());
            }

            // day number, centered in the cell; today highlighted
            String num = String.valueOf(day);
            g.setColor(date.equals(today) ? Color.WHITE : fg);
            g.drawString(num, cx - fm.stringWidth(num) / 2, cy + fm.getAscent() / 2 - 1);
        }
    }
}
