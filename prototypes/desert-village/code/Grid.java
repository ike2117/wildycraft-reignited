import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Puts pictures in rows, each below its label: Grid sheet.png columns width label picture.png label picture.png ... */
public final class Grid {
    private static final int BAR = 48;
    private static final int GAP = 8;
    /** The line that Label.java wrote above a picture is left out. */
    private static final int LABELLED = 1136;
    private static final int LINE = 56;

    public static void main(String[] args) throws IOException {
        int columns = Integer.parseInt(args[1]);
        int wide = Integer.parseInt(args[2]);
        int high = wide * 9 / 16;
        int count = (args.length - 3) / 2;
        int rows = (count + columns - 1) / columns;
        BufferedImage sheet = new BufferedImage(columns * (wide + GAP) - GAP, rows * (high + BAR + GAP) - GAP, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1E1E22));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        g.setColor(Color.WHITE);
        for (int i = 0; i < count; i++) {
            int x = i % columns * (wide + GAP);
            int y = i / columns * (high + BAR + GAP);
            BufferedImage picture = ImageIO.read(new File(args[2 * i + 4]));
            int from = picture.getHeight() == LABELLED ? LINE : 0;
            g.drawString(args[2 * i + 3], x + 14, y + 34);
            g.drawImage(picture, x, y + BAR, x + wide, y + BAR + high, 0, from, picture.getWidth(), picture.getHeight(), null);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
