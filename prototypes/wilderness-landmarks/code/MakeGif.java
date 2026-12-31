import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/** java MakeGif.java out.gif frame.png ...: the middle of the frames at half size, 15 for each second, forever. */
public final class MakeGif {
    private static final int WIDTH = 640;
    private static final int HEIGHT = 540;

    public static void main(String[] args) throws Exception {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("gif").next();
        File file = new File(args[0]);
        Files.deleteIfExists(file.toPath());
        try (ImageOutputStream out = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(out);
            writer.prepareWriteSequence(null);
            for (int i = 1; i < args.length; i++) {
                BufferedImage whole = ImageIO.read(new File(args[i]));
                BufferedImage small = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = small.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int w = whole.getWidth() / 2;
                g.drawImage(whole, (WIDTH - w) / 2, 0, w, whole.getHeight() / 2, null);
                g.dispose();
                IIOMetadata data = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(small), null);
                String format = "javax_imageio_gif_image_1.0";
                IIOMetadataNode root = new IIOMetadataNode(format);
                IIOMetadataNode control = new IIOMetadataNode("GraphicControlExtension");
                control.setAttribute("disposalMethod", "none");
                control.setAttribute("userInputFlag", "FALSE");
                control.setAttribute("transparentColorFlag", "FALSE");
                // GIF counts in hundredths of a second: 7, 7 and 6 make 15 frames a second.
                control.setAttribute("delayTime", i % 3 == 0 ? "6" : "7");
                control.setAttribute("transparentColorIndex", "0");
                root.appendChild(control);
                if (i == 1) {
                    IIOMetadataNode list = new IIOMetadataNode("ApplicationExtensions");
                    IIOMetadataNode loop = new IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID", "NETSCAPE");
                    loop.setAttribute("authenticationCode", "2.0");
                    loop.setUserObject(new byte[]{1, 0, 0});
                    list.appendChild(loop);
                    root.appendChild(list);
                }
                data.mergeTree(format, root);
                writer.writeToSequence(new IIOImage(small, null, data), null);
            }
            writer.endWriteSequence();
        }
    }
}
