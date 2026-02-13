import java.awt.image.BufferedImage;

/**
 * Класс для сдвига изображения
 */
public class ImageShifter {

    private final BenchmarkConfig config;

    public ImageShifter(BenchmarkConfig config) {
        this.config = config;
    }

    public BufferedImage shift(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] sourcePixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] targetPixels = new int[width * height];

        for (int y = 0; y < height; y++) {
            shiftRow(sourcePixels, targetPixels, y, width, height);
        }

        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        result.setRGB(0, 0, width, height, targetPixels, 0, width);

        return result;
    }

    private void shiftRow(int[] source, int[] target, int y, int width, int height) {
        int sourceY = y - config.shiftY();
        int rowOffset = y * width;

        for (int x = 0; x < width; x++) {
            int sourceX = x - config.shiftX();
            int targetIndex = rowOffset + x;

            if (isWithinBounds(sourceX, sourceY, width, height)) {
                target[targetIndex] = source[sourceY * width + sourceX];
            } else {
                target[targetIndex] = config.fillColor();
            }
        }
    }

    private boolean isWithinBounds(int x, int y, int width, int height) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
}