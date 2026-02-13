import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Главный класс для бенчмаркинга обработки изображений
 */
public class ImageProcessingBenchmark {

    private static final List<String> INPUT_FILES = List.of(
            "test_1024x768.jpg",
            "test_1280x960.jpg",
            "test_2048x1536.jpg"
    );

    private static final Path OUTPUT_DIR = Path.of("out");
    private static final int[] THREAD_COUNTS = {1, 2, 4, 6, 8, 10, 12, 14, 16};
    private static final int RUNS = 3;

    public static void main(String[] args) throws Exception {
        prepareOutputDirectory();

        BenchmarkConfig config = new BenchmarkConfig(40, 25, 3);
        ImageProcessor processor = new ImageProcessor(config);

        System.out.println("=".repeat(80));
        System.out.println("БЕНЧМАРКИНГ ОБРАБОТКИ ИЗОБРАЖЕНИЙ");
        System.out.println("=".repeat(80));
        System.out.println(config);
        System.out.println("Количество прогонов: " + RUNS);
        System.out.println("Выходная директория: " + OUTPUT_DIR.toAbsolutePath());
        System.out.println("=".repeat(80));

        for (String inputFile : INPUT_FILES) {
            runBenchmarkForFile(inputFile, processor);
        }
    }

    private static void runBenchmarkForFile(String inputFile, ImageProcessor processor)
            throws IOException {

        Path inputPath = Path.of(inputFile);
        if (!Files.exists(inputPath)) {
            System.err.println("Файл не найден: " + inputPath.toAbsolutePath());
            return;
        }

        BufferedImage image = loadImage(inputPath);
        System.out.printf("%nФайл: %s (%dx%d)%n",
                inputFile, image.getWidth(), image.getHeight());
        System.out.println("-".repeat(80));

        for (int threadCount : THREAD_COUNTS) {
            BenchmarkResult result = runBenchmark(image, processor, threadCount);
            printResult(result);

            saveResult(result.processedImage(), inputFile, threadCount);
        }
    }

    private static BenchmarkResult runBenchmark(
            BufferedImage image,
            ImageProcessor processor,
            int threadCount) {

        long totalTime = 0;
        BufferedImage lastResult = null;

        for (int run = 0; run < RUNS; run++) {
            long startTime = System.nanoTime();
            lastResult = processor.process(image, threadCount);
            long endTime = System.nanoTime();

            totalTime += (endTime - startTime);
        }

        double averageMs = (totalTime / RUNS) / 1_000_000.0;
        return new BenchmarkResult(threadCount, averageMs, lastResult);
    }

    private static void printResult(BenchmarkResult result) {
        System.out.printf("  Потоки: %2d | Среднее время: %8.2f ms%n",
                result.threadCount(), result.averageTimeMs());
    }

    private static void saveResult(BufferedImage image, String originalName, int threadCount)
            throws IOException {

        String baseName = stripExtension(originalName);
        String outputName = String.format("%s_processed_threads_%d.png", baseName, threadCount);
        Path outputPath = OUTPUT_DIR.resolve(outputName);

        ImageIO.write(image, "png", outputPath.toFile());
    }

    private static BufferedImage loadImage(Path path) throws IOException {
        BufferedImage original = ImageIO.read(path.toFile());
        if (original == null) {
            throw new IOException("Не удалось прочитать изображение: " + path);
        }
        return convertToIntRGB(original);
    }

    private static BufferedImage convertToIntRGB(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_INT_RGB) {
            return image;
        }

        BufferedImage converted = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = converted.createGraphics();
        try {
            g.drawImage(image, 0, 0, null);
        } finally {
            g.dispose();
        }

        return converted;
    }

    private static void prepareOutputDirectory() throws IOException {
        if (Files.exists(OUTPUT_DIR)) {
            cleanDirectory(OUTPUT_DIR);
        } else {
            Files.createDirectories(OUTPUT_DIR);
        }
    }

    private static void cleanDirectory(Path directory) throws IOException {
        Files.list(directory)
                .filter(Files::isRegularFile)
                .forEach(path -> {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        System.err.println("Не удалось удалить: " + path);
                    }
                });
    }

    private static String stripExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex >= 0 ? filename.substring(0, dotIndex) : filename;
    }

    /**
     * Результат бенчмаркинга
     */
    private record BenchmarkResult(
            int threadCount,
            double averageTimeMs,
            BufferedImage processedImage
    ) {}
}