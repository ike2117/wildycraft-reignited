import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Puts pictures of M and C side by side: Compare folder m_1_x.png c_1_x.png ... writes folder/compare_1_x.png. */
public final class Compare {
    private static final int WIDE = 1280;
    private static final int HIGH = 720;
    private static final int BAR = 44;

    public static void main(String[] args) throws IOException {
        for (int i = 1; i + 1 < args.length; i += 2) {
            BufferedImage sheet = new BufferedImage(2 * WIDE + 8, HIGH + BAR, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = sheet.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0x1E1E22));
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            g.setColor(Color.WHITE);
            g.drawString("M  mixed: vanilla houses in our materials, reworked signature buildings", 14, 31);
            g.drawString("C  custom: every building our own", WIDE + 22, 31);
            for (int side = 0; side < 2; side++) {
                g.drawImage(ImageIO.read(new File(args[i + side])), side * (WIDE + 8), BAR, WIDE, HIGH, null);
            }
            g.dispose();
            ImageIO.write(sheet, "png", new File(args[0], "compare" + new File(args[i]).getName().substring(1)));
        }
    }
}
