package lifter.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** A simple line chart: dates along the x-axis, one numeric series on the y. */
public class ChartPanel extends JPanel {
    private static final DateTimeFormatter X_FMT = DateTimeFormatter.ofPattern("MM-dd");

    private List<LocalDate> dates = List.of();
    private double[] values = new double[0];
    private String title = "";

    public void setSeries(List<LocalDate> dates, double[] values, String title) {
        this.dates = dates;
        this.values = values;
        this.title = title;
        repaint();
    }

    public void clear() {
        setSeries(List.of(), new double[0], "");
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        Color fg = getForeground();

        if (!title.isEmpty()) {
            g.setColor(fg);
            g.setFont(getFont().deriveFont(Font.BOLD, getFont().getSize2D() + 2f));
            FontMetrics tm = g.getFontMetrics();
            g.drawString(title, (w - tm.stringWidth(title)) / 2, 24);
            g.setFont(getFont());
        }

        FontMetrics fm = g.getFontMetrics();
        if (values.length == 0) {
            String msg = "No data for this exercise yet.";
            g.setColor(fg);
            g.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            return;
        }

        int left = 64;
        int right = 24;
        int top = 40;
        int bottom = 48;
        int plotW = w - left - right;
        int plotH = h - top - bottom;
        if (plotW < 20 || plotH < 20) return;

        double min = values[0];
        double max = values[0];
        for (double v : values) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (min == max) { min -= 1; max += 1; }      // flat series: give it height
        double pad = (max - min) * 0.1;
        min -= pad;
        max += pad;
        if (min < 0) min = 0;

        // axes
        g.setColor(Theme.GRID);
        g.drawLine(left, top, left, top + plotH);
        g.drawLine(left, top + plotH, left + plotW, top + plotH);

        // horizontal gridlines + y labels
        int ticks = 4;
        for (int i = 0; i <= ticks; i++) {
            double val = min + (max - min) * i / ticks;
            int y = top + plotH - (int) ((val - min) / (max - min) * plotH);
            g.setColor(Theme.GRID);
            g.drawLine(left, y, left + plotW, y);
            g.setColor(fg);
            String lbl = formatValue(val);
            g.drawString(lbl, left - 8 - fm.stringWidth(lbl), y + fm.getAscent() / 2 - 1);
        }

        int n = values.length;
        int[] xs = new int[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; i++) {
            xs[i] = (n == 1) ? left + plotW / 2 : left + (int) ((double) i / (n - 1) * plotW);
            ys[i] = top + plotH - (int) ((values[i] - min) / (max - min) * plotH);
        }

        g.setColor(Theme.ACCENT);
        g.setStroke(new BasicStroke(2f));
        for (int i = 1; i < n; i++) g.drawLine(xs[i - 1], ys[i - 1], xs[i], ys[i]);
        for (int i = 0; i < n; i++) g.fillOval(xs[i] - 3, ys[i] - 3, 6, 6);

        // x labels (sparse so they don't overlap)
        g.setColor(fg);
        int step = Math.max(1, n / 8);
        for (int i = 0; i < n; i += step) {
            String lbl = dates.get(i).format(X_FMT);
            g.drawString(lbl, xs[i] - fm.stringWidth(lbl) / 2, top + plotH + fm.getAscent() + 6);
        }
    }

    private static String formatValue(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }
}
