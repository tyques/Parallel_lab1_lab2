import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Класс для применения свертки с фильтром повышения контраста
 * Использует kernel из GIMP: Sharpen (Edge enhance)
 */
public class ContrastEnhancer {

    private final int threadCount;

//    private static final float[][] CONTRAST_KERNEL = {
//            {  0, -1,  0 },
//            { -1,  5, -1 },
//            {  0, -1,  0 }
//    };

    // Альтернативный вариант - более сильное повышение контраста:
     private static final float[][] CONTRAST_KERNEL = {
         { -1, -1, -1 },
         { -1,  9, -1 },
         { -1, -1, -1 }
     };

    private final int kernelSize;
    private final int kernelRadius;

    public ContrastEnhancer(int threadCount) {
        this.threadCount = threadCount;
        this.kernelSize = CONTRAST_KERNEL.length;
        this.kernelRadius = kernelSize / 2;
    }

    /**
     * Применяет фильтр повышения контраста
     */
    public BufferedImage enhance(BufferedImage source) {
        return threadCount == 1
                ? enhanceSingleThreaded(source)
                : enhanceMultiThreaded(source);
    }

    private BufferedImage enhanceSingleThreaded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] inputPixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] outputPixels = new int[width * height];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                outputPixels[y * width + x] = applyKernel(inputPixels, x, y, width, height);
            }
        }

        return createImageFromPixels(outputPixels, width, height);
    }

    private BufferedImage enhanceMultiThreaded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] inputPixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] outputPixels = new int[width * height];

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        try {
            List<Future<?>> futures = submitEnhanceTasks(
                    executor, inputPixels, outputPixels, width, height
            );
            waitForCompletion(futures);
        } finally {
            executor.shutdown();
        }

        return createImageFromPixels(outputPixels, width, height);
    }

    private List<Future<?>> submitEnhanceTasks(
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

            EnhanceTask task = new EnhanceTask(input, output, startRow, endRow, width, height);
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
                throw new RuntimeException("Ошибка при повышении контраста", e);
            }
        }
    }

    /**
     * Применяет kernel свертки к одному пикселю
     */
    private int applyKernel(int[] pixels, int x, int y, int width, int height) {
        float sumR = 0, sumG = 0, sumB = 0;

        for (int ky = 0; ky < kernelSize; ky++) {
            for (int kx = 0; kx < kernelSize; kx++) {
                int px = clamp(x + kx - kernelRadius, 0, width - 1);
                int py = clamp(y + ky - kernelRadius, 0, height - 1);

                int pixel = pixels[py * width + px];
                float weight = CONTRAST_KERNEL[ky][kx];

                sumR += ((pixel >> 16) & 0xFF) * weight;
                sumG += ((pixel >> 8) & 0xFF) * weight;
                sumB += (pixel & 0xFF) * weight;
            }
        }

        int r = clamp((int) sumR, 0, 255);
        int g = clamp((int) sumG, 0, 255);
        int b = clamp((int) sumB, 0, 255);

        return (r << 16) | (g << 8) | b;
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private BufferedImage createImageFromPixels(int[] pixels, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    /**
     * Задача повышения контраста части изображения
     */
    private class EnhanceTask implements Runnable {

        private final int[] input;
        private final int[] output;
        private final int startRow;
        private final int endRow;
        private final int width;
        private final int height;

        EnhanceTask(int[] input, int[] output, int startRow, int endRow, int width, int height) {
            this.input = input;
            this.output = output;
            this.startRow = startRow;
            this.endRow = endRow;
            this.width = width;
            this.height = height;
        }

        @Override
        public void run() {
            for (int y = startRow; y < endRow; y++) {
                for (int x = 0; x < width; x++) {
                    output[y * width + x] = applyKernel(input, x, y, width, height);
                }
            }
        }
    }
}