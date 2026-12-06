package ru.sut.metro.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;

/**
 * Фабрика типовых элементов интерфейса: кнопок, иконок и плашек линий.
 * Внешний вид задаётся классами стилей из файла metro.css.
 */
public final class UiFactory {

    /** Иконка «поменять местами»: две встречные стрелки. */
    public static final String ICON_SWAP = "M6 3 L6 17 M6 3 L3 6 M6 3 L9 6 M14 17 L14 3 M14 17 L11 14 M14 17 L17 14";
    /** Иконка «плюс». */
    public static final String ICON_PLUS = "M3 10 L17 10 M10 3 L10 17";
    /** Иконка «минус». */
    public static final String ICON_MINUS = "M3 10 L17 10";
    /** Иконка «вся схема»: четыре уголка. */
    public static final String ICON_FIT = "M3 7 L3 3 L7 3 M13 3 L17 3 L17 7 M17 13 L17 17 L13 17 M7 17 L3 17 L3 13";

    /** Закрытый конструктор: класс содержит только статические методы. */
    private UiFactory() {
    }

    /**
     * Создаёт основную (синюю) кнопку.
     *
     * @param text надпись
     * @return кнопка
     */
    public static Button primaryButton(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("primary-button");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    /**
     * Создаёт второстепенную (светлую) кнопку.
     *
     * @param text надпись
     * @return кнопка
     */
    public static Button secondaryButton(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("secondary-button");
        return b;
    }

    /**
     * Создаёт круглую кнопку с векторной иконкой.
     *
     * @param svg     контур иконки в формате SVG path
     * @param tooltip всплывающая подсказка
     * @return кнопка
     */
    public static Button iconButton(String svg, String tooltip) {
        SVGPath icon = new SVGPath();
        icon.setContent(svg);
        icon.setFill(null);
        icon.setStroke(Theme.TEXT);
        icon.setStrokeWidth(2);
        icon.setStrokeLineCap(StrokeLineCap.ROUND);
        Button b = new Button();
        b.setGraphic(icon);
        b.getStyleClass().add("icon-button");
        b.setTooltip(new Tooltip(tooltip));
        return b;
    }

    /**
     * Создаёт цветную плашку с номером линии.
     *
     * @param line индекс линии
     * @return метка-плашка
     */
    public static Label lineBadge(int line) {
        Label badge = new Label(String.valueOf(line + 1));
        badge.getStyleClass().add("line-badge");
        badge.setStyle("-fx-background-color: " + Theme.css(Theme.line(line)) + ";");
        badge.setTextFill(Color.WHITE);
        return badge;
    }
}
