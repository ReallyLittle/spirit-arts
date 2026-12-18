import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws every Spirit Arts texture pixel by pixel (no anti-aliasing), in vanilla's style: 1px dark outlines,
 * three-tone shading, light from the top left.
 *
 * <p>Run from the spirit-arts folder: {@code java tools/art/ArtGenerator.java [preview.png]}. The optional argument
 * writes an 8x preview sheet of everything drawn.
 */
public class ArtGenerator {
    static final Path TEXTURES = Path.of("src/main/resources/assets/spiritarts/textures");
    static final Path SPRITES = TEXTURES.resolve("gui/sprites");

    record Written(Path path, int w, int h) {}
    static final List<Written> WRITTEN = new ArrayList<>();
    static final List<Canvas> PREVIEW = new ArrayList<>();

    // ---------------------------------------------------------------- palette
    static int c(int rgb) { return 0xFF000000 | rgb; }
    static int c(int rgb, int alpha) { return (alpha << 24) | (rgb & 0xFFFFFF); }

    static final int OUTLINE = c(0x14101C);
    // Spirit energy blue
    static final int[] BLUE = { c(0x1B4F7A), c(0x2F86C8), c(0x4FB8FF), c(0xBFEBFF) };
    // "In the Zone" red
    static final int[] RED = { c(0x5E0A12), c(0xA8172A), c(0xE0303C), c(0xFF9A7A) };
    // Spatial violet
    static final int[] VIOLET = { c(0x24164F), c(0x40308F), c(0x6A5ACD), c(0xB9ADFF) };
    // Void black-purple
    static final int[] VOID = { c(0x0B0614), c(0x1D0F33), c(0x3A2066), c(0x8A4FFF) };
    static final int[] PURPLE = { c(0x2A0A40), c(0x5A1C8A), c(0xA040E8), c(0xE6C2FF) };
    static final int[] CYAN = { c(0x0F3E52), c(0x1F7FA6), c(0x5CCDF0), c(0xD6F7FF) };
    static final int[] GREY = { c(0x262626), c(0x4A4A4A), c(0x767676), c(0xA8A8A8) };

    // ---------------------------------------------------------------- canvas
    static final class Canvas {
        final int w, h;
        final int[] px;
        String name;

        Canvas(String name, int w, int h) { this.name = name; this.w = w; this.h = h; this.px = new int[w * h]; }

        void set(int x, int y, int col) { if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = col; }
        int get(int x, int y) { return (x < 0 || y < 0 || x >= w || y >= h) ? 0 : px[y * w + x]; }
        boolean opaque(int x, int y) { return (get(x, y) >>> 24) != 0; }

        void rect(int x, int y, int rw, int rh, int col) {
            for (int j = y; j < y + rh; j++) for (int i = x; i < x + rw; i++) set(i, j, col);
        }

        /** A 1px outline (4-neighbour) around everything drawn so far. */
        Canvas outline(int col) {
            int[] copy = px.clone();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                if ((copy[y * w + x] >>> 24) != 0) continue;
                boolean edge = false;
                int[][] n = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] d : n) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && (copy[ny * w + nx] >>> 24) != 0) edge = true;
                }
                if (edge) px[y * w + x] = col;
            }
            return this;
        }

        /** Draws a character map; '.' and ' ' are clear. */
        Canvas map(int ox, int oy, String[] rows, Object... pairs) {
            for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) {
                char ch = rows[y].charAt(x);
                for (int i = 0; i < pairs.length; i += 2) {
                    if ((Character) pairs[i] == ch) set(ox + x, oy + y, (Integer) pairs[i + 1]);
                }
            }
            return this;
        }
    }

    interface Shape { boolean in(double x, double y); }

    /** Fills a shape: top-left edges light, bottom-right edges dark, inside mid (tones = dark, mid, light). */
    static void bevel(Canvas cv, Shape s, int dark, int mid, int light) {
        for (int y = 0; y < cv.h; y++) for (int x = 0; x < cv.w; x++) {
            if (!s.in(x + .5, y + .5)) continue;
            boolean tl = !s.in(x - .5, y + .5) || !s.in(x + .5, y - .5);
            boolean br = !s.in(x + 1.5, y + .5) || !s.in(x + .5, y + 1.5);
            cv.set(x, y, br ? dark : tl ? light : mid);
        }
    }

    /** A shaded ball lit from the top left; tones dark..light (4). */
    static void sphere(Canvas cv, double cx, double cy, double r, int[] tones) {
        for (int y = 0; y < cv.h; y++) for (int x = 0; x < cv.w; x++) {
            double nx = (x + .5 - cx) / r, ny = (y + .5 - cy) / r, d2 = nx * nx + ny * ny;
            if (d2 > 1) continue;
            double nz = Math.sqrt(1 - d2);
            double l = (-nx - ny) * 0.55 + nz * 0.6;
            int t = l < 0.05 ? 0 : l < 0.45 ? 1 : l < 0.85 ? 2 : 3;
            cv.set(x, y, tones[t]);
        }
    }

    static void ring(Canvas cv, double cx, double cy, double r, double thick, int col) {
        for (int y = 0; y < cv.h; y++) for (int x = 0; x < cv.w; x++) {
            double d = Math.hypot(x + .5 - cx, y + .5 - cy);
            if (Math.abs(d - r) <= thick / 2) cv.set(x, y, col);
        }
    }

    static Shape hex(double cx, double cy, double r) {
        double half = r * Math.sqrt(3) / 2;
        return (x, y) -> {
            double dx = Math.abs(x - cx), dy = Math.abs(y - cy);
            return dx <= half && dy + dx / Math.sqrt(3) <= r;
        };
    }

    /** A flame/teardrop: round bottom centred at (cx, cy) with radius r, point at y = tip. */
    static Shape teardrop(double cx, double cy, double r, double tip) {
        return (x, y) -> {
            if (Math.hypot(x - cx, y - cy) <= r) return true;
            return y < cy && y >= tip && Math.abs(x - cx) <= r * (y - tip) / (cy - tip);
        };
    }

    // ---------------------------------------------------------------- output
    static void save(Canvas cv, Path file) throws IOException {
        BufferedImage img = new BufferedImage(cv.w, cv.h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, cv.w, cv.h, cv.px, 0, cv.w);
        Files.createDirectories(file.getParent());
        ImageIO.write(img, "png", file.toFile());
        WRITTEN.add(new Written(file, cv.w, cv.h));
        PREVIEW.add(cv);
        System.out.println("wrote " + file + " (" + cv.w + "x" + cv.h + ")");
    }

    static void text(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        System.out.println("wrote " + file);
    }

    static void sprite(String id, Canvas cv) throws IOException { save(cv, SPRITES.resolve(id + ".png")); }

    // ---------------------------------------------------------------- HUD
    static final String[] PIP = {
            "..o..o...",
            ".oLooLo..",
            ".oLmoLmo.",
            "..oLmmdo.",
            ".oLmmmmdo",
            ".oLmLLmdo",
            ".oLmLLmdo",
            "..ommmdo.",
            "...oooo..",
    };

    static Canvas pip(String name, int[] tones, boolean half) {
        Canvas cv = new Canvas(name, 9, 9);
        int emptyFill = c(0x2A2A3A), emptyDark = c(0x1A1A24), emptyLight = c(0x3C3C50);
        for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) {
            char ch = PIP[y].charAt(x);
            // Pips fill right to left like hunger, so a half pip keeps its right half lit.
            boolean lit = tones != null && (!half || x >= 4);
            int col = switch (ch) {
                case 'o' -> OUTLINE;
                case 'L' -> lit ? tones[3] : emptyLight;
                case 'm' -> lit ? tones[2] : emptyFill;
                case 'd' -> lit ? tones[1] : emptyDark;
                default -> 0;
            };
            cv.set(x, y, col);
        }
        return cv;
    }

    // ---------------------------------------------------------------- cursed talisman UI
    static final int LACQ_D = c(0x0E0707), LACQ = c(0x24120F), LACQ_L = c(0x3E1F19);
    static final int TGOLD_D = c(0x7A5418), TGOLD = c(0xC8962E), TGOLD_L = c(0xF0CC6A);
    static final int PAPER = c(0xE6D8B2), PAPER_D = c(0xD8C79C), PAPER_L = c(0xF2E8CC), PAPER_EDGE = c(0xB59F72);
    static final int SEAL_D = c(0x5E100C), SEAL = c(0xA2221B), SEAL_L = c(0xCC4535);

    static int paper(int x, int y) {
        int h = x * 374761393 + y * 668265263; h = (h ^ (h >>> 13)) * 1274126177; h ^= h >>> 16; int n = h & 31;
        return n == 0 ? PAPER_D : n == 1 ? PAPER_L : PAPER;
    }

    /** Lacquer frame with a gold trim line, a parchment page inside, gold brackets on the corners. */
    static Canvas talismanWindow(String name, int w, int h) {
        Canvas cv = new Canvas(name, w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int d = Math.min(Math.min(x, w - 1 - x), Math.min(y, h - 1 - y));
            boolean tl = x < w - 1 - x ? x <= y && x <= h - 1 - y : false;
            int col;
            if (d == 0) col = LACQ_D;
            else if (d == 1) col = (x == 1 || y == 1) && x < w - 2 && y < h - 2 ? LACQ_L : LACQ_D;
            else if (d < 6) col = LACQ;
            else if (d == 6) col = TGOLD;
            else if (d == 7) col = TGOLD_D;
            else if (d == 8) col = PAPER_EDGE;
            else col = paper(x, y);
            cv.set(x, y, col);
        }
        // corner brackets: an L of gold over the frame and a rivet
        for (int[] k : new int[][]{{0, 0, 1, 1}, {w - 1, 0, -1, 1}, {0, h - 1, 1, -1}, {w - 1, h - 1, -1, -1}}) {
            int ox = k[0], oy = k[1], sx = k[2], sy = k[3];
            for (int i = 1; i < 14; i++) {
                for (int t = 2; t < 5; t++) {
                    int col = t == 2 ? TGOLD_L : t == 3 ? TGOLD : TGOLD_D;
                    cv.set(ox + sx * i, oy + sy * t, col);
                    cv.set(ox + sx * t, oy + sy * i, col);
                }
            }
            for (int i = 1; i < 14; i++) { cv.set(ox + sx * i, oy + sy, LACQ_D); cv.set(ox + sx, oy + sy * i, LACQ_D); }
            cv.set(ox + sx * 7, oy + sy * 7, TGOLD_L);
            cv.set(ox + sx * 8, oy + sy * 7, TGOLD);
            cv.set(ox + sx * 7, oy + sy * 8, TGOLD);
            cv.set(ox + sx * 8, oy + sy * 8, TGOLD_D);
        }
        return cv;
    }

    /** Red seal banner for the technique name: dark icon well on the left, gold inner line. */
    static Canvas namePlate() {
        int w = 150, h = 26;
        Canvas cv = new Canvas("name_plate", w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int d = Math.min(Math.min(x, w - 1 - x), Math.min(y, h - 1 - y));
            if (d == 0 && (x == 0 || x == w - 1) && (y == 0 || y == h - 1)) continue;
            int col = d == 0 ? SEAL_D : d == 1 ? (y == 1 ? SEAL_L : SEAL) : d == 2 ? TGOLD : SEAL;
            if (d > 2 && y == h - 4) col = c(0x8E1C16);
            cv.set(x, y, col);
        }
        for (int y = 3; y < 23; y++) for (int x = 3; x < 23; x++) {
            boolean edge = x == 3 || y == 3 || x == 22 || y == 22;
            cv.set(x, y, edge ? TGOLD_D : LACQ);
        }
        for (int y = 3; y < 23; y++) cv.set(23, y, TGOLD);
        return cv;
    }

    /** A talisman button, drawn nine-sliced (border 3). */
    static Canvas talismanButton(String name, int fill, int fillL, int edge, int edgeL) {
        int w = 200, h = 20;
        Canvas cv = new Canvas(name, w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int d = Math.min(Math.min(x, w - 1 - x), Math.min(y, h - 1 - y));
            int col = d == 0 ? LACQ_D : d == 1 ? (x == 1 || y == 1 ? edgeL : edge) : (y <= 3 ? fillL : fill);
            cv.set(x, y, col);
        }
        return cv;
    }

    /** The dome icon set in an octagonal seal. */
    static Canvas sealed(String name, Canvas inner) {
        Canvas cv = new Canvas(name, 16, 16);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = Math.abs(x + .5 - 8), dy = Math.abs(y + .5 - 8);
            double r = Math.max(Math.max(dx, dy), (dx + dy) / 1.35);
            if (r > 8) continue;
            cv.set(x, y, r > 7 ? LACQ_D : r > 6 ? (y < 8 ? TGOLD_L : TGOLD) : LACQ);
        }
        for (int y = 0; y < inner.h; y++) for (int x = 0; x < inner.w; x++) {
            if (inner.opaque(x, y)) cv.set(x + 2, y + 2, inner.get(x, y));
        }
        return cv;
    }

    static Canvas slot(String name, boolean selected) {
        Canvas cv = new Canvas(name, 22, 22);
        int lit = selected ? TGOLD_L : TGOLD, shade = selected ? TGOLD : TGOLD_D;
        for (int y = 0; y < 22; y++) for (int x = 0; x < 22; x++) {
            int d = Math.min(Math.min(x, 21 - x), Math.min(y, 21 - y));
            int col;
            if (d == 0) col = c(0x0E0707, 0xD0);
            else if (d == 1) col = (x == 1 || y == 1) && x < 20 && y < 20 ? lit : shade;
            else col = c(0x24120F, selected ? 0xC8 : 0xA8);
            cv.set(x, y, col);
        }
        if (selected) for (int[] p : new int[][]{{0, 0}, {21, 0}, {0, 21}, {21, 21}}) {
            int sx = p[0] == 0 ? 1 : -1, sy = p[1] == 0 ? 1 : -1;
            for (int i = 0; i < 4; i++) { cv.set(p[0] + sx * i, p[1], SEAL_L); cv.set(p[0], p[1] + sy * i, SEAL_L); }
        }
        return cv;
    }

    static Canvas toggleFrame(int frame) {
        Canvas cv = new Canvas("toggle" + frame, 22, 22);
        int[] alpha = {0x70, 0xB0, 0xF0, 0xB0};
        int ring = c(0x5CCDF0, alpha[frame]);
        int glow = c(0xD6F7FF, alpha[frame]);
        for (int i = 2; i < 20; i++) {
            cv.set(i, 2, ring); cv.set(i, 19, ring); cv.set(2, i, ring); cv.set(19, i, ring);
        }
        // a bright spark travelling around the ring
        int[][] corners = {{2, 2}, {19, 2}, {19, 19}, {2, 19}};
        int[] s = corners[frame];
        cv.set(s[0], s[1], glow);
        cv.set(s[0] + (s[0] == 2 ? 1 : -1), s[1], glow);
        cv.set(s[0], s[1] + (s[1] == 2 ? 1 : -1), glow);
        return cv;
    }

    static Canvas dome(String name, int[] tones, double size) {
        Canvas cv = new Canvas(name, (int) size, (int) size);
        double cx = size / 2, base = size - 4;
        double r = size / 2 - 1.5;
        for (int y = 0; y < cv.h; y++) for (int x = 0; x < cv.w; x++) {
            double nx = (x + .5 - cx) / r, ny = (y + .5 - base) / r;
            if (y + .5 > base || nx * nx + ny * ny > 1) continue;
            double nz = Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny));
            double l = (-nx - ny) * 0.5 + nz * 0.55;
            int t = l < 0.15 ? 0 : l < 0.5 ? 1 : l < 0.85 ? 2 : 3;
            cv.set(x, y, tones[t]);
        }
        // ground line
        for (int x = 1; x < cv.w - 1; x++) cv.set(x, (int) base, GREY[2]);
        for (int x = 2; x < cv.w - 2; x++) cv.set(x, (int) base + 1, GREY[1]);
        return cv;
    }

    // ---------------------------------------------------------------- screen
    /** Vanilla container background: black rim with rounded corners, white/dark bevel, #C6C6C6 face. */
    static Canvas panel(String name, int w, int h, int fill, boolean openBottom) {
        Canvas cv = new Canvas(name, w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int bottomDist = openBottom ? 99 : h - 1 - y;
            int cx = Math.min(x, w - 1 - x), cy = Math.min(y, bottomDist);
            if (cx + cy < 2) continue;
            if (cx == 0 || cy == 0 || (cx == 1 && cy == 1)) { cv.set(x, y, c(0x000000)); continue; }
            boolean topLeft = x <= 2 || y <= 2;
            boolean bottomRight = x >= w - 3 || (!openBottom && y >= h - 3);
            int col = topLeft && !bottomRight ? c(0xFFFFFF) : bottomRight && !topLeft ? c(0x555555) : fill;
            cv.set(x, y, col);
        }
        return cv;
    }

    static Canvas arrow(String name, boolean right, boolean highlighted) {
        Canvas cv = new Canvas(name, 14, 22);
        int fill = highlighted ? c(0xFFFFA0) : c(0xE0E0E0);
        int shade = highlighted ? c(0xC8C060) : c(0x9A9A9A);
        for (int y = 4; y < 18; y++) {
            int len = 7 - (int) Math.abs(y + .5 - 11);
            for (int i = 0; i <= len; i++) {
                int x = right ? 4 + i : 9 - i;
                cv.set(x, y, y >= 11 ? shade : fill);
            }
        }
        return cv.outline(c(0x202020));
    }

    // ---------------------------------------------------------------- alert font (pixel serif)
    /** Capitals 7px tall with serifs; drawn white so the card can tint them. Cells are 8x10, caps on rows 1-7. */
    static final Map<Character, String[]> LETTERS = new LinkedHashMap<>();
    static void g(char ch, String... rows) { LETTERS.put(ch, rows); }
    static {
        g('A', "...#...", "...#...", "..#.#..", "..#.#..", ".#####.", ".#...#.", "##...##");
        g('B', "#####.", ".#...#", ".#...#", ".####.", ".#...#", ".#...#", "#####.");
        g('C', "..####", ".#...#", "#.....", "#.....", "#.....", ".#...#", "..###.");
        g('D', "####..", ".#..#.", ".#...#", ".#...#", ".#...#", ".#..#.", "####..");
        g('E', "######", ".#...#", ".#....", ".####.", ".#....", ".#...#", "######");
        g('F', "######", ".#...#", ".#....", ".####.", ".#....", ".#....", "###...");
        g('G', "..###.", ".#...#", "#.....", "#..###", "#....#", ".#...#", "..###.");
        g('H', "###.###", ".#...#.", ".#...#.", ".#####.", ".#...#.", ".#...#.", "###.###");
        g('I', "###", ".#.", ".#.", ".#.", ".#.", ".#.", "###");
        g('J', "..###", "...#.", "...#.", "...#.", "...#.", "#..#.", ".##..");
        g('K', "###.##", ".#..#.", ".#.#..", ".##...", ".#.#..", ".#..#.", "###.##");
        g('L', "###...", ".#....", ".#....", ".#....", ".#....", ".#...#", "######");
        g('M', "##...##", ".##.##.", ".#.#.#.", ".#.#.#.", ".#...#.", ".#...#.", "###.###");
        g('N', "##..###", ".##..#.", ".#.#.#.", ".#.#.#.", ".#..##.", ".#...#.", "###..#.");
        g('O', "..###..", ".#...#.", "#.....#", "#.....#", "#.....#", ".#...#.", "..###..");
        g('P', "#####.", ".#...#", ".#...#", ".####.", ".#....", ".#....", "###...");
        g('Q', "..###..", ".#...#.", "#.....#", "#.....#", "#...#.#", ".#...#.", "..###.#");
        g('R', "#####.", ".#...#", ".#...#", ".####.", ".#.#..", ".#..#.", "###.##");
        g('S', ".####", "#...#", "#....", ".###.", "....#", "#...#", "####.");
        g('T', "#######", "#..#..#", "...#...", "...#...", "...#...", "...#...", "..###..");
        g('U', "###.###", ".#...#.", ".#...#.", ".#...#.", ".#...#.", ".#...#.", "..###..");
        g('V', "###.###", ".#...#.", ".#...#.", "..#.#..", "..#.#..", "...#...", "...#...");
        g('W', "###.###", ".#...#.", ".#.#.#.", ".#.#.#.", ".#.#.#.", "..#.#..", "..#.#..");
        g('X', "##...##", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "##...##");
        g('Y', "##...##", ".#...#.", "..#.#..", "...#...", "...#...", "...#...", "..###..");
        g('Z', "######", "#...#.", "...#..", "..#...", ".#....", "#....#", "######");
        g('0', ".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###.");
        g('1', "..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###.");
        g('2', ".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####");
        g('3', ".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###.");
        g('4', "...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "..###");
        g('5', "#####", "#....", "####.", "....#", "....#", "#...#", ".###.");
        g('6', "..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###.");
        g('7', "#####", "#...#", "....#", "...#.", "..#..", "..#..", "..#..");
        g('8', ".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###.");
        g('9', ".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##..");
        g(':', ".", ".", "#", ".", ".", "#", ".");
        g('.', ".", ".", ".", ".", ".", ".", "#");
        g('_', ".....", ".....", ".....", ".....", ".....", ".....", ".....", "#####");
        g('-', "...", "...", "...", "###", "...", "...", "...");
        g('\'', "#", "#", ".", ".", ".", ".", ".");
        g('/', "....#", "...#.", "...#.", "..#..", ".#...", ".#...", "#....");
    }
    static final int FONT_COLS = 16, CELL_W = 8, CELL_H = 10, SPACE_ADVANCE = 4;

    static void alertFont() throws IOException {
        List<Character> chars = new ArrayList<>(LETTERS.keySet());
        int rows = (chars.size() + FONT_COLS - 1) / FONT_COLS;
        Canvas sheet = new Canvas("alert_font", FONT_COLS * CELL_W, rows * CELL_H);
        StringBuilder json = new StringBuilder("{\n  \"providers\": [\n    {\"type\": \"space\", \"advances\": {\" \": "
                + SPACE_ADVANCE + "}},\n    {\n      \"type\": \"bitmap\",\n      \"file\": \"spiritarts:font/alert.png\",\n"
                + "      \"height\": " + CELL_H + ",\n      \"ascent\": 8,\n      \"chars\": [\n");
        for (int r = 0; r < rows; r++) {
            StringBuilder line = new StringBuilder();
            for (int col = 0; col < FONT_COLS; col++) {
                int i = r * FONT_COLS + col;
                if (i >= chars.size()) { line.append("\\u0000"); continue; }
                char ch = chars.get(i);
                drawGlyph(sheet, ch, col * CELL_W, r * CELL_H + 1, c(0xFFFFFF));
                line.append(ch == '\'' ? "'" : String.valueOf(ch));
            }
            json.append("        \"").append(line).append(r < rows - 1 ? "\",\n" : "\"\n");
        }
        json.append("      ]\n    },\n    {\"type\": \"reference\", \"id\": \"minecraft:default\"}\n  ]\n}\n");
        save(sheet, TEXTURES.resolve("font/alert.png"));
        text(Path.of("src/main/resources/assets/spiritarts/font/alert.json"), json.toString());
        PREVIEW.add(alertSample());
    }

    static void drawGlyph(Canvas cv, char ch, int x, int y, int col) {
        String[] g = LETTERS.get(ch);
        for (int j = 0; j < g.length; j++) for (int i = 0; i < g[j].length(); i++) {
            if (g[j].charAt(i) == '#') cv.set(x + i, y + j, col);
        }
    }

    static int advance(char ch) {
        if (ch == ' ') return SPACE_ADVANCE;
        int w = 0;
        for (String row : LETTERS.get(ch)) w = Math.max(w, row.lastIndexOf('#') + 1);
        return w + 1;
    }

    static int width(String s) { int w = 0; for (char ch : s.toCharArray()) w += advance(ch); return w; }

    /** The card as players will see it, for checking by eye in the preview sheet (not saved as a texture). */
    static Canvas alertSample() {
        String time = "8:31 P.M.", name = "PLAYER115", verb = "AWAKENS", sub = "SPATIAL MANIPULATION";
        int main = 2 * (width(name) + 2 * SPACE_ADVANCE + width(verb));
        int w = Math.max(main, width(sub)) + 32, h = 8 + 9 + 4 + 16 + 5 + 9 + 8;
        Canvas cv = new Canvas("alert_sample", w, h);
        cv.rect(0, 0, w, h, c(0x000000, 0xE6));
        int x = (w - width(time)) / 2;
        for (char ch : time.toCharArray()) { if (ch != ' ') drawGlyph(cv, ch, x, 8, c(0xBDBDBD)); x += advance(ch); }
        Canvas big = new Canvas("tmp", main / 2, 9);
        x = 0;
        for (char ch : (name + "  " + verb).toCharArray()) {
            if (ch != ' ') drawGlyph(big, ch, x, 0, x < width(name) ? RED[2] : c(0xFFFFFF));
            x += advance(ch);
        }
        int ox = (w - main) / 2;
        for (int y = 0; y < big.h * 2; y++) for (int xx = 0; xx < big.w * 2; xx++) {
            int p = big.get(xx / 2, y / 2);
            if ((p >>> 24) != 0) cv.set(ox + xx, 21 + y, p);
        }
        x = (w - width(sub)) / 2;
        for (char ch : sub.toCharArray()) { if (ch != ' ') drawGlyph(cv, ch, x, 42, c(0xFFFFFF)); x += advance(ch); }
        return cv;
    }

    // ---------------------------------------------------------------- dark screen (Origins-style layout)
    /** Raised dark box: black rim with rounded corners, light top-left bevel, dark bottom-right bevel. */
    static Canvas darkRaised(String name, int w, int h, int fill, int light, int dark) {
        Canvas cv = new Canvas(name, w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int cx = Math.min(x, w - 1 - x), cy = Math.min(y, h - 1 - y);
            if (cx + cy < 2) continue;
            if (cx == 0 || cy == 0 || (cx == 1 && cy == 1)) { cv.set(x, y, c(0x000000)); continue; }
            boolean tl = x == 1 || y == 1, br = x == w - 2 || y == h - 2;
            cv.set(x, y, tl && !br ? light : br && !tl ? dark : fill);
        }
        return cv;
    }

    /** Sunken dark box: dark top-left edge, light bottom-right edge. */
    static Canvas darkInset(String name, int w, int h, int fill, int light, int dark) {
        Canvas cv = new Canvas(name, w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            boolean tl = x == 0 || y == 0, br = x == w - 1 || y == h - 1;
            cv.set(x, y, tl && !br ? dark : br && !tl ? light : fill);
        }
        return cv;
    }

    static Canvas window() {
        Canvas cv = darkRaised("window", 176, 182, c(0x141418), c(0x4A4A56), c(0x060608));
        // a thin inner frame, like Origins' border
        for (int x = 4; x < 172; x++) { cv.set(x, 4, c(0x24242C)); cv.set(x, 177, c(0x24242C)); }
        for (int y = 4; y < 178; y++) { cv.set(4, y, c(0x24242C)); cv.set(171, y, c(0x24242C)); }
        return cv;
    }

    // ---------------------------------------------------------------- icons (16x16)
    static Canvas iconSpatial() {
        Canvas cv = new Canvas("spatial_manipulation", 16, 16);
        double cx = 8, cy = 8, a = 7.2, b = 2.4;
        // ring behind the planet
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double e = Math.pow((x + .5 - cx) / a, 2) + Math.pow((y + .5 - cy) / b, 2);
            if (Math.abs(e - 1) < 0.28 && y + .5 < cy) cv.set(x, y, CYAN[2]);
        }
        sphere(cv, cx, cy, 5.2, VIOLET);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double e = Math.pow((x + .5 - cx) / a, 2) + Math.pow((y + .5 - cy) / b, 2);
            if (Math.abs(e - 1) < 0.28 && y + .5 >= cy) cv.set(x, y, x < cx ? CYAN[3] : CYAN[2]);
        }
        return cv.outline(OUTLINE);
    }

    static Canvas iconRepulse() {
        Canvas cv = new Canvas("red", 16, 16);
        for (int k = 0; k < 8; k++) {
            double ang = Math.PI / 4 * k;
            double from = k % 2 == 0 ? 4.0 : 4.2, to = k % 2 == 0 ? 7.0 : 6.0;
            for (double t = from; t <= to; t += 0.25) {
                int x = (int) Math.floor(8 + Math.cos(ang) * t), y = (int) Math.floor(8 + Math.sin(ang) * t);
                cv.set(x, y, t > to - 1 ? RED[1] : RED[2]);
            }
        }
        sphere(cv, 8, 8, 2.8, RED);
        cv.set(7, 7, c(0xFFFFFF));
        return cv.outline(OUTLINE);
    }

    static Canvas iconAttract() {
        Canvas cv = new Canvas("blue", 16, 16);
        for (int arm = 0; arm < 3; arm++) {
            for (double t = 0; t <= 1; t += 0.02) {
                double ang = arm * 2 * Math.PI / 3 + t * 2.0;
                double r = 5.9 - t * 2.4;
                int x = (int) Math.floor(8 + Math.cos(ang) * r), y = (int) Math.floor(8 + Math.sin(ang) * r);
                cv.set(x, y, t < 0.4 ? BLUE[1] : BLUE[2]);
            }
        }
        sphere(cv, 8, 8, 3.7, BLUE);
        cv.set(6, 6, c(0xFFFFFF));
        return cv.outline(OUTLINE);
    }

    /** Hollow Purple: a big purple sphere with a small blue and red orb fusing into it. */
    static Canvas iconHollowPurple() {
        Canvas cv = new Canvas("hollow_purple", 16, 16);
        sphere(cv, 9, 9, 5.6, PURPLE);
        sphere(cv, 3, 4, 2.2, BLUE);
        sphere(cv, 13, 3, 2.2, RED);
        cv.set(7, 7, c(0xFFFFFF));
        return cv.outline(OUTLINE);
    }

    static final int[] GOLD = { c(0x3A2406), c(0x8A5A10), c(0xE0A020), c(0xFFE27A) };

    /** Fever Jackpot: three sevens in a slot window. */
    static Canvas iconFeverJackpot() {
        Canvas cv = new Canvas("fever_jackpot", 16, 16);
        cv.rect(1, 3, 14, 10, c(0x1A0F2A));
        cv.rect(1, 3, 14, 1, GOLD[2]); cv.rect(1, 12, 14, 1, GOLD[1]);
        for (int k = 0; k < 3; k++) cv.map(2 + k * 4, 5, new String[]{
                "YYY.",
                "..Y.",
                ".Y..",
                ".Y..",
                ".Y..",
        }, 'Y', k == 1 ? GOLD[3] : GOLD[2]);
        return cv.outline(OUTLINE);
    }

    /** Shutter Strike: two train doors slamming together. */
    static Canvas iconShutterStrike() {
        Canvas cv = new Canvas("shutter_strike", 16, 16);
        cv.map(1, 1, new String[]{
                "aaaaaa..bbbbbb",
                "awwwwa..bwwwwb",
                "awkkwa..bwkkwb",
                "awkkwa..bwkkwb",
                "awwwwa..bwwwwb",
                "aaaaaa..bbbbbb",
                "aaaaaaYYbbbbbb",
                "aaaaaa..bbbbbb",
                "aaaaaa..bbbbbb",
                "aaaaaa..bbbbbb",
                "aaaaaa..bbbbbb",
                "aaaaaa..bbbbbb",
                "dddddd..dddddd",
        }, 'a', c(0xB8BCC8), 'b', c(0x9AA0B0), 'w', c(0xD8E8FF), 'k', c(0x506080), 'Y', GOLD[3], 'd', c(0x5A5E6A));
        return cv.outline(OUTLINE);
    }

    /** Pachinko Ricochet: a steel ball and its bouncing path. */
    static Canvas iconPachinkoRicochet() {
        Canvas cv = new Canvas("pachinko_ricochet", 16, 16);
        cv.map(1, 1, new String[]{
                "y.......y.....",
                ".y.....y.y....",
                "..y...y...y...",
                "...y.y.....y..",
                "....y.......y.",
        }, 'y', GOLD[2]);
        sphere(cv, 11, 10, 3.6, new int[]{ c(0x40444E), c(0x8A90A0), c(0xC8CED8), c(0xFFFFFF) });
        return cv.outline(OUTLINE);
    }

    static Canvas iconIdleDeathGamble() {
        Canvas cv = dome("idle_death_gamble", GOLD, 16);
        cv.map(6, 6, new String[]{
                "RRRR",
                "...R",
                "..R.",
                "..R.",
        }, 'R', c(0xE0303C));
        return cv.outline(OUTLINE);
    }

    /** Jackpot effect: a gold "7" with sparkles. */
    static Canvas jackpotEffect() {
        Canvas cv = new Canvas("jackpot", 18, 18);
        cv.map(2, 2, new String[]{
                "s..........s..",
                "..YYYYYYYY....",
                "..YyyyyyYY....",
                "........YY..s.",
                ".......YY.....",
                "......YY......",
                ".....YY.......",
                ".....YY.......",
                "....YY........",
                "....YY.....s..",
                "s.............",
        }, 'Y', GOLD[3], 'y', GOLD[2], 's', c(0xFFFFFF));
        return cv.outline(OUTLINE);
    }

    /** Bust: a cracked, empty coin. */
    static Canvas exhaustedEffect() {
        Canvas cv = new Canvas("exhausted", 18, 18);
        cv.map(3, 3, new String[]{
                "...GGGG...",
                "..GddddG..",
                ".Gdd.dddG.",
                "Gddd.ddddG",
                "Gdd..ddddG",
                "Gddd..dddG",
                "Gdddd.dddG",
                ".Gddd.ddG.",
                "..Gdd.dG..",
                "...GGGG...",
        }, 'G', c(0x6B5E52), 'd', c(0x3E352D));
        return cv.outline(OUTLINE);
    }

    // ---- Straw Doll ----
    static final int STRAW = 0xFFC8B070, STRAW_DK = 0xFF9A8248, STRAW_LT = 0xFFE0CC8C, ROPE = 0xFF4E3E26;

    /** Fills a rect with straw: vertical stalks in three tones. */
    static void straw(Canvas cv, int x, int y, int w, int h, boolean across) {
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) {
            int k = across ? j : i;
            int col = k % 3 == 0 ? STRAW_DK : (k * 7 + (across ? i : j) / 5) % 5 == 0 ? STRAW_LT : STRAW;
            cv.set(x + i, y + j, col);
        }
    }

    /** The big doll on the Resonance screen (64×96, sections in DollSections). */
    static Canvas dollScreen() {
        Canvas cv = new Canvas("straw_doll_screen", 64, 96);
        straw(cv, 2, 25, 60, 13, true);          // arms
        straw(cv, 23, 22, 18, 37, false);         // torso
        straw(cv, 24, 3, 16, 19, false);          // head
        straw(cv, 20, 58, 11, 36, false);         // legs
        straw(cv, 33, 58, 11, 36, false);
        int[][] ropes = {{24, 4, 16}, {24, 19, 16}, {23, 23, 18}, {23, 40, 18}, {23, 56, 18}, {20, 70, 11}, {33, 70, 11},
                {20, 91, 11}, {33, 91, 11}};
        for (int[] r : ropes) cv.rect(r[0], r[1], r[2], 2, ROPE);
        cv.rect(4, 25, 2, 13, ROPE); cv.rect(58, 25, 2, 13, ROPE);
        cv.rect(14, 25, 1, 13, ROPE); cv.rect(49, 25, 1, 13, ROPE);
        return cv.outline(OUTLINE);
    }

    /** Texture sheet for the 3D straw doll model (32×32; model UV units are 2 px). */
    static Canvas dollModelSheet() {
        Canvas cv = new Canvas("straw_doll_model", 32, 32);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {        // vertical stalks
            int k = x % 3, n = (x * 5 + y * 3) % 7;
            int col = k == 0 ? STRAW_DK : n == 0 ? STRAW_LT : (y + x * 4) % 9 == 0 ? 0xFFB09858 : STRAW;
            cv.set(x, y, col);
            cv.set(16 + y, x, col);                                         // same, turned sideways
        }
        for (int x = 0; x < 16; x++) for (int y = 16; y < 20; y++)          // twisted rope
            cv.set(x, y, (x + y) % 3 == 0 ? 0xFF2E2416 : (x + y) % 3 == 1 ? ROPE : 0xFF6A5534);
        for (int x = 16; x < 20; x++) for (int y = 16; y < 20; y++) {
            cv.set(x, y, y == 16 ? 0xFFDDE0E8 : 0xFF9095A0);                 // nail metal
            cv.set(x + 4, y, (x + y) % 2 == 0 ? 0xFF8A1010 : 0xFFB01818);   // blood
            cv.set(x + 8, y, (x + y) % 2 == 0 ? STRAW_DK : 0xFF7A6638);      // tuft straw
            cv.set(x + 12, y, 0xFF5A5E68);                                  // nail head
        }
        return cv;
    }

    static Canvas nailItem() {
        Canvas cv = new Canvas("nail", 16, 16);
        cv.map(3, 2, new String[]{
                "kkkkk.....",
                "kwwwk.....",
                "kkkkk.....",
                "..k.......",
                "..kw......",
                "...kw.....",
                "....kw....",
                ".....kw...",
                "......kw..",
                ".......kw.",
                "........k.",
        }, 'k', c(0x6A6E78), 'w', c(0xC8CCD6));
        return cv.outline(OUTLINE);
    }

    static Canvas bloodNailItem() {
        Canvas cv = nailItem();
        cv.name = "blood_nail";
        int[][] drops = {{11, 9}, {12, 10}, {12, 11}, {11, 12}, {10, 8}, {13, 12}, {12, 13}};
        for (int[] d : drops) cv.set(d[0], d[1], c(0xB02020));
        return cv;
    }

    // ---- Project 12: 3D nail and hammer model sheets (16x16, 1 model unit = 1 pixel) and the Nail Burst icon.
    // Regions: x0-3 shaft columns (light -> dark, one per face), x4-7 head, x8-11 point, x12-15 spare.
    static final int[] STEEL = {c(0xDDE1E8), c(0xB9BDC6), c(0x9296A0), c(0x6E727C)};

    static Canvas nailModelSheet(boolean blood) {
        Canvas cv = new Canvas(blood ? "nail_model_blood" : "nail_model", 16, 16);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 4; x++) {
            int shade = STEEL[x];
            if ((y * 7 + x * 3) % 11 == 0) shade = STEEL[Math.min(3, x + 1)]; // faint draw marks along the shaft
            cv.set(x, y, shade);
        }
        for (int y = 0; y < 4; y++) for (int x = 4; x < 8; x++) { // flat head: worn rim, struck centre
            boolean rim = x == 4 || x == 7 || y == 0 || y == 3;
            cv.set(x, y, rim ? STEEL[2] : STEEL[1]);
        }
        cv.set(5, 1, STEEL[0]); cv.set(6, 2, STEEL[3]);
        for (int y = 4; y < 8; y++) for (int x = 4; x < 8; x++) cv.set(x, y, STEEL[2]); // head edge
        for (int y = 0; y < 4; y++) for (int x = 8; x < 12; x++) cv.set(x, y, y == 0 ? c(0xF2F4F8) : STEEL[1 + Math.min(2, y - 1 + (x % 2))]);
        if (blood) {
            int[] red = {c(0x8E1018), c(0xB01822), c(0x6A0A10)};
            for (int y = 0; y < 16; y++) for (int x = 0; x < 4; x++) // blood thick near the point (top rows), drying toward the head
                if (y < 7 && (y < 4 || (x + y) % 3 != 0)) cv.set(x, y, red[(x + y) % 3]);
            for (int y = 0; y < 4; y++) for (int x = 8; x < 12; x++) if (y > 0) cv.set(x, y, red[(x + y) % 3]);
        }
        return cv;
    }

    static Canvas hammerModelSheet() {
        Canvas cv = new Canvas("hammer_model", 16, 16);
        int[] wood = {c(0xB07A44), c(0x96643A), c(0x7E5230), c(0x643F24)};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 4; x++) { // handle: grain runs along it
            int g = (y * 5 + x * 11) % 9 == 0 ? Math.min(3, x + 1) : x;
            cv.set(x, y, wood[g]);
        }
        int[] wrap = {c(0x4A3226), c(0x3A261C), c(0x2C1C14), c(0x22150F)};
        for (int y = 0; y < 8; y++) for (int x = 4; x < 8; x++) cv.set(x, y, y % 3 == 2 ? c(0x5E4434) : wrap[x - 4]); // grip binding
        int[] iron = {c(0x8A8F99), c(0x70757F), c(0x5A5F69), c(0x464A53)};
        for (int y = 0; y < 8; y++) for (int x = 8; x < 16; x++) { // head: dark forged iron, lit top edge
            int i = y == 0 ? 0 : y == 7 ? 3 : 1 + ((x + y) % 5 == 0 ? 1 : 0);
            cv.set(x, y, iron[i]);
        }
        for (int y = 8; y < 12; y++) for (int x = 8; x < 12; x++) cv.set(x, y, (x + y) % 2 == 0 ? c(0xD4D8E0) : c(0xBCC0C9)); // struck face
        for (int y = 8; y < 12; y++) for (int x = 12; x < 16; x++) cv.set(x, y, iron[2 + (y % 2)]); // claw
        cv.set(9, 9, c(0x9A9EA8));
        return cv;
    }

    static Canvas iconNailBurst() {
        Canvas cv = new Canvas("nail_burst", 16, 16);
        int k = c(0x6A6E78), w = c(0xC8CCD6), h = c(0x8A8E98);
        int[][] tips = {{14, 1}, {14, 7}, {9, 1}};
        for (int[] t : tips) { // three nails fanning up and right from the lower left
            int x0 = 2, y0 = 13, x1 = t[0], y1 = t[1];
            int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
            for (int i = 3; i <= n; i++) {
                int x = x0 + (x1 - x0) * i / n, y = y0 + (y1 - y0) * i / n;
                cv.set(x, y, i == n ? c(0xF2F4F8) : (i % 2 == 0 ? w : k));
            }
            int hx = x0 + (x1 - x0) * 3 / n, hy = y0 + (y1 - y0) * 3 / n;
            cv.set(hx - 1, hy, h); cv.set(hx, hy + 1, h); cv.set(hx - 1, hy + 1, h);
        }
        cv.set(1, 14, c(0xD02030)); cv.set(2, 14, c(0x801018)); cv.set(1, 13, c(0x801018)); // the hammer's strike
        return cv.outline(OUTLINE);
    }

    static Canvas dollItem() {
        Canvas cv = new Canvas("straw_doll_item", 16, 16);
        cv.map(1, 1, new String[]{
                ".....hhhh.....",
                ".....hhhh.....",
                ".....rrrr.....",
                "aaaaaattaaaaaa",
                "arrraattaarrra",
                "aaaaaattaaaaaa",
                ".....tttt.....",
                ".....rrrr.....",
                ".....tttt.....",
                "....ll..ll....",
                "....ll..ll....",
                "....rr..rr....",
                "....ll..ll....",
        }, 'h', c(STRAW_LT), 'a', c(STRAW), 't', c(STRAW), 'l', c(STRAW_DK), 'r', c(ROPE));
        return cv.outline(OUTLINE);
    }


    // ---- Mahoraga's Wheel ----
    static final String[] WHEEL = {
            "......YY......",
            "..Y...yy...Y..",
            "...yyyyyyyy...",
            "...yy.yy.yy...",
            "..y.y.yy.y.y..",
            "..y..yyyy..y..",
            "YyyyyyHHyyyyyY",
            "YyyyyyHHyyyyyY",
            "..y..yyyy..y..",
            "..y.y.yy.y.y..",
            "...yy.yy.yy...",
            "...yyyyyyyy...",
            "..Y...yy...Y..",
            "......YY......",
    };

    static Canvas wheelIcon(String name) {
        Canvas cv = new Canvas(name, 16, 16);
        cv.map(1, 1, WHEEL, 'Y', GOLD[3], 'y', GOLD[2], 'H', GOLD[1]);
        return cv.outline(OUTLINE);
    }

    static Canvas iconForceTurn() {
        Canvas cv = wheelIcon("force_a_turn");
        cv.map(9, 9, new String[]{"..w", ".ww", "www", ".ww", "..w"}, 'w', c(0xFFFFFF));
        return cv;
    }

    static Canvas iconMahoragaStrength() {
        Canvas cv = new Canvas("mahoragas_strength", 16, 16);
        cv.map(2, 2, new String[]{
                "..ssssss..",
                ".ssssssss.",
                ".sSsSsSss.",
                ".ssssssss.",
                ".ssssssss.",
                "..ssssss..",
                "..ssssss..",
                "...ssss...",
                "...gggg...",
                "...gggg...",
        }, 's', c(0xE8D8C8), 'S', c(0xB8A898), 'g', GOLD[2]);
        cv.map(12, 2, new String[]{"Y", "Y", ".", "Y"}, 'Y', GOLD[3]);
        return cv.outline(OUTLINE);
    }

    static Canvas iconSwordOfExtermination() {
        Canvas cv = new Canvas("sword_of_extermination", 16, 16);
        cv.map(1, 1, new String[]{
                ".........www..",
                "........wWw...",
                ".......wWw....",
                "......wWw.....",
                ".....wWw......",
                "....wWw.......",
                "...wWw........",
                "..gwg.........",
                "..hg..........",
                ".hh...........",
                "hh............",
        }, 'w', c(0xF0F4FF), 'W', c(0xFFF6C0), 'g', GOLD[2], 'h', c(0x5A3A20));
        return cv.outline(OUTLINE);
    }

    static Canvas iconFullManifestation() {
        Canvas cv = wheelIcon("full_manifestation");
        cv.set(0, 0, c(0xFFF6C0)); cv.set(15, 0, c(0xFFF6C0)); cv.set(0, 15, c(0xFFF6C0)); cv.set(15, 15, c(0xFFF6C0));
        cv.set(7, 7, c(0xFFFFFF)); cv.set(8, 8, c(0xFFFFFF));
        return cv;
    }

    static Canvas wheelSealItem() {
        Canvas cv = new Canvas("wheel_seal", 16, 16);
        cv.map(2, 2, new String[]{
                "...YYYY...",
                ".YYyyyyYY.",
                ".YyaaaayY.",
                "YyaaEEaayY",
                "YyaEEEEayY",
                "YyaEEEEayY",
                "YyaaEEaayY",
                ".YyaaaayY.",
                ".YYyyyyYY.",
                "...YYYY...",
        }, 'Y', GOLD[3], 'y', GOLD[2], 'a', c(0x9A5CC6), 'E', c(0x0E4A52));
        return cv.outline(OUTLINE);
    }

    static Canvas iconStrawDoll() { Canvas cv = dollItem(); cv.name = "icon_straw_doll"; cv.set(10, 6, c(0xC8CCD6)); cv.set(11, 5, c(0x6A6E78)); return cv; }

    static Canvas iconHammerFlick() {
        Canvas cv = new Canvas("hammer_flick", 16, 16);
        cv.map(1, 1, new String[]{
                "hhhh..........",
                "hhhh..........",
                ".ww...........",
                ".ww....s......",
                ".ww......s....",
                ".ww.........kk",
                ".ww.......kkw.",
                ".ww.....kkw...",
                ".ww...kkw.....",
                ".ww...........",
                ".ww...........",
        }, 'h', c(0x8A8E98), 'w', c(0x8A5A30), 's', c(0xFFF0A0), 'k', c(0x6A6E78));
        return cv.outline(OUTLINE);
    }

    static Canvas iconResonance() {
        Canvas cv = dollItem();
        cv.name = "resonance";
        for (int i = 0; i < 5; i++) cv.set(12 - i, 2 + i, c(0xC8CCD6));
        cv.set(7, 7, c(0xD02020)); cv.set(8, 7, c(0xD02020)); cv.set(7, 8, c(0xB01818));
        return cv;
    }

    static Canvas iconMassResonance() {
        Canvas cv = iconResonance();
        cv.name = "mass_resonance";
        int[][] nails = {{2, 3}, {13, 9}, {3, 11}};
        for (int[] n : nails) { cv.set(n[0], n[1], c(0xC8CCD6)); cv.set(n[0] + 1, n[1] + 1, c(0xD02020)); }
        return cv;
    }

    static Canvas effectIcon(String name, int col, int col2) {
        Canvas cv = dollItem();
        cv.name = name;
        Canvas out = new Canvas(name, 18, 18);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int p = cv.px[y * 16 + x];
            if (p != 0) out.set(x + 1, y + 1, p);
        }
        int[][] marks = name.equals("disarmed") ? new int[][]{{2, 6}, {3, 6}, {14, 6}, {15, 6}}
                : name.equals("stunned") ? new int[][]{{6, 13}, {7, 13}, {10, 13}, {11, 13}}
                : new int[][]{{8, 3}, {9, 3}, {8, 4}, {9, 4}};
        for (int[] m : marks) { out.set(m[0], m[1], col); out.set(m[0], m[1] + 1, col2); }
        return out;
    }

    static Canvas iconSensoryVoid() {
        Canvas cv = dome("sensory_void", VOID, 16);
        // the eye inside the dome
        cv.map(4, 6, new String[]{
                "..www...",
                ".wwkkw..",
                "wwkRkww.",
                ".wwkkw..",
                "..www...",
        }, 'w', c(0xE8E0FF), 'k', c(0x000000), 'R', c(0xE0303C));
        return cv.outline(OUTLINE);
    }

    /** Overloaded (Sensory Void's paralysis): a pale burst of static. */
    static Canvas overloaded() {
        Canvas cv = new Canvas("overloaded", 18, 18);
        cv.map(1, 1, new String[]{
                "......w.........",
                "..w...W...w.....",
                "...W..W..W......",
                "....W.W.W....w..",
                ".w...WWW........",
                "..WWWWkWWWW.....",
                ".....WWW....w...",
                "....W.W.W.......",
                "...W..W..W......",
                "..w...W...w..w..",
                "......w.........",
                "...........w....",
                "..w......w......",
                "........w...w...",
                "....w...........",
                "................",
        }, 'W', c(0xF4F6FF), 'w', c(0xA8B8E8), 'k', c(0x2A2440));
        return cv.outline(OUTLINE);
    }

    static Canvas iconReinforcement() {
        Canvas cv = new Canvas("reinforcement", 16, 16);
        for (int n = 0; n < 2; n++) {
            double y0 = 3 + n * 5;
            final double top = y0;
            Shape chevron = (x, y) -> {
                double v = top + Math.abs(x - 8) * 0.75;
                return y >= v && y <= v + 3.2 && Math.abs(x - 8) <= 6.5;
            };
            bevel(cv, chevron, BLUE[1], BLUE[2], BLUE[3]);
        }
        return cv.outline(OUTLINE);
    }

    static Canvas iconSoulStrike() {
        Canvas cv = new Canvas("soul_strike", 16, 16);
        cv.map(0, 0, new String[]{
                ".......r.......",
                ".......r.......",
                "......rkr......",
                "......rkr......",
                ".....rkkkr.....",
                "....rkkkkkr....",
                "..rrkkkRkkkrr..",
                "rrkkkkRWRkkkkrr",
                "..rrkkkRkkkrr..",
                "....rkkkkkr....",
                ".....rkkkr.....",
                "......rkr......",
                "......rkr......",
                ".......r.......",
                ".......r.......",
        }, 'r', RED[2], 'k', c(0x120408), 'R', RED[3], 'W', c(0xFFFFFF));
        return cv.outline(c(0x2A0006));
    }

    static Canvas zoneFlame(String name, int size) {
        Canvas cv = new Canvas(name, size, size);
        double s = size / 16.0;
        Shape outer = teardrop(size / 2.0, 10.2 * s, 4.8 * s, 1.2 * s);
        Shape inner = teardrop(size / 2.0, 10.8 * s, 2.6 * s, 5.0 * s);
        bevel(cv, outer, RED[0], RED[2], RED[3]);
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            if (inner.in(x + .5, y + .5)) cv.set(x, y, x + .5 < size / 2.0 ? c(0x1A0408) : c(0x0A0204));
        }
        return cv.outline(OUTLINE);
    }

    // ---------------------------------------------------------------- particles (8x8)
    static Canvas particleMap(String name, String[] rows, Object... pairs) {
        return new Canvas(name, 8, 8).map(0, 0, rows, pairs);
    }

    static final int GLYPH_HI = c(0xF4E8FF), GLYPH_LO = c(0x9A6BFF);

    static final String[][] GLYPHS = {
            {"........", "..#.....", "..#.#+..", "..##+...", "..#.#+..", "..##+...", "..#.....", "........"},
            {"........", "..+##+..", ".+....+.", ".#.##.#.", ".#.##.#.", ".+....+.", "..+##+..", "........"},
            {"........", "...##...", "...++...", "..#..#..", "..+..+..", ".######.", "........", "........"},
            {"........", "...#....", ".+.#.+..", "..+#+...", ".##+##..", "..+#+...", ".+.#.+..", "...#...."},
    };

    // ---------------------------------------------------------------- entity
    /** One face of a cuboid: violet edges, given fill inside. */
    static void face(Canvas cv, int x, int y, int w, int h, int fill, int edge) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            boolean border = i == 0 || j == 0 || i == w - 1 || j == h - 1;
            cv.set(x + i, y + j, border ? edge : fill);
        }
    }

    /** Lays out the six faces of a cube with texture offset (u, v) and edge length s, as Minecraft's ModelPart does. */
    static void cube(Canvas cv, int u, int v, int s, int fill, int edge) {
        face(cv, u + s, v, s, s, fill, edge);          // top
        face(cv, u + 2 * s, v, s, s, fill, edge);      // bottom
        for (int k = 0; k < 4; k++) face(cv, u + k * s, v + s, s, s, fill, edge); // east, north, west, south
    }

    /** Matches GravityOrbModel: 8x8x8 core at uv (0, 0), 3x3x3 satellites (shared) at uv (32, 0); 64x32. */
    static Canvas gravityOrb() {
        Canvas cv = new Canvas("gravity_orb", 64, 32);
        cube(cv, 0, 0, 8, VOID[1], VOID[3]);
        java.util.Random rnd = new java.util.Random(7);
        for (int i = 0; i < 26; i++) {
            int x = rnd.nextInt(32), y = rnd.nextInt(16);
            if (cv.get(x, y) == VOID[1]) cv.set(x, y, rnd.nextBoolean() ? VOID[0] : VOID[2]);
        }
        cube(cv, 32, 0, 3, VIOLET[2], VIOLET[3]);
        return cv;
    }

    // ---------------------------------------------------------------- main

    // ---------------------------------------------------------------- Vessel, Idle Transfiguration, Express Line
    static final int SKIN = c(0xE8B890), SKIN_HI = c(0xFFD8B8), SKIN_LO = c(0xB07850);
    static final int PALE = c(0xC8D0D8), PALE_LO = c(0x98A6B8), STITCH = c(0x2A2A3A);

    /** Express Line: a train charging out of the frame on its rails, speed lines behind. */
    static Canvas iconExpressLine() {
        Canvas cv = new Canvas("express_line", 16, 16);
        cv.map(1, 1, new String[]{
                "..............",
                "....bbbbbbbbb.",
                "...bwwwwwwwwb.",
                "-..bwkkwwkkwb.",
                "--.bwkkwwkkwb.",
                "...bbbbbbbbbb.",
                "-.-bbbbYYbbbb.",
                "...byybbbbyyb.",
                "--.bbbbbbbbbb.",
                "...dddddddddd.",
                "....dd....dd..",
                "rrrrrrrrrrrrrr",
        }, 'b', c(0xB8BCC8), 'w', c(0xD8E8FF), 'k', c(0x506080), 'Y', GOLD[3], 'y', c(0xFFF0A0),
                'd', c(0x5A5E6A), '-', c(0xE8F0FF), 'r', c(0x6A5040));
        return cv.outline(OUTLINE);
    }

    /** Dismantle: two clean parallel cuts. */
    static Canvas iconDismantle() {
        Canvas cv = new Canvas("dismantle", 16, 16);
        for (int k = 0; k < 2; k++) {
            int ox = k * 5;
            for (int i = 0; i < 10; i++) {
                cv.set(ox + 3 + i, 12 - i, c(0xFFFFFF));
                cv.set(ox + 3 + i, 13 - i, RED[2]);
            }
        }
        return cv.outline(OUTLINE);
    }

    /** Divergent Fist: a fist with its cursed-energy echo a beat behind it. */
    static Canvas iconDivergentFist() {
        Canvas cv = new Canvas("divergent_fist", 16, 16);
        String[] fist = {
                ".ssssssss.",
                "sffffffffs",
                "sfFfFfFfFs",
                "sffffffffs",
                "sffffffffs",
                "ssfffffffs",
                ".sffffffs.",
                ".sffffffs.",
                "..ssssss..",
        };
        cv.map(5, 2, fist, 's', BLUE[1], 'f', BLUE[2], 'F', BLUE[3]);           // the echo
        cv.map(2, 5, fist, 's', SKIN_LO, 'f', SKIN, 'F', SKIN_HI);
        return cv.outline(OUTLINE);
    }

    /** Flame Arrow: a streak of fire, white-hot at the head. */
    static Canvas iconFlameArrow() {
        Canvas cv = new Canvas("flame_arrow", 16, 16);
        cv.map(1, 1, new String[]{
                "...........yy.",
                ".........yYYy.",
                "........yYYo..",
                ".......oYYo...",
                "......oYo.....",
                ".....oYo......",
                "....oYo.......",
                "...oYo........",
                "..rYo.........",
                ".rro..........",
                "rro...........",
                ".r............",
        }, 'y', c(0xFFF4C0), 'Y', c(0xFFD040), 'o', c(0xF07020), 'r', c(0xA02010));
        return cv.outline(OUTLINE);
    }

    /** The sealed shrine: a dark shrine with a seal across its door. */
    static Canvas iconSealedShrine() {
        Canvas cv = new Canvas("sealed_shrine", 16, 16);
        cv.map(1, 1, new String[]{
                "......kk......",
                "..kkkkkkkkkk..",
                "kkkRRRRRRRRkkk",
                ".kRRRRRRRRRRk.",
                "...rr....rr...",
                "...rr.ww.rr...",
                "...rrwwwwrr...",
                "...rr.wm.rr...",
                "...rr.ww.rr...",
                "...rr....rr...",
                ".kkkkkkkkkkkk.",
                ".kkkkkkkkkkkk.",
        }, 'k', c(0x2A1A1A), 'R', RED[1], 'r', RED[0], 'w', c(0xF0E6C8), 'm', RED[2]);
        return cv.outline(OUTLINE);
    }

    /** Idle Transfiguration: a face sewn together from two halves. */
    static Canvas iconIdleTransfiguration() {
        Canvas cv = new Canvas("idle_transfiguration", 16, 16);
        cv.map(1, 1, new String[]{
                "...hhhhhhhh...",
                "..hhhhhhhhhh..",
                ".hpppppsPPPPh.",
                ".pppppsPPPPPP.",
                ".ppkkpsPPkkPP.",
                ".ppkkpsPPkkPP.",
                ".pppppsPPPPPP.",
                ".ppssssssPPPP.",
                ".pppsPPPPPPPP.",
                "..ppsPmmmmPP..",
                "...psPPPPPP...",
                "....sPPPPP....",
        }, 'h', c(0x5A6C8A), 'p', PALE, 'P', PALE_LO, 's', STITCH, 'k', c(0x30405A), 'm', c(0x5A2030));
        return cv.outline(OUTLINE);
    }

    /** Self-Transfiguration: a hand whose fingers stretch into spikes. */
    static Canvas iconSelfTransfiguration() {
        Canvas cv = new Canvas("self_transfiguration", 16, 16);
        cv.map(1, 1, new String[]{
                "..t...t...t...",
                "..t..tt..tt...",
                "..tt.tt..t....",
                "..pt.pt.pt....",
                "..pp.pp.pp....",
                "..pp.pp.pp.pp.",
                "..pppppppppp..",
                "..pppppppppp..",
                "...ppsssspp...",
                "...pPPPPPPp...",
                "....pPPPPp....",
                ".....pPPp.....",
        }, 't', c(0x8090A0), 'p', PALE, 'P', PALE_LO, 's', STITCH);
        return cv.outline(OUTLINE);
    }

    /** Reshape: a soul twisted into a spiral. */
    static Canvas iconReshape() {
        Canvas cv = new Canvas("reshape", 16, 16);
        for (double t = 0; t < 15; t += 0.05) {
            double r = 0.6 + t * 0.42, a = t * 1.15;
            int x = (int) Math.round(8 + Math.cos(a) * r - 0.5), y = (int) Math.round(8 + Math.sin(a) * r - 0.5);
            cv.set(x, y, t < 5 ? CYAN[3] : t < 10 ? CYAN[2] : CYAN[1]);
        }
        return cv.outline(OUTLINE);
    }

    /** Soul Grab: an open hand closing on a soul. */
    static Canvas iconSoulGrab() {
        Canvas cv = new Canvas("soul_grab", 16, 16);
        bevel(cv, teardrop(8, 5.5, 3.2, 0.5), CYAN[1], CYAN[2], CYAN[3]);
        cv.map(2, 7, new String[]{
                "p..........p",
                "pp.p.pp.p.pp",
                ".pppppppppp.",
                ".pppppppppp.",
                "..pPPPPPPp..",
                "...pPPPPp...",
                "....pPPp....",
                "....pPPp....",
        }, 'p', PALE, 'P', PALE_LO);
        return cv.outline(OUTLINE);
    }

    /** Self-Embodiment of Perfection: a dark dome sewn shut. */
    static Canvas iconSelfEmbodiment() {
        Canvas cv = new Canvas("self_embodiment_of_perfection", 16, 16);
        sphere(cv, 8, 8.5, 6.8, VOID);
        for (int x = 3; x <= 12; x++) {
            cv.set(x, 9, PALE);
            if (x % 2 == 1) { cv.set(x, 8, PALE_LO); cv.set(x, 10, PALE_LO); }
        }
        return cv.outline(OUTLINE);
    }

    /** Vessel: the eyes, with the marks beneath them. */
    static Canvas iconVessel() {
        Canvas cv = new Canvas("vessel", 16, 16);
        cv.map(1, 1, new String[]{
                "..ffffffffff..",
                ".ffffffffffff.",
                ".ffmmffffmmff.",
                ".ffffffffffff.",
                ".fkkkkffkkkkf.",
                ".kwwRwkfkwRwwk",
                ".fkkkkffkkkkf.",
                ".fmmffffffmmf.",
                ".fmmffffffmmf.",
                ".ffffffffffff.",
                "..ffffssffff..",
                "...ffffffff...",
        }, 'f', SKIN, 'm', c(0x1A1014), 'k', c(0x1A1014), 'w', c(0xF4ECE0), 'R', RED[2], 's', SKIN_LO);
        return cv.outline(OUTLINE);
    }

    public static void main(String[] args) throws IOException {
        // HUD
        sprite("hud/se_pip_full", pip("se_pip_full", BLUE, false));
        sprite("hud/se_pip_half", pip("se_pip_half", BLUE, true));
        sprite("hud/se_pip_empty", pip("se_pip_empty", null, false));
        sprite("hud/ability_slot", slot("ability_slot", false));
        sprite("hud/ability_slot_selected", slot("ability_slot_selected", true));
        for (int f = 0; f < 4; f++) sprite("hud/ability_toggle_frame_" + f, toggleFrame(f));
        sprite("hud/dome_ready", sealed("dome_ready", dome("dome_ready", VIOLET, 12).outline(OUTLINE)));
        Canvas backlash = dome("dome_backlash", RED, 12);
        backlash.map(4, 3, new String[]{".k..", "k...", ".kk.", "..k.", ".k.."}, 'k', c(0x1A0004));
        sprite("hud/dome_backlash", sealed("dome_backlash", backlash.outline(OUTLINE)));
        Canvas burnout = dome("dome_burnout", GREY, 12);
        sprite("hud/dome_burnout", sealed("dome_burnout", burnout.outline(OUTLINE)));

        // Screen
        sprite("screen/window", talismanWindow("window", 176, 182));
        sprite("screen/name_plate", namePlate());
        sprite("screen/scroll_slot", darkInset("scroll_slot", 8, 134, PAPER_EDGE, PAPER_L, TGOLD_D));
        sprite("screen/scroll_thumb", darkRaised("scroll_thumb", 6, 27, LACQ, TGOLD, TGOLD_D));
        sprite("screen/scroll_thumb_pressed", darkRaised("scroll_thumb_pressed", 6, 27, LACQ_L, TGOLD_L, TGOLD));
        sprite("screen/button", talismanButton("button", LACQ, LACQ_L, TGOLD_D, TGOLD));
        sprite("screen/button_highlighted", talismanButton("button_highlighted", SEAL, SEAL_L, TGOLD, TGOLD_L));
        sprite("screen/button_disabled", talismanButton("button_disabled", c(0x2A2220), c(0x332A27), c(0x4A403A), c(0x5A4E46)));

        // Icons
        sprite("icon/technique/spatial_manipulation", iconSpatial());
        sprite("icon/ability/red", iconRepulse());
        sprite("icon/ability/blue", iconAttract());
        sprite("icon/ability/hollow_purple", iconHollowPurple());
        sprite("icon/dome/sensory_void", iconSensoryVoid());
        sprite("icon/technique/fever_jackpot", iconFeverJackpot());
        sprite("icon/ability/shutter_strike", iconShutterStrike());
        sprite("icon/ability/pachinko_ricochet", iconPachinkoRicochet());
        sprite("icon/dome/idle_death_gamble", iconIdleDeathGamble());
        sprite("icon/basics/reinforcement", iconReinforcement());
        sprite("icon/basics/soul_strike", iconSoulStrike());
        sprite("icon/basics/in_the_zone", zoneFlame("in_the_zone_icon", 16));
        save(zoneFlame("in_the_zone", 18), TEXTURES.resolve("mob_effect/in_the_zone.png"));
        save(overloaded(), TEXTURES.resolve("mob_effect/overloaded.png"));
        save(effectIcon("primed", c(0xE0203A), c(0x140608)), TEXTURES.resolve("mob_effect/primed.png"));
        save(jackpotEffect(), TEXTURES.resolve("mob_effect/jackpot.png"));
        save(exhaustedEffect(), TEXTURES.resolve("mob_effect/exhausted.png"));
        save(effectIcon("disarmed", c(0xD02020), c(0x801010)), TEXTURES.resolve("mob_effect/disarmed.png"));
        save(effectIcon("stunned", c(0xD02020), c(0x801010)), TEXTURES.resolve("mob_effect/stunned.png"));
        save(effectIcon("cursed", c(0xD02020), c(0x801010)), TEXTURES.resolve("mob_effect/cursed.png"));
        sprite("icon/technique/straw_doll", iconStrawDoll());
        sprite("icon/technique/mahoragas_wheel", wheelIcon("mahoragas_wheel"));
        sprite("icon/ability/force_a_turn", iconForceTurn());
        sprite("icon/ability/mahoragas_strength", iconMahoragaStrength());
        sprite("icon/ability/sword_of_extermination", iconSwordOfExtermination());
        sprite("icon/ability/full_manifestation", iconFullManifestation());
        save(wheelSealItem(), TEXTURES.resolve("item/wheel_seal.png"));
        sprite("icon/ability/hammer_flick", iconHammerFlick());
        sprite("icon/ability/resonance", iconResonance());
        sprite("icon/ability/mass_resonance", iconMassResonance());
        save(dollScreen(), TEXTURES.resolve("gui/straw_doll.png"));
        save(nailItem(), TEXTURES.resolve("item/nail.png"));
        save(bloodNailItem(), TEXTURES.resolve("item/blood_nail.png"));
        save(dollItem(), TEXTURES.resolve("item/straw_doll.png"));
        save(dollModelSheet(), TEXTURES.resolve("item/straw_doll_model.png"));
        save(nailModelSheet(false), TEXTURES.resolve("item/nail_model.png"));
        save(nailModelSheet(true), TEXTURES.resolve("item/nail_model_blood.png"));
        save(hammerModelSheet(), TEXTURES.resolve("item/hammer_model.png"));
        sprite("icon/ability/nail_burst", iconNailBurst());

        sprite("icon/ability/express_line", iconExpressLine());
        sprite("icon/ability/dismantle", iconDismantle());
        sprite("icon/ability/divergent_fist", iconDivergentFist());
        sprite("icon/ability/flame_arrow", iconFlameArrow());
        sprite("icon/ability/sealed_shrine", iconSealedShrine());
        sprite("icon/ability/self_transfiguration", iconSelfTransfiguration());
        sprite("icon/ability/reshape", iconReshape());
        sprite("icon/ability/soul_grab", iconSoulGrab());
        sprite("icon/dome/self_embodiment_of_perfection", iconSelfEmbodiment());
        sprite("icon/technique/idle_transfiguration", iconIdleTransfiguration());
        sprite("icon/technique/vessel", iconVessel());

        // Particles
        Path particles = TEXTURES.resolve("particle");
        for (int g = 0; g < 4; g++) {
            save(particleMap("glyph" + g, GLYPHS[g], '#', GLYPH_HI, '+', GLYPH_LO),
                    particles.resolve("awakening_glyph_" + g + ".png"));
        }
        save(particleMap("pixel_shard", new String[]{"........", "...#....", "..#++...", ".#+++-..", "..-+-...", "...-....", "........", "........"},
                '#', c(0xFFFFFF), '+', CYAN[3], '-', BLUE[2]), particles.resolve("pixel_shard.png"));
        String[] spark = {"...r....", "...k....", "...k....", "rkkKkkr.", "...k....", "...k....", "...r....", "........"};
        save(particleMap("pixel_spark_black", spark, 'r', RED[2], 'k', c(0x1A0408), 'K', c(0x000000)),
                particles.resolve("pixel_spark_black.png"));
        save(particleMap("pixel_spark_red", spark, 'r', RED[1], 'k', RED[2], 'K', c(0xFFE08A)),
                particles.resolve("pixel_spark_red.png"));
        save(particleMap("reinforce_mote", new String[]{"........", "........", "...bb...", "..bLLb..", "..bLLb..", "...bb...", "........", "........"},
                'b', c(0x4FB8FF, 0x90), 'L', c(0xCFF0FF)), particles.resolve("reinforce_mote.png"));
        Canvas lattice = new Canvas("barrier_lattice", 8, 8);
        Shape h = hex(4, 4, 3.8), hi = hex(4, 4, 2.6);
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
            if (h.in(x + .5, y + .5) && !hi.in(x + .5, y + .5)) lattice.set(x, y, c(0x9FE8FF, 0xC0));
        }
        save(lattice, particles.resolve("barrier_lattice.png"));
        Canvas stalled = new Canvas("stalled", 8, 8);
        ring(stalled, 4, 4, 3.0, 1.0, c(0x9FE8FF, 0xE0));
        stalled.set(3, 3, c(0xFFFFFF)); stalled.set(4, 4, c(0xFFFFFF));
        save(stalled, particles.resolve("stalled.png"));
        double[] radii = {1.5, 2.3, 3.0, 3.7};
        int[] alphas = {0xFF, 0xD0, 0xA0, 0x70};
        for (int f = 0; f < 4; f++) {
            Canvas rip = new Canvas("ripple" + f, 8, 8);
            ring(rip, 4, 4, radii[f], 1.0, c(0xE8F8FF, alphas[f]));
            save(rip, particles.resolve("ripple_" + f + ".png"));
        }
        Canvas arc = new Canvas("ring_shard", 8, 8);
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
            double d = Math.hypot(x + .5, y + .5 - 8);
            if (d >= 5 && d <= 7 && x + .5 > 1) arc.set(x, y, d < 6 ? VIOLET[3] : VIOLET[2]);
        }
        save(arc, particles.resolve("ring_shard.png"));

        // Entity
        save(gravityOrb(), TEXTURES.resolve("entity/gravity_orb.png"));

        // Alert font
        alertFont();

        verify();
        if (args.length > 0) preview(Path.of(args[0]));
    }

    /** Re-reads every written PNG and checks its size; exits non-zero on any mismatch. */
    static void verify() throws IOException {
        int bad = 0;
        for (Written w : WRITTEN) {
            BufferedImage img = ImageIO.read(w.path.toFile());
            if (img == null || img.getWidth() != w.w || img.getHeight() != w.h) {
                System.err.println("SIZE MISMATCH: " + w.path);
                bad++;
            }
        }
        System.out.println("verified " + WRITTEN.size() + " textures, " + bad + " bad");
        if (bad > 0) System.exit(1);
    }

    /** Writes an 8x contact sheet on a checkerboard so the art can be checked by eye. */
    static void preview(Path out) throws IOException {
        int scale = 8, pad = 8, cols = 8, cell = 64 * scale / 2 + pad;
        int rows = (PREVIEW.size() + cols - 1) / cols;
        BufferedImage sheet = new BufferedImage(cols * cell, rows * cell, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < sheet.getHeight(); y++) for (int x = 0; x < sheet.getWidth(); x++) {
            sheet.setRGB(x, y, ((x / 16 + y / 16) % 2 == 0) ? 0xFF6E6E6E : 0xFF5A5A5A);
        }
        for (int i = 0; i < PREVIEW.size(); i++) {
            Canvas cv = PREVIEW.get(i);
            int s = Math.max(1, Math.min(scale, (cell - pad) / Math.max(cv.w, cv.h)));
            int ox = (i % cols) * cell, oy = (i / cols) * cell;
            for (int y = 0; y < cv.h * s; y++) for (int x = 0; x < cv.w * s; x++) {
                int p = cv.px[(y / s) * cv.w + x / s];
                int a = p >>> 24;
                if (a == 0) continue;
                int under = sheet.getRGB(ox + x, oy + y);
                int r = (((p >> 16) & 255) * a + ((under >> 16) & 255) * (255 - a)) / 255;
                int g = (((p >> 8) & 255) * a + ((under >> 8) & 255) * (255 - a)) / 255;
                int b = ((p & 255) * a + (under & 255) * (255 - a)) / 255;
                sheet.setRGB(ox + x, oy + y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }
        Files.createDirectories(out.toAbsolutePath().getParent());
        ImageIO.write(sheet, "png", out.toFile());
        System.out.println("preview " + out);
        // the alert card on its own at 4x, as it would look on a big screen
        Canvas card = alertSample();
        BufferedImage big = new BufferedImage(card.w * 4, card.h * 4, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < big.getHeight(); y++) for (int x = 0; x < big.getWidth(); x++) {
            int p = card.px[(y / 4) * card.w + x / 4];
            big.setRGB(x, y, (p >>> 24) == 0 ? 0xFF7A8A5A : p | 0xFF000000);
        }
        Path cardOut = out.resolveSibling("alert_card_preview.png");
        ImageIO.write(big, "png", cardOut.toFile());
        System.out.println("preview " + cardOut);
    }
}
