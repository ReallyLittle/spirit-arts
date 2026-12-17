import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Renders the README art (banner, technique grid, items) and the mod icon from the mod's own textures. Run from the repo root. */
public class ReadmeArt {
    static final String T = "src/main/resources/assets/spiritarts/textures/";
    static final Color BG0 = new Color(0x0B0712), BG1 = new Color(0x1C0F2E), ACCENT = new Color(0xB45CFF), RED = new Color(0xE0404A);

    public static void main(String[] a) throws IOException {
        banner();
        techniques();
        items();
        icon();
    }

    static BufferedImage tex(String p) throws IOException {
        if (p.equals("FINGER")) return sprite(FINGER);
        if (p.equals("HAND")) return sprite(HAND);
        return ImageIO.read(new File(T + p));
    }

    /** 16x16 pixel sprites for the README: '.' clear, other letters from PALETTE. */
    static final String[] FINGER = {
            "................", ".............KK.", "............KKK.", "...........KKK..",
            "..........SKK...", ".........SSS....", "........sSSs....", ".......SSSS.....",
            "......SSSs......", ".....sSSS.......", "....SSSSs.......", "...SSSSS........",
            "..sSSSS.........", "..SSSS..........", "..RRR...........", "................"};
    static final String[] HAND = {
            "................", ".....W.W.W......", ".....W.W.W.W....", ".....W.W.W.W....",
            ".....WWWWWWW....", "..W..WWWWWWW....", "..WW.WWKWWWW....", "...WWWWKWWWW....",
            "....WWWKWWWW....", "....WWWWWWW.....", ".....WWWWW......", ".....WWWWW......",
            ".....WKWKW......", ".....WWWWW......", "................", "................"};

    static BufferedImage sprite(String[] rows) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = switch (rows[y].charAt(x)) {
                case 'S' -> 0xFF6E5646; case 's' -> 0xFF4A3A30; case 'K' -> 0xFF141216; case 'R' -> 0xFF6A1A1A;
                case 'W' -> 0xFFC9C4CF; default -> 0;
            };
            img.setRGB(x, y, c);
        }
        return img;
    }

    static Graphics2D g(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }

    static void backdrop(Graphics2D g, int w, int h, float cx, float cy) {
        g.setPaint(new GradientPaint(0, 0, BG0, 0, h, BG1));
        g.fillRect(0, 0, w, h);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(w * cx, h * cy), Math.max(w, h) * 0.55f,
                new float[]{0f, 1f}, new Color[]{new Color(180, 92, 255, 70), new Color(180, 92, 255, 0)}));
        g.fillRect(0, 0, w, h);
        java.util.Random r = new java.util.Random(3);
        for (int i = 0; i < 260; i++) { // drifting cursed-energy specks
            int x = r.nextInt(w), y = r.nextInt(h), s = 1 + r.nextInt(3);
            g.setColor(new Color(200, 150, 255, 30 + r.nextInt(90)));
            g.fillRect(x, y, s, s);
        }
    }

    static Font font(int style, int size) { return new Font("Segoe UI", style, size); }

    static void centered(Graphics2D g, String s, int cx, int y) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }

    static void banner() throws IOException {
        int w = 1280, h = 400;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g(img);
        backdrop(g, w, h, 0.5f, 0.42f);
        g.setFont(font(Font.BOLD, 112));
        g.setColor(new Color(0, 0, 0, 140));
        centered(g, "SPIRIT ARTS", w / 2 + 4, 178);
        g.setPaint(new GradientPaint(0, 80, Color.WHITE, 0, 180, new Color(0xD8B4FF)));
        centered(g, "SPIRIT ARTS", w / 2, 174);
        g.setFont(font(Font.PLAIN, 28));
        g.setColor(new Color(0xCFC2E6));
        centered(g, "Cursed techniques, domain expansions and Black Flash for Minecraft", w / 2, 224);
        String[] icons = {"gui/sprites/icon/technique/spatial_manipulation.png", "gui/sprites/icon/technique/fever_jackpot.png",
                "gui/sprites/icon/technique/straw_doll.png", "gui/sprites/icon/technique/mahoragas_wheel.png",
                "HAND", "FINGER"};
        int size = 64, gap = 36, total = icons.length * size + (icons.length - 1) * gap, x = (w - total) / 2;
        for (String i : icons) {
            g.setColor(new Color(255, 255, 255, 18));
            g.fillRoundRect(x - 10, 262, size + 20, size + 20, 18, 18);
            g.drawImage(tex(i), x, 272, size, size, null);
            x += size + gap;
        }
        g.setFont(font(Font.BOLD, 18));
        g.setColor(ACCENT);
        centered(g, "FABRIC  ·  1.21.1  ·  JUJUTSU KAISEN FAN MOD", w / 2, 384);
        ImageIO.write(img, "png", new File("docs/images/banner.png"));
    }

    static void techniques() throws IOException {
        String[][] t = {
                {"gui/sprites/icon/technique/spatial_manipulation.png", "Spatial Manipulation", "Infinity, Blue, Red, Hollow Purple|and the Sensory Void domain"},
                {"gui/sprites/icon/technique/fever_jackpot.png", "Fever Jackpot", "Shutter Strike, Express Line|and the Idle Death Gamble domain"},
                {"gui/sprites/icon/technique/straw_doll.png", "Straw Doll", "Hammer and nails, and Resonance|that hurts through the doll"},
                {"gui/sprites/icon/technique/mahoragas_wheel.png", "Mahoraga's Wheel", "Turn the wheel and adapt to|anything that hurts you"},
                {"HAND", "Idle Transfiguration", "Soul Grab, Reshape, Self-Transfiguration|and a domain full of hands"},
                {"FINGER", "Vessel", "Start as Yuji, eat Sukuna's fingers,|grow into Sukuna"}};
        int cols = 3, cw = 400, ch = 150, pad = 20, w = cols * cw + (cols + 1) * pad, h = 2 * ch + 3 * pad;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g(img);
        backdrop(g, w, h, 0.5f, 0.5f);
        for (int i = 0; i < t.length; i++) {
            int x = pad + (i % cols) * (cw + pad), y = pad + (i / cols) * (ch + pad);
            g.setColor(new Color(255, 255, 255, 16));
            g.fillRoundRect(x, y, cw, ch, 22, 22);
            g.setColor(new Color(180, 92, 255, 90));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(x, y, cw, ch, 22, 22);
            g.drawImage(tex(t[i][0]), x + 22, y + 35, 80, 80, null);
            g.setColor(Color.WHITE);
            g.setFont(font(Font.BOLD, 26));
            g.drawString(t[i][1], x + 122, y + 68);
            g.setColor(new Color(0xBFB3D6));
            g.setFont(font(Font.PLAIN, 16));
            String[] lines = t[i][2].split("\\|");
            for (int l = 0; l < lines.length; l++) g.drawString(lines[l], x + 122, y + 96 + l * 21);
        }
        ImageIO.write(img, "png", new File("docs/images/techniques.png"));
    }

    static void items() throws IOException {
        String[][] it = {{"FINGER", "Cursed Finger"}, {"item/blindfold.png", "Blindfold"},
                {"item/straw_doll.png", "Straw Doll"}, {"item/nail.png", "Nail"}, {"item/blood_nail.png", "Blood Nail"},
                {"item/wheel_seal.png", "Wheel Seal"}};
        int cell = 180, w = it.length * cell, h = 220;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g(img);
        backdrop(g, w, h, 0.5f, 0.4f);
        for (int i = 0; i < it.length; i++) {
            int cx = i * cell + cell / 2;
            g.setColor(new Color(255, 255, 255, 16));
            g.fillRoundRect(cx - 60, 28, 120, 120, 18, 18);
            g.drawImage(tex(it[i][0]), cx - 48, 40, 96, 96, null);
            g.setColor(Color.WHITE);
            g.setFont(font(Font.BOLD, 18));
            centered(g, it[i][1], cx, 182);
        }
        ImageIO.write(img, "png", new File("docs/images/items.png"));
    }

    static void icon() throws IOException {
        int s = 128;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g(img);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(s / 2f, s / 2f), s * 0.7f, new float[]{0f, 1f},
                new Color[]{new Color(0x3A1D5C), BG0}));
        g.fillRoundRect(0, 0, s, s, 28, 28);
        g.setColor(new Color(180, 92, 255, 160));
        g.setStroke(new BasicStroke(4f));
        g.drawRoundRect(2, 2, s - 4, s - 4, 26, 26);
        g.drawImage(tex("gui/sprites/icon/ability/hollow_purple.png"), 16, 16, 96, 96, null);
        ImageIO.write(img, "png", new File("src/main/resources/assets/spiritarts/icon.png"));
    }
}
