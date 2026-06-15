package lifter.ui;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.util.Enumeration;

/**
 * Applies a modern dark look (with blue accents) using the JDK's built-in
 * Nimbus look-and-feel — no external libraries. The dark palette must be
 * installed before the look-and-feel is set so Nimbus derives its colors
 * from it.
 */
public final class Theme {
    private Theme() {}

    /** A subtle line color for table gridlines, reused by the tables. */
    public static final Color GRID = new Color(0x3A, 0x42, 0x4F);

    /** Blue accent used for selection, focus, and section titles. */
    public static final Color ACCENT = new Color(0x4A, 0x90, 0xD9);

    /** Default font — change these to set the startup font. */
    public static final String DEFAULT_FONT_FAMILY = "Malgun Gothic";
    public static final int DEFAULT_FONT_SIZE = 14;
    public static final boolean DEFAULT_FONT_BOLD = true;

    public static void apply() {
        installDarkPalette();
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // If Nimbus is unavailable, the default look-and-feel still works fine.
        }
        applyFont(DEFAULT_FONT_FAMILY, DEFAULT_FONT_SIZE, DEFAULT_FONT_BOLD);
    }

    /** Sets the UI font everywhere. Safe to call again at runtime, followed
     *  by a refresh of open windows (see MainWindow#applyFont). */
    public static void applyFont(String family, int size, boolean bold) {
        FontUIResource font = new FontUIResource(family, bold ? Font.BOLD : Font.PLAIN, size);
        // Nimbus derives many fonts (menus, selected/highlighted states) from
        // this base key, so set it as well as every explicit *.font entry.
        UIManager.put("defaultFont", font);
        for (Enumeration<Object> keys = UIManager.getDefaults().keys(); keys.hasMoreElements(); ) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, font);
            }
        }
    }

    private static void installDarkPalette() {
        UIManager.put("control", new Color(0x25, 0x2B, 0x33));            // panels / buttons (blue-tinted)
        UIManager.put("info", new Color(0x25, 0x2B, 0x33));              // tooltips
        UIManager.put("nimbusBase", new Color(0x1C, 0x27, 0x33));        // headers, scrollbars (dark blue)
        UIManager.put("nimbusBlueGrey", new Color(0x2A, 0x37, 0x44));   // borders, controls (blue-grey)
        UIManager.put("nimbusLightBackground", new Color(0x22, 0x2A, 0x36)); // text fields, table cells
        UIManager.put("text", new Color(0xE6, 0xE8, 0xEB));             // foreground text
        UIManager.put("nimbusSelectionBackground", new Color(0x2F, 0x6F, 0xB0)); // selection (blue)
        UIManager.put("nimbusSelectedText", new Color(0xFF, 0xFF, 0xFF));
        UIManager.put("nimbusFocus", ACCENT);                            // focus ring (bright blue)
        UIManager.put("nimbusBorders", new Color(0x35, 0x42, 0x4F));
        UIManager.put("nimbusDisabledText", new Color(0x80, 0x86, 0x90));
        UIManager.put("nimbusScrollBar", new Color(0x2A, 0x37, 0x44));
        UIManager.put("scrollbar", new Color(0x2A, 0x37, 0x44));
        UIManager.put("menu", new Color(0x25, 0x2B, 0x33));
        UIManager.put("TitledBorder.titleColor", ACCENT);               // blue section titles
    }
}
