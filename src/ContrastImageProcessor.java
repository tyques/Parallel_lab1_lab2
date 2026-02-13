import java.awt.image.BufferedImage;

/**
    Инверсия + повышение контраста
 */
public class ContrastImageProcessor {

    private final ContrastConfig config;

    public ContrastImageProcessor(ContrastConfig config) {
        this.config = config;
    }

    /**
     * Полная обработка: инверсия → повышение контраста
     */
    public BufferedImage process(BufferedImage source, int threadCount) {
        BufferedImage result = source;

        if (config.enableInversion()) {
            result = new ImageInverter(threadCount).invert(result);
        }

        if (config.enableContrast()) {
            result = new ContrastEnhancer(threadCount).enhance(result);
        }

        return result;
    }
}