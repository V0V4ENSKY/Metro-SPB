package ru.sut.metro.ui;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.metro.model.MetroGraph;
import ru.sut.metro.service.AmbiguousStationException;
import ru.sut.metro.service.Route;
import ru.sut.metro.service.RouteException;
import ru.sut.metro.service.RouteService;

import java.util.List;
import java.util.Objects;

/**
 * Главное окно приложения на JavaFX: боковая панель поиска и схема метро.
 */
public final class MetroApp extends Application {

    /** Журнал событий класса. */
    private static final Logger LOG = LogManager.getLogger(MetroApp.class);

    /** Сервис поиска станций и маршрутов. */
    private RouteService service;
    /** Поле «Откуда». */
    private StationInput fromInput;
    /** Поле «Куда». */
    private StationInput toInput;
    /** Строка сообщения об ошибке. */
    private final Label error = new Label();
    /** Карточка итога. */
    private SummaryCard summary;
    /** Лента маршрута. */
    private RouteList routeList;
    /** Панель схемы метро. */
    private MapView map;

    /**
     * Создаёт приложение; окно строится в {@link #start(Stage)}.
     */
    public MetroApp() {
        super();
    }

    /**
     * Строит и показывает главное окно.
     *
     * @param stage главное окно JavaFX
     */
    @Override
    public void start(Stage stage) {
        MetroGraph graph = MetroGraph.createDefault();
        service = new RouteService(graph);
        map = new MapView(graph, new MapLayout(graph), this::onMapPick);
        BorderPane root = new BorderPane(map);
        root.setLeft(buildSidebar(graph));
        Scene scene = new Scene(root, 1400, 900);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/metro.css")).toExternalForm());
        stage.setTitle("Метрополитен Санкт-Петербурга — кратчайший маршрут");
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
        LOG.info("Окно приложения открыто");
    }

    /**
     * Сообщает в журнал о закрытии окна.
     */
    @Override
    public void stop() {
        LOG.info("Окно приложения закрыто");
    }

    /**
     * Создаёт боковую панель: шапка, поиск, итог и лента маршрута.
     *
     * @param graph граф метрополитена
     * @return боковая панель
     */
    private Node buildSidebar(MetroGraph graph) {
        summary = new SummaryCard();
        routeList = new RouteList(graph);
        routeList.showMessage("Выберите станции отправления и назначения — вводом названия или щелчком по схеме "
                + "(левая кнопка — «Откуда», правая — «Куда»).");
        ScrollPane scroll = new ScrollPane(routeList);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("route-scroll");
        VBox routeCard = new VBox(scroll);
        routeCard.getStyleClass().add("card");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox.setVgrow(routeCard, Priority.ALWAYS);
        VBox body = new VBox(12, buildSearchCard(), summary, routeCard);
        body.getStyleClass().add("sidebar-body");
        VBox.setVgrow(body, Priority.ALWAYS);
        VBox side = new VBox(buildHeader(), body);
        side.getStyleClass().add("sidebar");
        return side;
    }

    /**
     * Создаёт шапку с логотипом и названием.
     *
     * @return шапка
     */
    private static Node buildHeader() {
        Label letter = new Label("М");
        letter.getStyleClass().add("logo-letter");
        StackPane logo = new StackPane(new Circle(20, Color.WHITE), letter);
        Label title = new Label("Метро Петербурга");
        title.getStyleClass().add("header-title");
        Label subtitle = new Label("Поиск кратчайшего маршрута");
        subtitle.getStyleClass().add("header-subtitle");
        HBox header = new HBox(14, logo, new VBox(2, title, subtitle));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");
        return header;
    }

    /**
     * Создаёт карточку поиска: поля, кнопка смены направления, ошибка и кнопки действий.
     *
     * @return карточка поиска
     */
    private Node buildSearchCard() {
        fromInput = new StationInput(service, "Откуда");
        toInput = new StationInput(service, "Куда");
        fromInput.setOnEnter(toInput::focus);
        fromInput.setOnPicked(toInput::focus);
        toInput.setOnEnter(this::findRoute);
        toInput.setOnPicked(this::findRoute);
        Button swap = UiFactory.iconButton(UiFactory.ICON_SWAP, "Поменять местами");
        swap.setOnAction(e -> swap());
        VBox fields = new VBox(8, fromInput, toInput);
        HBox.setHgrow(fields, Priority.ALWAYS);
        HBox inputs = new HBox(8, fields, swap);
        inputs.setAlignment(Pos.CENTER);
        error.getStyleClass().add("error-label");
        error.setWrapText(true);
        showError(null);
        Button find = UiFactory.primaryButton("Найти маршрут");
        find.setDefaultButton(true);
        find.setOnAction(e -> findRoute());
        Button reset = UiFactory.secondaryButton("Сбросить");
        reset.setOnAction(e -> reset());
        HBox.setHgrow(find, Priority.ALWAYS);
        VBox card = new VBox(10, inputs, error, new HBox(8, find, reset));
        card.getStyleClass().add("card");
        return card;
    }

    /**
     * Ищет маршрут по введённым станциям и показывает результат или ошибку.
     */
    private void findRoute() {
        showError(null);
        try {
            int from = resolve(fromInput);
            int to = from < 0 ? -1 : resolve(toInput);
            if (to < 0) {
                return;
            }
            showRoute(service.findRoute(from, to));
        } catch (RouteException e) {
            fail(e.getMessage());
        } catch (RuntimeException e) {
            LOG.error("Непредвиденная ошибка при поиске маршрута", e);
            fail("Внутренняя ошибка программы. Подробности записаны в журнал.");
        }
    }

    /**
     * Определяет вершину для поля ввода. Если станция есть на нескольких линиях,
     * показывает выбор линии и откладывает поиск до выбора.
     *
     * @param input поле ввода
     * @return номер вершины или −1, если ожидается выбор линии
     * @throws RouteException если название пустое или неизвестное
     */
    private int resolve(StationInput input) throws RouteException {
        if (input.vertex() >= 0) {
            return input.vertex();
        }
        try {
            int v = service.resolve(input.text());
            input.setVertex(v);
            return v;
        } catch (AmbiguousStationException e) {
            clearRoute(e.getMessage() + " Список линий — под полем ввода.");
            input.showChoices(e.options(), this::findRoute);
            return -1;
        }
    }

    /**
     * Показывает найденный маршрут в ленте, в карточке итога и на схеме.
     *
     * @param route маршрут
     */
    private void showRoute(Route route) {
        summary.showRoute(route);
        if (route.isTrivial()) {
            routeList.showMessage("Станции отправления и назначения совпадают: "
                    + service.graph().station(route.steps().get(0).vertex()).label() + ". Ехать никуда не нужно.");
        } else {
            routeList.showRoute(route);
        }
        map.setSelection(fromInput.vertex(), toInput.vertex());
        map.setRoute(route.vertices());
    }

    /**
     * Показывает ошибку и убирает устаревший маршрут.
     *
     * @param message текст ошибки
     */
    private void fail(String message) {
        showError(message);
        clearRoute("Маршрут не построен: исправьте ввод.");
    }

    /**
     * Убирает маршрут с экрана и показывает пояснение.
     *
     * @param message текст пояснения
     */
    private void clearRoute(String message) {
        summary.hideCard();
        routeList.showMessage(message);
        map.setRoute(List.of());
        map.setSelection(fromInput.vertex(), toInput.vertex());
    }

    /**
     * Показывает или скрывает строку ошибки.
     *
     * @param message текст ошибки или null, чтобы скрыть
     */
    private void showError(String message) {
        error.setText(message == null ? "" : message);
        error.setVisible(message != null);
        error.setManaged(message != null);
    }

    /**
     * Обрабатывает выбор станции на схеме.
     *
     * @param v             вершина
     * @param toDestination true — станция назначения, false — отправления
     */
    private void onMapPick(int v, boolean toDestination) {
        (toDestination ? toInput : fromInput).setVertex(v);
        showError(null);
        if (fromInput.vertex() >= 0 && toInput.vertex() >= 0) {
            findRoute();
        } else {
            map.setSelection(fromInput.vertex(), toInput.vertex());
        }
    }

    /**
     * Меняет станции отправления и назначения местами.
     */
    private void swap() {
        int a = fromInput.vertex();
        int b = toInput.vertex();
        String ta = fromInput.text();
        String tb = toInput.text();
        fromInput.clear();
        toInput.clear();
        restore(fromInput, b, tb);
        restore(toInput, a, ta);
        if (fromInput.vertex() >= 0 && toInput.vertex() >= 0) {
            findRoute();
        } else {
            map.setSelection(fromInput.vertex(), toInput.vertex());
        }
    }

    /**
     * Восстанавливает содержимое поля после смены направления.
     *
     * @param input  поле ввода
     * @param vertex выбранная вершина или −1
     * @param text   текст поля
     */
    private void restore(StationInput input, int vertex, String text) {
        if (vertex >= 0) {
            input.setVertex(vertex);
        } else if (!text.isBlank()) {
            try {
                input.setVertex(service.resolve(text));
            } catch (RouteException e) {
                LOG.debug("Поле не восстановлено: {}", e.getMessage());
            }
        }
    }

    /**
     * Очищает поля, маршрут и схему.
     */
    private void reset() {
        fromInput.clear();
        toInput.clear();
        showError(null);
        clearRoute("Выберите станции отправления и назначения.");
        LOG.debug("Ввод сброшен");
    }
}
