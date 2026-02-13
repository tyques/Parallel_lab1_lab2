import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Класс для инверсии цветов изображения
 */
public class ImageInverter {

    private final int threadCount;

    public ImageInverter(int threadCount) {
        this.threadCount = threadCount;
    }

    /**
     * Инвертирует цвета изображения: newValue = 255 - oldValue
     */
    public BufferedImage invert(BufferedImage source) {
        return threadCount == 1
                ? invertSingleThreaded(source)
                : invertMultiThreaded(source);
    }

    private BufferedImage invertSingleThreaded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] inputPixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] outputPixels = new int[width * height];

        for (int i = 0; i < inputPixels.length; i++) {
            outputPixels[i] = invertPixel(inputPixels[i]);
        }

        return createImageFromPixels(outputPixels, width, height);
    }

    private BufferedImage invertMultiThreaded(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();

        int[] inputPixels = source.getRGB(0, 0, width, height, null, 0, width);
        int[] outputPixels = new int[width * height];

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        try {
            List<Future<?>> futures = submitInvertTasks(
                    executor, inputPixels, outputPixels, height
            );
            waitForCompletion(futures);
        } finally {
            executor.shutdown();
        }

        return createImageFromPixels(outputPixels, width, height);
    }

    private List<Future<?>> submitInvertTasks(
            ExecutorService executor,
            int[] input,
            int[] output,
            int height) {

        List<Future<?>> futures = new ArrayList<>();
        int rowsPerThread = Math.max(1, height / threadCount);
        int width = input.length / height;

        for (int i = 0; i < threadCount; i++) {
            int startRow = i * rowsPerThread;
            int endRow = (i == threadCount - 1) ? height : (i + 1) * rowsPerThread;

            if (startRow >= height) break;

            InvertTask task = new InvertTask(input, output, startRow, endRow, width);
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
                throw new RuntimeException("Ошибка при инверсии изображения", e);
            }
        }
    }

    private int invertPixel(int pixel) {
        int r = (pixel >> 16) & 0xFF;
        int g = (pixel >> 8) & 0xFF;
        int b = pixel & 0xFF;

        int invR = 255 - r;
        int invG = 255 - g;
        int invB = 255 - b;

        return (invR << 16) | (invG << 8) | invB;
    }

    private BufferedImage createImageFromPixels(int[] pixels, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    private class InvertTask implements Runnable {

        private final int[] input;
        private final int[] output;
        private final int startRow;
        private final int endRow;
        private final int width;

        InvertTask(int[] input, int[] output, int startRow, int endRow, int width) {
            this.input = input;
            this.output = output;
            this.startRow = startRow;
            this.endRow = endRow;
            this.width = width;
        }

        @Override
        public void run() {
            for (int y = startRow; y < endRow; y++) {
                int rowOffset = y * width;
                for (int x = 0; x < width; x++) {
                    int index = rowOffset + x;
                    output[index] = invertPixel(input[index]);
                }
            }
        }
    }
}