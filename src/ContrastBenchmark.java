import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Бенчмаркинг обработки изображений: инверсия + контраст
 */
public class ContrastBenchmark {

    private static final List<String> INPUT_FILES = List.of(
            "test_1024x768.jpg",
            "test_1280x960.jpg",
            "test2_2048x1536.jpeg"
    );

    private static final Path OUTPUT_DIR = Path.of("out_contrast");
    private static final int[] THREAD_COUNTS = {1, 2, 4, 6, 8, 10, 12, 14, 16};
    private static final int RUNS = 3;
    private static final int PROGRAM_RESTARTS = 3;

    public static void main(String[] args) throws Exception {
        prepareOutputDirectory();

        ContrastConfig config = new ContrastConfig();
        ContrastImageProcessor processor = new ContrastImageProcessor(config);

        printHeader(config);

        for (String inputFile : INPUT_FILES) {
            runCompleteTest(inputFile, processor);
        }
    }

    /**
     * Троекратный перезапуск программы для одного изображения
     */
    private static void runCompleteTest(String inputFile, ContrastImageProcessor processor)
            throws IOException, InterruptedException {

        Path inputPath = Path.of(inputFile);
        if (!Files.exists(inputPath)) {
            System.err.println("Файл не найден: " + inputPath.toAbsolutePath());
            return;
        }

        BufferedImage image = loadImage(inputPath);

        System.out.printf("%n%n" + "=".repeat(80) + "%n");
        System.out.printf("📷 ИЗОБРАЖЕНИЕ: %s (%dx%d)%n",
                inputFile, image.getWidth(), image.getHeight());
        System.out.printf("=".repeat(80) + "%n");

        for (int threadCount : THREAD_COUNTS) {
            double[] restartTimes = new double[PROGRAM_RESTARTS];

            for (int restart = 0; restart < PROGRAM_RESTARTS; restart++) {
                System.gc();
                Thread.sleep(100);

                BenchmarkResult result = runBenchmark(image, processor, threadCount);
                restartTimes[restart] = result.averageTimeMs();

                if (restart == 0 && shouldSaveResult(threadCount)) {
                    saveResult(result.processedImage(), inputFile, threadCount);
                }
            }

            double overallAverage = calculateAverage(restartTimes);
            printDetailedResult(threadCount, restartTimes, overallAverage);
        }
    }

    /**
     * Запуск бенчмарка (RUNS прогонов для усреднения)
     */
    private static BenchmarkResult runBenchmark(
            BufferedImage image,
            ContrastImageProcessor processor,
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

    private static void printDetailedResult(
            int threadCount,
            double[] restartTimes,
            double overallAverage) {

        System.out.printf("  Потоки: %2d │ ", threadCount);

        for (int i = 0; i < restartTimes.length; i++) {
            System.out.printf("Запуск %d: %7.2f ms │ ", i + 1, restartTimes[i]);
        }

        System.out.printf("Среднее: %7.2f ms%n", overallAverage);
    }

    private static double calculateAverage(double[] values) {
        double sum = 0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.length;
    }

    private static boolean shouldSaveResult(int threadCount) {
        // Сохраняем результаты для 1, 8 и 16 потоков
        return threadCount == 1 || threadCount == 8 || threadCount == 16;
    }

    private static void saveResult(BufferedImage image, String originalName, int threadCount)
            throws IOException {

        String baseName = stripExtension(originalName);
        String outputName = String.format("%s_contrast_threads_%d.png", baseName, threadCount);
        Path outputPath = OUTPUT_DIR.resolve(outputName);

        ImageIO.write(image, "png", outputPath.toFile());
        System.out.printf("       ✓ Сохранено: %s%n", outputName);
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

    private static void printHeader(ContrastConfig config) {
        System.out.println("=".repeat(80));
        System.out.println("БЕНЧМАРКИНГ: ИНВЕРСИЯ + ПОВЫШЕНИЕ КОНТРАСТА");
        System.out.println("=".repeat(80));
        System.out.println(config);
        System.out.println("Количество прогонов на тест: " + RUNS);
        System.out.println("Количество перезапусков программы: " + PROGRAM_RESTARTS);
        System.out.println("Выходная директория: " + OUTPUT_DIR.toAbsolutePath());
        System.out.println("Ядро свертки: Sharpen (Edge enhance) 3x3");
        System.out.println("=".repeat(80));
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