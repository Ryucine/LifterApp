package lifter.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/** A pie chart with a side legend, e.g. sets per body part. */
public class PieChartPanel extends JPanel {
    // Distinct, readable-on-dark colors; cycles if there are more slices.
    private static final Color[] PALETTE = {
            new Color(0x4A90D9), new Color(0xE08E45), new Color(0x67B36A),
            new Color(0xB668C4), new Color(0xE0C84A), new Color(0x49B5C0),
            new Color(0xD9614F), new Color(0x8C7BD8), new Color(0xD98CB3),
            new Color(0x9AA0A6)
    };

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

        int total = 0;
        for (int v : values) total += v;
        FontMetrics fm = g.getFontMetrics();
        if (total == 0) {
            String msg = "No sets in this window.";
            g.setColor(fg);
            g.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            return;
        }

        int top = 40;
        int size = Math.min(w / 2 - 30, h - top - 20);
        if (size < 40) size = Math.max(40, Math.min(w, h) - top - 20);
        int pieX = 24;
        int pieY = top + Math.max(0, (h - top - 20 - size) / 2);

        // pie
        double start = 90; // start at top
        for (int i = 0; i < values.length; i++) {
            double sweep = -360.0 * values[i] / total; // clockwise
            g.setColor(PALETTE[i % PALETTE.length]);
            g.fillArc(pieX, pieY, size, size, (int) Math.round(start), (int) Math.round(sweep));
            start += sweep;
        }

        // legend
        int lx = pieX + size + 28;
        int ly = top + 6;
        int box = fm.getAscent();
        for (int i = 0; i < labels.size(); i++) {
            int pct = (int) Math.round(100.0 * values[i] / total);
            g.setColor(PALETTE[i % PALETTE.length]);
            g.fillRect(lx, ly - box + 2, box, box);
            g.setColor(fg);
            g.drawString(labels.get(i) + ":  " + values[i] + " sets  (" + pct + "%)", lx + box + 8, ly + 1);
            ly += fm.getHeight() + 6;
        }
    }
}
