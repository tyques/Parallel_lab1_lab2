import java.awt.image.BufferedImage;
import java.util.concurrent.*;

/**
 * Процессор изображений
 */
public class ImageProcessor {

    private final BenchmarkConfig config;

    public ImageProcessor(BenchmarkConfig config) {
        this.config = config;
    }

    /**
     * Обработка изображения с указанным количеством потоков
     */
    public BufferedImage process(BufferedImage source, int threadCount) {
        BufferedImage shifted = new ImageShifter(config).shift(source);
        return new ImageBlurrer(config, threadCount).blur(shifted);
    }
}