package com.liftr.share;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/**
 * Draws the 1200 x 630 progress card (the size WhatsApp, Discord, Reddit and X use
 * for link previews). Drawn on the server so the preview works in apps that don't
 * run JavaScript, and so nobody can put their own picture behind a share link.
 */
@Component
public class ShareCardRenderer {

    static final int W = 1200, H = 630;
    private static final Color DEEP = new Color(0x064e3b), BRAND = new Color(0x047857), MINT = new Color(0x6ee7b7);
    private static final Color WHITE = Color.WHITE, SOFT = new Color(255, 255, 255, 190), FAINT = new Color(255, 255, 255, 28);
    private static final Color[] TONES = {new Color(0xfb923c), new Color(0x818cf8), new Color(0x22d3ee), new Color(0xfbbf24)};

    /** Fonts load on the first card, so a font problem can never stop the app from starting. */
    private static final class Fonts {
        static final Font REGULAR = load("Poppins-Regular.ttf");
        static final Font SEMI = load("Poppins-SemiBold.ttf");
        static final Font BOLD = load("Poppins-Bold.ttf");
    }

    public byte[] png(ShareCard c) {
        Font regular = Fonts.REGULAR, semi = Fonts.SEMI, bold = Fonts.BOLD;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g.setPaint(new GradientPaint(0, 0, DEEP, W, H, BRAND));
            g.fillRect(0, 0, W, H);
            g.setColor(FAINT); // two soft circles for depth, like the dashboard's green panel
            g.fill(new Ellipse2D.Double(760, -260, 640, 640));
            g.fill(new Ellipse2D.Double(-180, 430, 420, 420));

            // Logo
            g.setColor(WHITE);
            g.fill(new RoundRectangle2D.Double(72, 64, 52, 52, 16, 16));
            g.setColor(BRAND);
            g.setFont(bold.deriveFont(32f));
            centre(g, "L", 98, 102);
            g.setColor(WHITE);
            g.setFont(bold.deriveFont(28f));
            g.drawString("LIFTR", 140, 100);
            g.setColor(MINT);
            g.drawString(" AI", 140 + g.getFontMetrics().stringWidth("LIFTR"), 100);

            // Heading
            g.setColor(SOFT);
            g.setFont(semi.deriveFont(28f));
            g.drawString(fit(g, c.heading(), 640), 72, 190);
            g.setColor(WHITE);
            g.setFont(bold.deriveFont(76f));
            g.drawString("Level " + c.level(), 68, 278);
            g.setColor(MINT);
            g.setFont(semi.deriveFont(36f));
            g.drawString(fit(g, c.levelTitle(), 640), 72, 332);

            // Level ring
            int cx = 940, cy = 250, r = 150;
            g.setStroke(new BasicStroke(26, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 255, 255, 45));
            g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            double share = c.levelSpan() <= 0 ? 0 : Math.min(1, (double) c.levelXp() / c.levelSpan());
            if (share > 0) {
                g.setColor(MINT);
                g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 90, -360 * Math.max(share, 0.02), Arc2D.OPEN));
            }
            g.setColor(WHITE);
            g.setFont(bold.deriveFont(72f));
            centre(g, String.format("%,d", c.xp()), cx, cy + 18);
            g.setColor(SOFT);
            g.setFont(semi.deriveFont(24f));
            centre(g, "total XP", cx, cy + 58);

            // Stat tiles
            String[][] stats = {
                    {c.dayStreak() + (c.dayStreak() == 1 ? " day" : " days"), "streak"},
                    {String.valueOf(c.workouts()), c.workouts() == 1 ? "workout" : "workouts"},
                    {String.valueOf(c.records()), "personal records"},
                    {c.badgesEarned() + "/" + c.badgesTotal(), "badges"}};
            int tileW = 246, gap = 18, x = 72, y = 408;
            for (int i = 0; i < stats.length; i++) {
                int tx = x + i * (tileW + gap);
                g.setColor(new Color(255, 255, 255, 30));
                g.fill(new RoundRectangle2D.Double(tx, y, tileW, 120, 24, 24));
                g.setColor(TONES[i]);
                g.fill(new RoundRectangle2D.Double(tx, y, tileW, 8, 8, 8));
                g.fillRect(tx, y + 4, tileW, 4);
                g.setColor(WHITE);
                g.setFont(bold.deriveFont(40f));
                g.drawString(fit(g, stats[i][0], tileW - 40), tx + 22, y + 70);
                g.setColor(SOFT);
                g.setFont(regular.deriveFont(21f));
                g.drawString(stats[i][1], tx + 22, y + 102);
            }

            g.setColor(SOFT);
            g.setFont(regular.deriveFont(22f));
            g.drawString("Track food, workouts, water and weight with an AI coach", 72, 584);
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void centre(Graphics2D g, String s, int cx, int baseline) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }

    /** Shortens text with "…" so a long name never runs into the ring. */
    private static String fit(Graphics2D g, String s, int maxWidth) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= maxWidth) return s;
        String t = s;
        while (t.length() > 1 && fm.stringWidth(t + "…") > maxWidth) t = t.substring(0, t.length() - 1);
        return t.strip() + "…";
    }

    private static Font load(String file) {
        try (InputStream in = ShareCardRenderer.class.getResourceAsStream("/fonts/" + file)) {
            if (in == null) throw new IllegalStateException("Missing font " + file);
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException e) {
            throw new IllegalStateException("Could not load font " + file, e);
        }
    }
}
