import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Neutral placeholder cards for the pictures beside the Roll button (the owner supplies the real art). */
public class RollPlaceholders {
    public static void main(String[] a) throws Exception {
        String[][] s = {{"idle", "IDLE", "8A6BB8"}, {"spin", "SPIN", "C9A33A"}, {"win", "WIN", "5BAF5B"}};
        for (String[] c : s) {
            BufferedImage img = new BufferedImage(64, 80, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setColor(new Color(0xE8D9B0)); g.fillRect(2, 2, 60, 76);
            Color accent = new Color(Integer.parseInt(c[2], 16));
            g.setColor(accent);
            for (int i = 0; i < 64; i += 4) { g.fillRect(i, 0, 2, 2); g.fillRect(i, 78, 2, 2); }
            for (int i = 0; i < 80; i += 4) { g.fillRect(0, i, 2, 2); g.fillRect(62, i, 2, 2); }
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setFont(new Font("Dialog", Font.BOLD, 30));
            g.drawString("?", 32 - g.getFontMetrics().stringWidth("?") / 2, 42);
            g.setColor(new Color(0x4A3828));
            g.setFont(new Font("Dialog", Font.BOLD, 11));
            g.drawString(c[1], 32 - g.getFontMetrics().stringWidth(c[1]) / 2, 60);
            g.setFont(new Font("Dialog", Font.PLAIN, 8));
            g.drawString("your image", 32 - g.getFontMetrics().stringWidth("your image") / 2, 72);
            ImageIO.write(img, "png", new File("src/main/resources/assets/spiritarts/textures/gui/roll/roll_" + c[0] + ".png"));
        }
    }
}
