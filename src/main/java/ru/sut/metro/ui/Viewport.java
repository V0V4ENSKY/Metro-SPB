package ru.sut.metro.ui;

/**
 * Преобразование координат схемы в экранные с учётом масштаба и сдвига.
 * Класс не зависит от JavaFX, поэтому проверяется модульными тестами.
 */
public final class Viewport {

    /** Отступы от краёв панели в пикселях. */
    private static final double PAD_X = 40, PAD_Y = 30;
    /** Пределы коэффициента увеличения. */
    private static final double MIN_ZOOM = 0.6, MAX_ZOOM = 5.0;

    /** Ширина области отрисовки в пикселях. */
    private double width = 1;
    /** Высота области отрисовки в пикселях. */
    private double height = 1;
    /** Коэффициент увеличения (1 — вся схема). */
    private double zoom = 1;
    /** Сдвиг схемы по горизонтали в пикселях. */
    private double panX;
    /** Сдвиг схемы по вертикали в пикселях. */
    private double panY;

    /**
     * Создаёт преобразование с исходным масштабом (вся схема в окне).
     */
    public Viewport() {
        reset();
    }

    /**
     * Задаёт размер области отрисовки.
     *
     * @param width  ширина в пикселях
     * @param height высота в пикселях
     */
    public void resize(double width, double height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    /**
     * Возвращает масштаб: сколько пикселей приходится на единицу условной плоскости.
     *
     * @return масштаб
     */
    public double scale() {
        double fit = Math.min((width - PAD_X) / (MapLayout.MAX_X - MapLayout.MIN_X),
                (height - PAD_Y) / (MapLayout.MAX_Y - MapLayout.MIN_Y));
        return Math.max(0.01, fit) * zoom;
    }

    /**
     * Переводит координату X схемы в экранную.
     *
     * @param x координата на схеме
     * @return экранная координата
     */
    public double toScreenX(double x) {
        return width / 2 - (MapLayout.MIN_X + MapLayout.MAX_X) / 2 * scale() + panX + x * scale();
    }

    /**
     * Переводит координату Y схемы в экранную.
     *
     * @param y координата на схеме
     * @return экранная координата
     */
    public double toScreenY(double y) {
        return height / 2 - (MapLayout.MIN_Y + MapLayout.MAX_Y) / 2 * scale() + panY + y * scale();
    }

    /**
     * Переводит экранную координату X в координату схемы.
     *
     * @param sx экранная координата
     * @return координата на схеме
     */
    public double toMapX(double sx) {
        return (sx - toScreenX(0)) / scale();
    }

    /**
     * Переводит экранную координату Y в координату схемы.
     *
     * @param sy экранная координата
     * @return координата на схеме
     */
    public double toMapY(double sy) {
        return (sy - toScreenY(0)) / scale();
    }

    /**
     * Изменяет масштаб так, чтобы точка под курсором осталась на месте.
     *
     * @param sx     экранная координата X курсора
     * @param sy     экранная координата Y курсора
     * @param factor во сколько раз увеличить (меньше 1 — уменьшить)
     */
    public void zoomAt(double sx, double sy, double factor) {
        double mx = toMapX(sx);
        double my = toMapY(sy);
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * factor));
        panX += sx - toScreenX(mx);
        panY += sy - toScreenY(my);
    }

    /**
     * Сдвигает схему.
     *
     * @param dx сдвиг по горизонтали в пикселях
     * @param dy сдвиг по вертикали в пикселях
     */
    public void pan(double dx, double dy) {
        panX += dx;
        panY += dy;
    }

    /**
     * Возвращает исходный вид: вся схема в окне.
     */
    public void reset() {
        zoom = 1;
        panX = 0;
        panY = 0;
    }

    /**
     * Возвращает текущий коэффициент увеличения.
     *
     * @return коэффициент (1 — вся схема)
     */
    public double zoom() {
        return zoom;
    }
}
