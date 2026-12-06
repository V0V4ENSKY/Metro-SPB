package ru.sut.metro.ui;

import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import ru.sut.metro.model.Station;
import ru.sut.metro.service.RouteService;

import java.util.List;

/**
 * Поле ввода станции: цветной маркер линии, подсказки при вводе (без учёта регистра и «ё»)
 * и выбор линии для одноимённых станций.
 */
public final class StationInput extends HBox {

    /** Сколько подсказок показывать. */
    private static final int MAX_ITEMS = 10;

    /** Сервис поиска станций и маршрутов. */
    private final RouteService service;
    /** Текстовое поле ввода. */
    private final TextField field = new TextField();
    /** Цветной маркер линии выбранной станции. */
    private final Circle marker = new Circle(7);
    /** Всплывающий список подсказок. */
    private final ContextMenu menu = new ContextMenu();

    /** Выбранная вершина или −1. */
    private int vertex = -1;
    /** Признак программного изменения текста (подсказки не показываются). */
    private boolean silent;
    /** Действие после выбора линии для одноимённой станции. */
    private Runnable afterChoice;
    /** Действие после выбора станции из подсказок. */
    private Runnable onPicked;

    /**
     * Создаёт поле ввода.
     *
     * @param service сервис поиска станций
     * @param title   назначение поля: «Откуда» или «Куда»
     */
    public StationInput(RouteService service, String title) {
        this.service = service;
        getStyleClass().add("station-input");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(10);
        field.setPromptText(title + ": станция");
        field.getStyleClass().add("station-field");
        HBox.setHgrow(field, Priority.ALWAYS);
        getChildren().addAll(marker, field);
        updateMarker();
        field.textProperty().addListener((obs, old, text) -> onEdited(text));
        field.focusedProperty().addListener((obs, was, now) -> pseudoClassStateChanged(
                javafx.css.PseudoClass.getPseudoClass("focused-input"), now));
    }

    /**
     * Задаёт действие при нажатии Enter в поле.
     *
     * @param action действие
     */
    public void setOnEnter(Runnable action) {
        field.setOnAction(e -> action.run());
    }

    /**
     * Задаёт действие после выбора станции из подсказок.
     *
     * @param action действие
     */
    public void setOnPicked(Runnable action) {
        onPicked = action;
    }

    /**
     * Реагирует на изменение текста пользователем: сбрасывает выбор и показывает подсказки.
     *
     * @param text новый текст
     */
    private void onEdited(String text) {
        if (silent) {
            return;
        }
        vertex = -1;
        afterChoice = null;
        updateMarker();
        showItems(service.suggestVertices(text));
    }

    /**
     * Показывает список вершин под полем.
     *
     * @param vertices вершины для выбора
     */
    private void showItems(List<Integer> vertices) {
        menu.getItems().setAll(vertices.stream().limit(MAX_ITEMS).map(this::menuItem).toList());
        if (vertices.isEmpty()) {
            menu.hide();
        } else if (!menu.isShowing()) {
            menu.show(field, Side.BOTTOM, 0, 4);
        }
    }

    /**
     * Создаёт пункт списка: плашка линии, название, номер линии или пометка «закрыта».
     *
     * @param v вершина
     * @return пункт меню
     */
    private CustomMenuItem menuItem(int v) {
        Station s = service.graph().station(v);
        Label name = new Label(s.name());
        name.getStyleClass().add("suggest-name");
        Label tail = new Label(service.graph().isClosed(v) ? "закрыта" : "линия " + s.lineNumber());
        tail.getStyleClass().add(service.graph().isClosed(v) ? "suggest-closed" : "suggest-line");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox box = new HBox(10, UiFactory.lineBadge(s.line()), name, spacer, tail);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPrefWidth(Math.max(300, getWidth()));
        CustomMenuItem item = new CustomMenuItem(box, true);
        item.setOnAction(e -> pick(v));
        return item;
    }

    /**
     * Выбирает вершину из списка.
     *
     * @param v вершина
     */
    private void pick(int v) {
        setVertex(v);
        menu.hide();
        Runnable next = afterChoice != null ? afterChoice : onPicked;
        afterChoice = null;
        if (next != null) {
            next.run();
        }
    }

    /**
     * Предлагает выбрать линию для одноимённой станции и после выбора выполняет действие.
     *
     * @param options вершины на разных линиях
     * @param then    действие после выбора
     */
    public void showChoices(List<Integer> options, Runnable then) {
        field.requestFocus();
        showItems(options);
        afterChoice = then;
    }

    /**
     * Устанавливает выбранную вершину и её название без показа подсказок.
     *
     * @param v вершина
     */
    public void setVertex(int v) {
        setText(service.graph().station(v).name());
        vertex = v;
        updateMarker();
    }

    /**
     * Очищает поле.
     */
    public void clear() {
        setText("");
        vertex = -1;
        updateMarker();
        menu.hide();
    }

    /**
     * Меняет текст без реакции на изменение.
     *
     * @param text новый текст
     */
    private void setText(String text) {
        silent = true;
        field.setText(text);
        field.positionCaret(text.length());
        silent = false;
    }

    /**
     * Перекрашивает маркер: цвет линии выбранной станции или серое кольцо.
     */
    private void updateMarker() {
        if (vertex >= 0) {
            marker.setFill(Theme.line(service.graph().station(vertex).line()));
            marker.setStroke(Color.WHITE);
        } else {
            marker.setFill(Color.TRANSPARENT);
            marker.setStroke(Theme.CLOSED);
        }
        marker.setStrokeWidth(2);
    }

    /**
     * Возвращает введённый текст.
     *
     * @return текст поля
     */
    public String text() {
        return field.getText();
    }

    /**
     * Возвращает выбранную вершину.
     *
     * @return номер вершины или −1, если вершина не выбрана
     */
    public int vertex() {
        return vertex;
    }

    /**
     * Передаёт фокус полю ввода.
     */
    public void focus() {
        field.requestFocus();
    }
}
