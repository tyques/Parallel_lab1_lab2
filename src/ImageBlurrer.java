import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Класс для размытия изображения с поддержкой многопоточности
 * Принцип Dependency Inversion: зависит от абстракции (ExecutorService)
 */
public class ImageBlurrer {

    private final BenchmarkConfig config;
    private final int threadCount;

    public ImageBlurrer(BenchmarkConfig config, int threadCount) {
        this.config = config;
        this.threadCount = threadCount;
    }

    public BufferedImage blur(BufferedImage source) {
        if (config.blurRadius() <= 0) {
            return source;
        }

        return threadCount == 1
                ? blurSingleThreaded(source)
                : blurMultiThreaded(source);
    }

    private BufferedImage blurSingleThreaded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] inputPixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] outputPixels = new int[width * height];

        BlurTask task = new BlurTask(inputPixels, outputPixels, 0, height, width, height);
        task.run();

        return createImageFromPixels(outputPixels, width, height);
    }

    private BufferedImage blurMultiThreaded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] inputPixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] outputPixels = new int[width * height];

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        try {
            List<Future<?>> futures = submitBlurTasks(
                    executor, inputPixels, outputPixels, width, height
            );
            waitForCompletion(futures);
        } finally {
            executor.shutdown();
        }

        return createImageFromPixels(outputPixels, width, height);
    }

    private List<Future<?>> submitBlurTasks(
            ExecutorService executor,
            int[] input,
            int[] output,
            int width,
            int height) {

        List<Future<?>> futures = new ArrayList<>();
        int rowsPerThread = Math.max(1, height / threadCount);

        for (int i = 0; i < threadCount; i++) {
            int startRow = i * rowsPerThread;
            int endRow = (i == threadCount - 1) ? height : (i + 1) * rowsPerThread;

            if (startRow >= height) break;

            BlurTask task = new BlurTask(input, output, startRow, endRow, width, height);
            futures.add(executor.submit(task));
        }

        return futures;
    }

    private void waitForCompletion(List<Future<?>> futures) {
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (InterruptedException | ExecutionException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Ошибка при размытии изображения", e);
            }
        }
    }

    private BufferedImage createImageFromPixels(int[] pixels, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    /**
     * Задача размытия части изображения
     * Принцип Single Responsibility: размытие диапазона строк
     */
    private class BlurTask implements Runnable {

        private final int[] input;
        private final int[] output;
        private final int startRow;
        private final int endRow;
        private final int width;
        private final int height;

        BlurTask(int[] input, int[] output, int startRow, int endRow, int width, int height) {
            this.input = input;
            this.output = output;
            this.startRow = startRow;
            this.endRow = endRow;
            this.width = width;
            this.height = height;
        }

        @Override
        public void run() {
            int radius = config.blurRadius();
            int kernelSize = 2 * radius + 1;
            int area = kernelSize * kernelSize;

            for (int y = startRow; y < endRow; y++) {
                for (int x = 0; x < width; x++) {
                    output[y * width + x] = blurPixel(x, y, radius, area);
                }
            }
        }

        private int blurPixel(int x, int y, int radius, int area) {
            long sumR = 0, sumG = 0, sumB = 0;

            for (int ky = -radius; ky <= radius; ky++) {
                int sy = clamp(y + ky, 0, height - 1);
                int rowOffset = sy * width;

                for (int kx = -radius; kx <= radius; kx++) {
                    int sx = clamp(x + kx, 0, width - 1);
                    int pixel = input[rowOffset + sx];

                    sumR += (pixel >>> 16) & 0xFF;
                    sumG += (pixel >>> 8) & 0xFF;
                    sumB += pixel & 0xFF;
                }
            }

            int r = (int) (sumR / area);
            int g = (int) (sumG / area);
            int b = (int) (sumB / area);

            return (r << 16) | (g << 8) | b;
        }

        private int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(value, max));
        }
    }
}