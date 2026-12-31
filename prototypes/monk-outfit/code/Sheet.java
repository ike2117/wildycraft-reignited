import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Pictures below their labels, cut at the top and bottom but never scaled: Sheet sheet.png columns top height label picture.png ... */
public final class Sheet {
    private static final int BAR = 64;
    private static final int GAP = 8;

    public static void main(String[] args) throws IOException {
        int columns = Integer.parseInt(args[1]);
        int top = Integer.parseInt(args[2]);
        int high = Integer.parseInt(args[3]);
        int count = (args.length - 4) / 2;
        int wide = 1920;
        int rows = (count + columns - 1) / columns;
        BufferedImage sheet = new BufferedImage(columns * (wide + GAP) - GAP, rows * (high + BAR), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1E1E22));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        g.setColor(Color.WHITE);
        for (int i = 0; i < count; i++) {
            int x = i % columns * (wide + GAP);
            int y = i / columns * (high + BAR);
            g.drawString(args[4 + 2 * i], x + 18, y + 44);
            g.drawImage(ImageIO.read(new File(args[5 + 2 * i])).getSubimage(0, top, wide, high), x, y + BAR, null);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
