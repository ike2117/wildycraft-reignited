import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Puts pictures of any shape side by side at one height, each below its label: SideBySide sheet.png label picture.png label picture.png@x,y,width,height ... */
public final class SideBySide {
    private static final int HIGH = 900;
    private static final int BAR = 52;
    private static final int GAP = 10;

    public static void main(String[] args) throws IOException {
        int count = args.length / 2;
        BufferedImage[] pictures = new BufferedImage[count];
        int[] wide = new int[count];
        int all = -GAP;
        for (int i = 0; i < count; i++) {
            pictures[i] = read(args[2 * i + 2]);
            wide[i] = pictures[i].getWidth() * HIGH / pictures[i].getHeight();
            all += wide[i] + GAP;
        }
        BufferedImage sheet = new BufferedImage(all, HIGH + BAR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1E1E22));
        g.fillRect(0, 0, all, HIGH + BAR);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        g.setColor(Color.WHITE);
        int x = 0;
        for (int i = 0; i < count; i++) {
            g.drawString(args[2 * i + 1], x + 14, 36);
            g.drawImage(pictures[i], x, BAR, wide[i], HIGH, null);
            x += wide[i] + GAP;
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(args[0]));
    }

    /** A picture, or the part of it that its name gives. */
    private static BufferedImage read(String name) throws IOException {
        String[] file = name.split("@");
        BufferedImage whole = ImageIO.read(new File(file[0]));
        if (file.length == 1) {
            return whole;
        }
        String[] part = file[1].split(",");
        return whole.getSubimage(Integer.parseInt(part[0]), Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3]));
    }
}
