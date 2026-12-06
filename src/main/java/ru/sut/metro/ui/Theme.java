package ru.sut.metro.ui;

import javafx.scene.paint.Color;

/**
 * Цвета оформления: цвета линий как на официальной схеме и цвета интерфейса.
 */
public final class Theme {

    /** Цвета линий 1–6. */
    private static final Color[] LINE_COLORS = {
            Color.web("#D6083B"), Color.web("#0078C9"), Color.web("#009A49"),
            Color.web("#EA7125"), Color.web("#702785"), Color.web("#9C5D2E")
    };

    /** Основной цвет интерфейса (синий шапки официальной схемы). */
    public static final Color ACCENT = Color.web("#1F2E8C");
    /** Цвет основного текста. */
    public static final Color TEXT = Color.web("#1B1F29");
    /** Цвет второстепенного текста. */
    public static final Color MUTED = Color.web("#6B7280");
    /** Цвет закрытых станций. */
    public static final Color CLOSED = Color.web("#B4B8BE");
    /** Цвет сообщений об ошибке. */
    public static final Color ERROR = Color.web("#C62828");
    /** Цвет рамок. */
    public static final Color BORDER = Color.web("#DDE2EA");

    /** Закрытый конструктор: класс содержит только константы. */
    private Theme() {
    }

    /**
     * Возвращает цвет линии.
     *
     * @param line индекс линии (0 — линия 1)
     * @return цвет линии
     */
    public static Color line(int line) {
        return LINE_COLORS[line % LINE_COLORS.length];
    }

    /**
     * Возвращает цвет в формате CSS, например «#D6083B».
     *
     * @param c цвет
     * @return строка цвета
     */
    public static String css(Color c) {
        return String.format("#%02X%02X%02X",
                Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255));
    }
}
