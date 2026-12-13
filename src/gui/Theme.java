package gui;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/** Warna, font, dan pengaturan tampilan "Nebula" (tema gelap) yang dipakai semua komponen. */
final class Theme {

    static final Color BG_TOP = new Color(0x070A1E);
    static final Color BG_BOTTOM = new Color(0x1B1042);

    static final Color FIELD = new Color(0x0C1130);
    static final Color ROW_A = new Color(0x10173A);
    static final Color ROW_B = new Color(0x151D46);
    static final Color HEADER = new Color(0x1B2350);
    static final Color SELECTION = new Color(0x4C3FB8);
    static final Color LINE = new Color(0x2E3774);

    static final Color TEXT = new Color(0xE8EBFA);
    static final Color MUTED = new Color(0x8D96BC);

    static final Color CYAN = new Color(0x22D3EE);
    static final Color VIOLET = new Color(0x8B5CF6);
    static final Color GREEN = new Color(0x34D399);
    static final Color AMBER = new Color(0xFBBF24);
    static final Color RED = new Color(0xF87171);

    private static final Font BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font MONO = new Font("Consolas", Font.PLAIN, 12);

    private Theme() {
    }

    static Font font(int style, float size) {
        return BASE.deriveFont(style, size);
    }

    static Font mono(float size) {
        return MONO.deriveFont(Font.PLAIN, size);
    }

    /** Dipanggil sekali sebelum jendela dibuat (menggelapkan dialog JOptionPane). */
    static void install() {
        UIManager.put("OptionPane.background", new Color(0x131A3A));
        UIManager.put("Panel.background", new Color(0x131A3A));
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", font(Font.PLAIN, 14));
        UIManager.put("Button.disabledText", new Color(0x8A93B8));
    }
}
