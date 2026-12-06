package ru.sut.metro.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import ru.sut.metro.model.MetroGraph;
import ru.sut.metro.model.Station;
import ru.sut.metro.service.Route;
import ru.sut.metro.service.TextFormat;

import java.util.List;

/**
 * Маршрут в виде «ленты»: цветная полоса линии, станции с временем, карточки пересадок.
 */
public final class RouteList extends VBox {

    /** Высота строки станции. */
    private static final double ROW = 28;

    /** Граф метрополитена. */
    private final MetroGraph graph;

    /**
     * Создаёт пустую ленту маршрута.
     *
     * @param graph граф метрополитена
     */
    public RouteList(MetroGraph graph) {
        this.graph = graph;
        getStyleClass().add("route-list");
    }

    /**
     * Показывает текстовое сообщение вместо маршрута.
     *
     * @param text текст сообщения
     */
    public void showMessage(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("muted");
        getChildren().setAll(label);
    }

    /**
     * Показывает маршрут: для каждой линии заголовок и станции, между линиями — пересадки.
     *
     * @param route маршрут
     */
    public void showRoute(Route route) {
        getChildren().clear();
        List<Route.Step> steps = route.steps();
        for (int i = 0; i < steps.size(); i++) {
            Route.Step step = steps.get(i);
            if (step.viaTransfer()) {
                getChildren().add(transferRow(steps.get(i - 1), step));
            }
            if (i == 0 || step.viaTransfer()) {
                getChildren().add(lineHeader(graph.station(step.vertex()).line()));
            }
            boolean firstOnLine = i == 0 || step.viaTransfer();
            boolean lastOnLine = i == steps.size() - 1 || steps.get(i + 1).viaTransfer();
            boolean endpoint = i == 0 || i == steps.size() - 1;
            getChildren().add(stationRow(step, firstOnLine, lastOnLine, endpoint));
        }
    }

    /**
     * Создаёт заголовок участка линии.
     *
     * @param line индекс линии
     * @return строка заголовка
     */
    private Node lineHeader(int line) {
        Label name = new Label(graph.shortLineName(line) + " линия");
        name.getStyleClass().add("route-line-name");
        name.setTextFill(Theme.line(line).darker());
        HBox row = new HBox(10, UiFactory.lineBadge(line), name);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("route-header");
        return row;
    }

    /**
     * Создаёт строку станции с участком цветной полосы и временем от начала поездки.
     *
     * @param step        шаг маршрута
     * @param firstOnLine первая станция участка
     * @param lastOnLine  последняя станция участка
     * @param endpoint    начало или конец маршрута
     * @return строка станции
     */
    private Node stationRow(Route.Step step, boolean firstOnLine, boolean lastOnLine, boolean endpoint) {
        Station s = graph.station(step.vertex());
        boolean closed = graph.isClosed(step.vertex());
        Label name = new Label(s.name() + (closed ? " — без остановки" : ""));
        name.getStyleClass().add(endpoint ? "route-endpoint" : closed ? "route-closed" : "route-station");
        Label time = new Label(TextFormat.minutes(step.minutesFromStart()) + " мин");
        time.getStyleClass().add("muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, timeline(Theme.line(s.line()), firstOnLine, lastOnLine, endpoint, closed),
                name, spacer, time);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Рисует участок вертикальной полосы линии с кружком станции.
     *
     * @param color    цвет линии
     * @param first    первая станция участка (полоса начинается от кружка)
     * @param last     последняя станция участка (полоса заканчивается на кружке)
     * @param endpoint крупный кружок для начала и конца маршрута
     * @param closed   серый кружок для закрытой станции
     * @return графический элемент
     */
    private static Node timeline(Color color, boolean first, boolean last, boolean endpoint, boolean closed) {
        Pane pane = new Pane();
        pane.setMinSize(24, ROW);
        pane.setPrefSize(24, ROW);
        Line bar = new Line(12, first ? ROW / 2 : 0, 12, last ? ROW / 2 : ROW);
        bar.setStroke(color);
        bar.setStrokeWidth(6);
        bar.setVisible(!(first && last));
        Circle dot = endpoint ? new Circle(12, ROW / 2, 7.5, color) : new Circle(12, ROW / 2, 4.5,
                closed ? Theme.CLOSED : Color.WHITE);
        Circle inner = new Circle(12, ROW / 2, endpoint ? 3.5 : 0, Color.WHITE);
        pane.getChildren().addAll(bar, dot, inner);
        return pane;
    }

    /**
     * Создаёт карточку пересадки между линиями.
     *
     * @param before шаг перед переходом
     * @param after  шаг после перехода
     * @return строка пересадки
     */
    private Node transferRow(Route.Step before, Route.Step after) {
        double walk = after.minutesFromStart() - before.minutesFromStart();
        Label title = new Label("Пересадка · " + TextFormat.minutes(walk) + " мин");
        title.getStyleClass().add("transfer-title");
        Label where = new Label("на «" + graph.station(after.vertex()).name() + "»");
        where.getStyleClass().add("transfer-where");
        VBox card = new VBox(2, title, where);
        card.getStyleClass().add("transfer-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        Line dash = new Line(12, 0, 12, 44);
        dash.setStroke(Theme.CLOSED);
        dash.setStrokeWidth(2);
        dash.getStrokeDashArray().addAll(3.0, 4.0);
        Pane left = new Pane(dash);
        left.setMinWidth(24);
        HBox row = new HBox(12, left, card);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
