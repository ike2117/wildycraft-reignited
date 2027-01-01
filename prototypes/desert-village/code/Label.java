import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Writes a line above a picture: Label.java from to text. */
public final class Label {
    private static final int BAR = 56;

    public static void main(String[] args) throws IOException {
        BufferedImage picture = ImageIO.read(new File(args[0]));
        BufferedImage sheet = new BufferedImage(picture.getWidth(), picture.getHeight() + BAR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1E1E22));
        g.fillRect(0, 0, sheet.getWidth(), BAR);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        g.setColor(Color.WHITE);
        g.drawString(args[2], 18, 39);
        g.drawImage(picture, 0, BAR, null);
        g.dispose();
        ImageIO.write(sheet, "png", new File(args[1]));
    }
}
