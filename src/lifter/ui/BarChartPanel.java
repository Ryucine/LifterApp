package lifter.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.util.List;

/** A horizontal bar chart with a labeled dashed line marking the average. */
public class BarChartPanel extends JPanel {
    private static final Color AVG = new Color(0xE0C84A);

    private List<String> labels = List.of();
    private int[] values = new int[0];
    private String title = "";

    public void setData(String title, List<String> labels, int[] values) {
        this.title = title;
        this.labels = labels;
        this.values = values;
        repaint();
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
        int total = 0;
        int max = 0;
        for (int v : values) { total += v; max = Math.max(max, v); }
        if (values.length == 0 || max == 0) {
            String msg = "No sets in this window.";
            g.setColor(fg);
            g.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            return;
        }

        int left = 120;
        int right = 44;
        int top = 40;
        int bottom = 24;
        int plotW = w - left - right;
        int plotH = h - top - bottom;
        if (plotW < 20 || plotH < 20) return;

        int n = values.length;
        double avg = (double) total / n;
        int rowH = plotH / n;
        int barH = Math.min(rowH - 8, 28);

        for (int i = 0; i < n; i++) {
            int y = top + i * rowH + (rowH - barH) / 2;
            int bw = (int) ((double) values[i] / max * plotW);
            g.setColor(Theme.ACCENT);
            g.fillRect(left, y, bw, barH);

            g.setColor(fg);
            String lab = labels.get(i);
            g.drawString(lab, left - 8 - fm.stringWidth(lab), y + barH / 2 + fm.getAscent() / 2 - 1);
            String val = String.valueOf(values[i]);
            g.drawString(val, left + bw + 6, y + barH / 2 + fm.getAscent() / 2 - 1);
        }

        // average line (vertical, dashed) + label
        int ax = left + (int) (avg / max * plotW);
        Stroke old = g.getStroke();
        g.setColor(AVG);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{6, 4}, 0));
        g.drawLine(ax, top, ax, top + plotH);
        g.setStroke(old);
        String avgLabel = String.format("avg %.1f", avg);
        int alx = Math.min(ax + 4, w - right - fm.stringWidth(avgLabel));
        g.drawString(avgLabel, Math.max(left, alx), top - 6);
    }
}
