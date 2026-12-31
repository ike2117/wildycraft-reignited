import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Puts pictures side by side, each below its label: Compare sheet.png label picture.png label picture.png ... */
public final class Compare {
    private static final int WIDE = 1280;
    private static final int HIGH = 720;
    private static final int BAR = 44;
    private static final int GAP = 8;

    public static void main(String[] args) throws IOException {
        int count = args.length / 2;
        BufferedImage sheet = new BufferedImage(count * (WIDE + GAP) - GAP, HIGH + BAR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1E1E22));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        g.setColor(Color.WHITE);
        for (int i = 0; i < count; i++) {
            g.drawString(args[2 * i + 1], i * (WIDE + GAP) + 14, 32);
            g.drawImage(ImageIO.read(new File(args[2 * i + 2])), i * (WIDE + GAP), BAR, WIDE, HIGH, null);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
