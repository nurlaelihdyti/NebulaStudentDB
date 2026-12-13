package gui;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Tombol bergradasi dengan sudut membulat, efek hover, dan tampilan "mati" saat disabled. */
final class NebulaButton extends JButton {

    private final Color base;
    private boolean hover;

    NebulaButton(String text, Color base) {
        super(text);
        this.base = base;
        setFont(Theme.font(java.awt.Font.BOLD, 13f));
        setForeground(Color.WHITE);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setBorder(new EmptyBorder(10, 20, 10, 20));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        setForeground(b ? Color.WHITE : new Color(0x8A93B8));
        setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color top;
        if (!isEnabled()) {
            top = new Color(0x2A3160);
        } else if (getModel().isPressed()) {
            top = base.darker();
        } else if (hover) {
            top = base.brighter();
        } else {
            top = base;
        }
        Color bottom = isEnabled() ? top.darker() : new Color(0x222850);

        g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), bottom));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
        g2.dispose();

        super.paintComponent(g); // menggambar teks
    }
}
