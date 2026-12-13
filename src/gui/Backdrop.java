package gui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.util.Random;

/** Latar belakang jendela: gradasi malam + cahaya nebula + bintang-bintang. */
final class Backdrop extends JPanel {

    private final float[][] stars = new float[110][4]; // x, y (0..1), ukuran, alpha

    Backdrop(LayoutManager layout) {
        super(layout);
        Random rnd = new Random(7);
        for (float[] s : stars) {
            s[0] = rnd.nextFloat();
            s[1] = rnd.nextFloat();
            s[2] = 1f + rnd.nextFloat() * 1.8f;
            s[3] = 0.25f + rnd.nextFloat() * 0.65f;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        g2.setPaint(new GradientPaint(0, 0, Theme.BG_TOP, w, h, Theme.BG_BOTTOM));
        g2.fillRect(0, 0, w, h);

        glow(g2, w * 0.85f, h * 0.05f, Math.max(w, h) * 0.55f, new Color(139, 92, 246, 70));
        glow(g2, w * 0.05f, h * 0.95f, Math.max(w, h) * 0.50f, new Color(34, 211, 238, 45));

        for (float[] s : stars) {
            g2.setColor(new Color(1f, 1f, 1f, s[3]));
            g2.fillOval((int) (s[0] * w), (int) (s[1] * h), (int) s[2], (int) s[2]);
        }
        g2.dispose();
    }

    private static void glow(Graphics2D g2, float cx, float cy, float radius, Color c) {
        Color transparan = new Color(c.getRed(), c.getGreen(), c.getBlue(), 0);
        g2.setPaint(new RadialGradientPaint(cx, cy, radius,
                new float[]{0f, 1f}, new Color[]{c, transparan}));
        g2.fillRect(0, 0, (int) (cx + radius), (int) (cy + radius) + 1);
    }
}
