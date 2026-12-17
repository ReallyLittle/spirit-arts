import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Labeled placeholder cards for the five mascot poses beside the roll screen (the owner supplies the real art). */
public class RollPlaceholders {
    public static void main(String[] a) throws Exception {
        String[][] s = {
                {"sit", "SIT", "sitting,", "thinking", "8A6BB8"},
                {"point", "POINT", "pointing", "left", "3A8AC9"},
                {"peek", "PEEK", "leaning in,", "pointing", "C9A33A"},
                {"stick", "STICK", "pointer", "stick", "C96A3A"},
                {"wave", "WAVE", "waving,", "happy", "5BAF5B"}};
        for (String[] c : s) {
            BufferedImage img = new BufferedImage(64, 80, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setColor(new Color(0xE8D9B0)); g.fillRect(2, 2, 60, 76);
            Color accent = new Color(Integer.parseInt(c[4], 16));
            g.setColor(accent);
            for (int i = 0; i < 64; i += 4) { g.fillRect(i, 0, 2, 2); g.fillRect(i, 78, 2, 2); }
            for (int i = 0; i < 80; i += 4) { g.fillRect(0, i, 2, 2); g.fillRect(62, i, 2, 2); }
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setFont(new Font("Dialog", Font.BOLD, 22));
            g.drawString("?", 32 - g.getFontMetrics().stringWidth("?") / 2, 26);
            g.setColor(new Color(0x4A3828));
            g.setFont(new Font("Dialog", Font.BOLD, 12));
            g.drawString(c[1], 32 - g.getFontMetrics().stringWidth(c[1]) / 2, 42);
            g.setFont(new Font("Dialog", Font.PLAIN, 9));
            g.drawString(c[2], 32 - g.getFontMetrics().stringWidth(c[2]) / 2, 54);
            g.drawString(c[3], 32 - g.getFontMetrics().stringWidth(c[3]) / 2, 63);
            g.setColor(accent.darker());
            g.setFont(new Font("Dialog", Font.PLAIN, 8));
            String f = "roll_" + c[0] + ".png";
            g.drawString(f, 32 - g.getFontMetrics().stringWidth(f) / 2, 74);
            ImageIO.write(img, "png", new File("src/main/resources/assets/spiritarts/textures/gui/roll/" + f));
        }
    }
}
