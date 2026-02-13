/**
 * Конфигурация параметров обработки изображения
 */
public record BenchmarkConfig(
        int shiftX,
        int shiftY,
        int blurRadius,
        int fillColor
) {

    public BenchmarkConfig(int shiftX, int shiftY, int blurRadius) {
        this(shiftX, shiftY, blurRadius, createFillColor(187, 38, 73));
    }

    private static int createFillColor(int r, int g, int b) {
        return (r << 16) | (g << 8) | b;
    }

    @Override
    public String toString() {
        return String.format(
                "Конфигурация: сдвиг=(%d, %d), радиус размытия=%d, цвет заливки=RGB(%d,%d,%d)",
                shiftX, shiftY, blurRadius,
                (fillColor >> 16) & 0xFF,
                (fillColor >> 8) & 0xFF,
                fillColor & 0xFF
        );
    }
}