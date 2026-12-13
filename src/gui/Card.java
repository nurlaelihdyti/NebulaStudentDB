package gui;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** Panel "kartu" semi-transparan dengan sudut membulat dan garis tepi halus. */
final class Card extends JPanel {

    Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(16, 18, 16, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(19, 26, 58, 225));
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
        g2.setColor(new Color(255, 255, 255, 28));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
        g2.dispose();
    }
}
