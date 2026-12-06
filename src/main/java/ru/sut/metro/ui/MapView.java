package ru.sut.metro.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import ru.sut.metro.model.MetroGraph;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Панель схемы метро: отрисовка на Canvas, масштаб колесом мыши и кнопками, сдвиг перетаскиванием,
 * выбор станций щелчком (левая кнопка — «Откуда», правая — «Куда»).
 */
public final class MapView extends StackPane {

    /** Граф метрополитена. */
    private final MetroGraph graph;
    /** Расположение станций на схеме. */
    private final MapLayout layout;
    /** Отрисовщик схемы. */
    private final MapRenderer renderer;
    /** Преобразование координат схемы в экранные. */
    private final Viewport viewport = new Viewport();
    /** Холст, на котором рисуется схема. */
    private final Canvas canvas = new Canvas();
    /** Всплывающая подсказка о станции под курсором. */
    private final Tooltip tooltip = new Tooltip();
    /** Обработчик выбора станции на схеме. */
    private final BiConsumer<Integer, Boolean> onPick;

    /** Вершины маршрута для подсветки. */
    private List<Integer> route = List.of();
    /** Выбранные вершины и вершина под курсором (−1 — нет). */
    private int from = -1, to = -1, hover = -1;
    /** Последнее положение мыши при перетаскивании. */
    private double lastX, lastY;

    /**
     * Создаёт панель схемы.
     *
     * @param graph  граф метрополитена
     * @param layout расположение станций
     * @param onPick обработчик выбора станции: (вершина, true — «Куда» / false — «Откуда»)
     */
    public MapView(MetroGraph graph, MapLayout layout, BiConsumer<Integer, Boolean> onPick) {
        this.graph = graph;
        this.layout = layout;
        this.renderer = new MapRenderer(graph, layout);
        this.onPick = onPick;
        Pane holder = new Pane(canvas);
        holder.setMinSize(0, 0);
        canvas.widthProperty().bind(holder.widthProperty());
        canvas.heightProperty().bind(holder.heightProperty());
        canvas.widthProperty().addListener((obs, a, b) -> redraw());
        canvas.heightProperty().addListener((obs, a, b) -> redraw());
        getChildren().addAll(holder, createZoomControls());
        getStyleClass().add("map-view");
        tooltip.setShowDelay(Duration.millis(250));
        Tooltip.install(canvas, tooltip);
        installMouseHandlers();
    }

    /**
     * Создаёт круглые кнопки масштаба в правом нижнем углу.
     *
     * @return контейнер кнопок
     */
    private VBox createZoomControls() {
        Button plus = UiFactory.iconButton(UiFactory.ICON_PLUS, "Приблизить");
        Button minus = UiFactory.iconButton(UiFactory.ICON_MINUS, "Отдалить");
        Button fit = UiFactory.iconButton(UiFactory.ICON_FIT, "Вся схема");
        plus.setOnAction(e -> zoomCenter(1.25));
        minus.setOnAction(e -> zoomCenter(0.8));
        fit.setOnAction(e -> {
            viewport.reset();
            redraw();
        });
        VBox box = new VBox(8, plus, minus, fit);
        box.setPickOnBounds(false);
        box.setMaxSize(VBox.USE_PREF_SIZE, VBox.USE_PREF_SIZE);
        StackPane.setAlignment(box, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(box, new Insets(16));
        return box;
    }

    /**
     * Подключает обработчики колеса, перетаскивания, щелчков и наведения.
     */
    private void installMouseHandlers() {
        canvas.setOnScroll(this::onScroll);
        canvas.setOnMousePressed(e -> {
            lastX = e.getX();
            lastY = e.getY();
        });
        canvas.setOnMouseDragged(this::onDrag);
        canvas.setOnMouseClicked(this::onClick);
        canvas.setOnMouseMoved(this::onMove);
    }

    /**
     * Масштабирует схему колесом мыши относительно курсора.
     *
     * @param e событие прокрутки
     */
    private void onScroll(ScrollEvent e) {
        viewport.zoomAt(e.getX(), e.getY(), Math.pow(1.15, e.getDeltaY() / 40.0));
        redraw();
    }

    /**
     * Сдвигает схему при перетаскивании.
     *
     * @param e событие мыши
     */
    private void onDrag(MouseEvent e) {
        viewport.pan(e.getX() - lastX, e.getY() - lastY);
        lastX = e.getX();
        lastY = e.getY();
        redraw();
    }

    /**
     * Обрабатывает щелчок по станции (только если мышь не перетаскивали).
     *
     * @param e событие мыши
     */
    private void onClick(MouseEvent e) {
        if (!e.isStillSincePress()) {
            return;
        }
        List<Integer> at = verticesAt(e.getX(), e.getY());
        boolean toDestination = e.getButton() == MouseButton.SECONDARY;
        if (at.size() == 1) {
            onPick.accept(at.get(0), toDestination);
        } else if (at.size() > 1) {
            showLineMenu(at, toDestination, e.getScreenX(), e.getScreenY());
        }
    }

    /**
     * Показывает меню выбора линии для пересадочного узла.
     *
     * @param node          вершины узла
     * @param toDestination выбор для поля «Куда»
     * @param screenX       экранная координата X
     * @param screenY       экранная координата Y
     */
    private void showLineMenu(List<Integer> node, boolean toDestination, double screenX, double screenY) {
        ContextMenu menu = new ContextMenu();
        MenuItem caption = new MenuItem((toDestination ? "Куда" : "Откуда") + " — выберите линию:");
        caption.setDisable(true);
        menu.getItems().add(caption);
        for (int v : node) {
            MenuItem item = new MenuItem(graph.station(v).name() + "  ·  линия " + graph.station(v).lineNumber(),
                    new Circle(6, Theme.line(graph.station(v).line())));
            item.setOnAction(a -> onPick.accept(v, toDestination));
            menu.getItems().add(item);
        }
        menu.show(canvas, screenX, screenY);
    }

    /**
     * Подсвечивает станцию под курсором и обновляет всплывающую подсказку.
     *
     * @param e событие мыши
     */
    private void onMove(MouseEvent e) {
        List<Integer> at = verticesAt(e.getX(), e.getY());
        int v = at.isEmpty() ? -1 : at.get(0);
        if (v == hover) {
            return;
        }
        hover = v;
        canvas.setCursor(v >= 0 ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
        tooltip.setText(at.isEmpty() ? "Колесо — масштаб, перетаскивание — сдвиг"
                : String.join("\n", at.stream().map(u -> graph.station(u).label()
                + (graph.isClosed(u) ? " — закрыта" : "")).toList()) + "\nЛКМ — откуда, ПКМ — куда");
        redraw();
    }

    /**
     * Находит вершины узла, ближайшего к точке экрана.
     *
     * @param x экранная координата X
     * @param y экранная координата Y
     * @return вершины узла под курсором (пустой список, если рядом ничего нет)
     */
    private List<Integer> verticesAt(double x, double y) {
        double limit = Math.max(4.5, 9 * viewport.scale()) * 1.6 + 4;
        int best = -1;
        double bestDist = limit;
        for (int v = 0; v < graph.size(); v++) {
            MapLayout.Point p = layout.placement(v).point();
            double d = Math.hypot(viewport.toScreenX(p.x()) - x, viewport.toScreenY(p.y()) - y);
            if (d < bestDist) {
                bestDist = d;
                best = v;
            }
        }
        return best < 0 ? new ArrayList<>() : layout.nodeOf(best);
    }

    /**
     * Масштабирует схему относительно центра панели.
     *
     * @param factor коэффициент изменения масштаба
     */
    private void zoomCenter(double factor) {
        viewport.zoomAt(canvas.getWidth() / 2, canvas.getHeight() / 2, factor);
        redraw();
    }

    /**
     * Задаёт маршрут для подсветки.
     *
     * @param vertices вершины маршрута (пустой список — без маршрута)
     */
    public void setRoute(List<Integer> vertices) {
        route = List.copyOf(vertices);
        redraw();
    }

    /**
     * Задаёт выбранные станции отправления и назначения.
     *
     * @param fromVertex вершина отправления или −1
     * @param toVertex   вершина назначения или −1
     */
    public void setSelection(int fromVertex, int toVertex) {
        from = fromVertex;
        to = toVertex;
        redraw();
    }

    /**
     * Перерисовывает схему с текущим состоянием.
     */
    public void redraw() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w < 1 || h < 1) {
            return;
        }
        viewport.resize(w, h);
        renderer.draw(canvas.getGraphicsContext2D(), viewport, w, h, new MapRenderer.State(route, from, to, hover));
    }
}
