import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Генератор тестовых изображений
 */
public class TestImageGenerator {

    private static final List<ImageSpec> TEST_SPECS = List.of(
            new ImageSpec(1024, 768),
            new ImageSpec(1280, 960),
            new ImageSpec(2048, 1536)
    );

    public static void main(String[] args) throws IOException {
        Path outputDir = Path.of(".");

        for (ImageSpec spec : TEST_SPECS) {
            generateTestImage(spec, outputDir);
        }

        System.out.println("Тестовые изображения созданы!");
    }

    private static void generateTestImage(ImageSpec spec, Path outputDir) throws IOException {
        BufferedImage image = createImage(spec);
        String filename = String.format("test_%dx%d.jpg", spec.width(), spec.height());
        Path outputPath = outputDir.resolve(filename);

        ImageIO.write(image, "jpg", outputPath.toFile());
        System.out.printf("Создано: %s (%.2f MB)%n",
                filename,
                Files.size(outputPath) / (1024.0 * 1024.0));
    }

    private static BufferedImage createImage(ImageSpec spec) {
        BufferedImage image = new BufferedImage(
                spec.width(),
                spec.height(),
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g2d = image.createGraphics();
        try {
            setupRenderingHints(g2d);
            drawBackground(g2d, spec);
            drawShapes(g2d, spec);
            drawLabel(g2d, spec);
        } finally {
            g2d.dispose();
        }

        return image;
    }

    private static void setupRenderingHints(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
    }

    private static void drawBackground(Graphics2D g2d, ImageSpec spec) {
        GradientPaint gradient = new GradientPaint(
                0, 0, Color.BLUE,
                spec.width(), spec.height(), Color.RED
        );
        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, spec.width(), spec.height());
    }

    private static void drawShapes(Graphics2D g2d, ImageSpec spec) {
        int w = spec.width();
        int h = spec.height();

        g2d.setColor(Color.YELLOW);
        g2d.fillOval(w / 4, h / 4, w / 2, h / 2);

        g2d.setColor(Color.GREEN);
        g2d.fillRect(w / 3, h / 3, w / 3, h / 3);
    }

    private static void drawLabel(Graphics2D g2d, ImageSpec spec) {
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 48));
        String label = spec.width() + "x" + spec.height();
        g2d.drawString(label, 50, 100);
    }
}