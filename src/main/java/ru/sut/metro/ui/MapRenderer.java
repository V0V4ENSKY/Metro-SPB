package ru.sut.metro.ui;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import ru.sut.metro.model.MetroGraph;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Рисует схему метро на Canvas: линии, станции, пересадочные узлы, подписи, маршрут и легенду.
 */
public final class MapRenderer {

    /**
     * Состояние, которое нужно показать на схеме.
     *
     * @param route маршрут (пустой список — маршрута нет)
     * @param from  выбранная станция отправления или −1
     * @param to    выбранная станция назначения или −1
     * @param hover станция под курсором или −1
     */
    public record State(List<Integer> route, int from, int to, int hover) {
    }

    /** Прозрачность линий, не входящих в маршрут. */
    private static final double FADED = 0.22;

    /** Граф метрополитена. */
    private final MetroGraph graph;
    /** Расположение станций на схеме. */
    private final MapLayout layout;

    /**
     * Создаёт отрисовщик схемы.
     *
     * @param graph  граф метрополитена
     * @param layout расположение станций
     */
    public MapRenderer(MetroGraph graph, MapLayout layout) {
        this.graph = graph;
        this.layout = layout;
    }

    /**
     * Полностью перерисовывает схему.
     *
     * @param gc    контекст рисования
     * @param vp    преобразование координат
     * @param w     ширина области
     * @param h     высота области
     * @param state что показать
     */
    public void draw(GraphicsContext gc, Viewport vp, double w, double h, State state) {
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, w, h);
        boolean hasRoute = state.route().size() > 1;
        gc.setGlobalAlpha(hasRoute ? FADED : 1.0);
        drawAllLines(gc, vp);
        drawStations(gc, vp, null, state);
        gc.setGlobalAlpha(1.0);
        if (hasRoute) {
            drawRoute(gc, vp, state.route());
            drawStations(gc, vp, new HashSet<>(state.route()), state);
        } else {
            drawStations(gc, vp, selected(state), state);
        }
        drawLegend(gc, w);
    }

    /**
     * Возвращает множество выбранных станций без маршрута.
     *
     * @param state состояние схемы
     * @return номера выбранных вершин
     */
    private static Set<Integer> selected(State state) {
        Set<Integer> s = new HashSet<>();
        if (state.from() >= 0) {
            s.add(state.from());
        }
        if (state.to() >= 0) {
            s.add(state.to());
        }
        return s;
    }

    /**
     * Толщина линии на экране.
     *
     * @param vp преобразование координат
     * @return толщина в пикселях
     */
    private static double lineWidth(Viewport vp) {
        return Math.max(3.5, 12 * vp.scale());
    }

    /**
     * Рисует все перегоны всех линий.
     *
     * @param gc контекст рисования
     * @param vp преобразование координат
     */
    private void drawAllLines(GraphicsContext gc, Viewport vp) {
        for (int u = 0; u + 1 < graph.size(); u++) {
            int v = u + 1;
            if (graph.station(u).line() == graph.station(v).line()) {
                strokePath(gc, vp, layout.edgePoints(u, v), Theme.line(graph.station(u).line()), lineWidth(vp));
            }
        }
    }

    /**
     * Рисует маршрут поверх бледной схемы: тень и утолщённые цветные перегоны.
     *
     * @param gc    контекст рисования
     * @param vp    преобразование координат
     * @param route вершины маршрута
     */
    private void drawRoute(GraphicsContext gc, Viewport vp, List<Integer> route) {
        double lw = lineWidth(vp);
        for (int i = 0; i + 1 < route.size(); i++) {
            int u = route.get(i);
            int v = route.get(i + 1);
            if (graph.station(u).line() != graph.station(v).line()) {
                continue;
            }
            List<MapLayout.Point> pts = layout.edgePoints(u, v);
            strokePath(gc, vp, pts, Color.rgb(0, 0, 0, 0.16), lw * 2.1);
            strokePath(gc, vp, pts, Theme.line(graph.station(u).line()), lw * 1.35);
        }
    }

    /**
     * Рисует ломаную по точкам схемы.
     *
     * @param gc    контекст рисования
     * @param vp    преобразование координат
     * @param pts   точки на условной плоскости
     * @param color цвет
     * @param width толщина
     */
    private static void strokePath(GraphicsContext gc, Viewport vp, List<MapLayout.Point> pts, Color color, double width) {
        gc.setStroke(color);
        gc.setLineWidth(width);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        gc.beginPath();
        gc.moveTo(vp.toScreenX(pts.get(0).x()), vp.toScreenY(pts.get(0).y()));
        pts.stream().skip(1).forEach(p -> gc.lineTo(vp.toScreenX(p.x()), vp.toScreenY(p.y())));
        gc.stroke();
    }

    /**
     * Рисует станции и подписи. Станции одного узла рисуются одним кружком с секторами цветов линий.
     *
     * @param gc    контекст рисования
     * @param vp    преобразование координат
     * @param only  какие вершины рисовать (null — все)
     * @param state состояние схемы
     */
    private void drawStations(GraphicsContext gc, Viewport vp, Set<Integer> only, State state) {
        Set<Integer> done = new HashSet<>();
        for (int v = 0; v < graph.size(); v++) {
            if (done.contains(v)) {
                continue;
            }
            List<Integer> node = layout.nodeOf(v);
            done.addAll(node);
            if (only == null || node.stream().anyMatch(only::contains)) {
                drawNode(gc, vp, node, state, only != null);
            }
        }
    }

    /**
     * Рисует один узел схемы (станцию или пересадочный узел) и подписи его вершин.
     *
     * @param gc       контекст рисования
     * @param vp       преобразование координат
     * @param node     вершины узла
     * @param state    состояние схемы
     * @param emphasis выделять ли подписи жирнее
     */
    private void drawNode(GraphicsContext gc, Viewport vp, List<Integer> node, State state, boolean emphasis) {
        MapLayout.Point p = layout.placement(node.get(0)).point();
        double x = vp.toScreenX(p.x());
        double y = vp.toScreenY(p.y());
        boolean marked = node.contains(state.from()) || node.contains(state.to());
        double r = stationRadius(vp) * (node.size() > 1 ? 1.45 : 1) * (node.contains(state.hover()) ? 1.15 : 1)
                * (marked ? 1.2 : 1);
        fillCircle(gc, x, y, r + 2, Color.WHITE);
        if (node.size() == 1) {
            int v = node.get(0);
            fillCircle(gc, x, y, r, graph.isClosed(v) ? Theme.CLOSED : Theme.line(graph.station(v).line()));
        } else {
            drawSectors(gc, x, y, r, node);
        }
        if (marked) {
            drawMarkRing(gc, x, y, r);
        }
        Font font = labelFont(vp, emphasis);
        node.forEach(v -> drawLabel(gc, v, x, y, r, font, node.size() > 1));
    }

    /**
     * Радиус кружка станции на экране.
     *
     * @param vp преобразование координат
     * @return радиус в пикселях
     */
    private static double stationRadius(Viewport vp) {
        return Math.max(4.5, 9 * vp.scale());
    }

    /**
     * Рисует закрашенный круг.
     *
     * @param gc    контекст рисования
     * @param x     центр X
     * @param y     центр Y
     * @param r     радиус
     * @param color цвет
     */
    private static void fillCircle(GraphicsContext gc, double x, double y, double r, Color color) {
        gc.setFill(color);
        gc.fillOval(x - r, y - r, 2 * r, 2 * r);
    }

    /**
     * Рисует пересадочный узел: круг, разделённый на секторы цветов линий.
     *
     * @param gc   контекст рисования
     * @param x    центр X
     * @param y    центр Y
     * @param r    радиус
     * @param node вершины узла
     */
    private void drawSectors(GraphicsContext gc, double x, double y, double r, List<Integer> node) {
        double extent = 360.0 / node.size();
        for (int i = 0; i < node.size(); i++) {
            gc.setFill(Theme.line(graph.station(node.get(i)).line()));
            gc.fillArc(x - r, y - r, 2 * r, 2 * r, 90 + i * extent, extent, ArcType.ROUND);
        }
    }

    /**
     * Отмечает выбранную станцию белой точкой и тёмным кольцом.
     *
     * @param gc контекст рисования
     * @param x  центр X
     * @param y  центр Y
     * @param r  радиус кружка
     */
    private static void drawMarkRing(GraphicsContext gc, double x, double y, double r) {
        fillCircle(gc, x, y, r * 0.42, Color.WHITE);
        gc.setStroke(Theme.TEXT);
        gc.setLineWidth(2);
        gc.strokeOval(x - r - 3, y - r - 3, 2 * r + 6, 2 * r + 6);
    }

    /**
     * Шрифт подписей: растёт с масштабом, но остаётся читаемым.
     *
     * @param vp       преобразование координат
     * @param emphasis увеличенный шрифт для маршрута
     * @return шрифт
     */
    private static Font labelFont(Viewport vp, boolean emphasis) {
        double size = Math.max(10.5, Math.min(17, 15 * vp.scale())) * (emphasis ? 1.04 : 1);
        return Font.font("System", FontWeight.BOLD, size);
    }

    /**
     * Рисует подпись станции с белым ореолом, чтобы она читалась поверх линий.
     *
     * @param gc          контекст рисования
     * @param v           вершина
     * @param x           центр станции X
     * @param y           центр станции Y
     * @param r           радиус кружка
     * @param font        шрифт
     * @param interchange вершина пересадочного узла (подпись цветом линии)
     */
    private void drawLabel(GraphicsContext gc, int v, double x, double y, double r, Font font, boolean interchange) {
        MapLayout.Placement pl = layout.placement(v);
        String[] lines = layout.labelOf(v).split("\n");
        double lh = font.getSize() * 1.05;
        double w = 0;
        for (String s : lines) {
            w = Math.max(w, textWidth(s, font));
        }
        double[] box = labelBox(pl.side(), x, y, r + 5, w, lh * lines.length);
        double em = font.getSize() / 10;
        double left = box[0] + pl.dx() * em;
        double top = box[1] + pl.dy() * em;
        Color color = graph.isClosed(v) ? Theme.CLOSED
                : interchange ? Theme.line(graph.station(v).line()).darker() : Theme.TEXT;
        gc.setFont(font);
        gc.setTextBaseline(VPos.TOP);
        for (int i = 0; i < lines.length; i++) {
            boolean small = i > 0 && lines[i].equals("закрыта");
            double tx = alignedX(pl.side(), left, w, textWidth(lines[i], font));
            drawHaloText(gc, lines[i], tx, top + i * lh, small ? Theme.ERROR : color);
        }
    }

    /**
     * Вычисляет левый верхний угол блока подписи для заданной стороны.
     *
     * @param side сторона подписи
     * @param x    центр станции X
     * @param y    центр станции Y
     * @param gap  отступ от центра
     * @param w    ширина блока
     * @param h    высота блока
     * @return {left, top}
     */
    private static double[] labelBox(MapLayout.Side side, double x, double y, double gap, double w, double h) {
        double d = gap * 0.8;
        return switch (side) {
            case LEFT -> new double[]{x - gap - w, y - h / 2};
            case TOP -> new double[]{x - w / 2, y - gap - h};
            case BOTTOM -> new double[]{x - w / 2, y + gap};
            case TOP_RIGHT -> new double[]{x + d, y - d - h};
            case TOP_LEFT -> new double[]{x - d - w, y - d - h};
            case BOTTOM_RIGHT -> new double[]{x + d, y + d};
            case BOTTOM_LEFT -> new double[]{x - d - w, y + d};
            default -> new double[]{x + gap, y - h / 2};
        };
    }

    /**
     * Выравнивает строку подписи внутри блока.
     *
     * @param side      сторона подписи
     * @param left      левый край блока
     * @param blockW    ширина блока
     * @param lineWidth ширина строки
     * @return координата X строки
     */
    private static double alignedX(MapLayout.Side side, double left, double blockW, double lineWidth) {
        return switch (side) {
            case LEFT, TOP_LEFT, BOTTOM_LEFT -> left + blockW - lineWidth;
            case TOP, BOTTOM -> left + (blockW - lineWidth) / 2;
            default -> left;
        };
    }

    /**
     * Рисует текст с белым ореолом.
     *
     * @param gc    контекст рисования
     * @param s     текст
     * @param x     левый край
     * @param y     верхний край
     * @param color цвет текста
     */
    private static void drawHaloText(GraphicsContext gc, String s, double x, double y, Color color) {
        gc.setStroke(Color.rgb(255, 255, 255, 0.9));
        gc.setLineWidth(3);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        gc.strokeText(s, x, y);
        gc.setFill(color);
        gc.fillText(s, x, y);
    }

    /**
     * Измеряет ширину строки.
     *
     * @param s    текст
     * @param font шрифт
     * @return ширина в пикселях
     */
    private static double textWidth(String s, Font font) {
        Text t = new Text(s);
        t.setFont(font);
        return t.getLayoutBounds().getWidth();
    }

    /**
     * Рисует легенду в правом верхнем углу.
     *
     * @param gc контекст рисования
     * @param w  ширина области
     */
    private void drawLegend(GraphicsContext gc, double w) {
        Font font = Font.font("System", 12.5);
        double rowH = 22;
        double width = textWidth("Закрыта на реконструкцию", font);
        for (int l = 0; l < graph.lineCount(); l++) {
            width = Math.max(width, textWidth(graph.shortLineName(l), font));
        }
        width += 60;
        double height = (graph.lineCount() + 2) * rowH + 16;
        double x = w - 18 - width;
        double y = 18;
        gc.setFill(Color.rgb(255, 255, 255, 0.94));
        gc.fillRoundRect(x, y, width, height, 14, 14);
        gc.setStroke(Theme.BORDER);
        gc.setLineWidth(1);
        gc.strokeRoundRect(x + 0.5, y + 0.5, width - 1, height - 1, 14, 14);
        gc.setTextBaseline(VPos.CENTER);
        double cy = y + 8 + rowH / 2;
        for (int l = 0; l < graph.lineCount(); l++, cy += rowH) {
            drawLegendLine(gc, x, cy, l, font);
        }
        drawLegendExtras(gc, x, cy, rowH, font);
    }

    /**
     * Рисует строку легенды для линии: цветную плашку с номером и название.
     *
     * @param gc   контекст рисования
     * @param x    левый край легенды
     * @param cy   центр строки по Y
     * @param line индекс линии
     * @param font шрифт
     */
    private void drawLegendLine(GraphicsContext gc, double x, double cy, int line, Font font) {
        gc.setFill(Theme.line(line));
        gc.fillRoundRect(x + 12, cy - 9, 26, 18, 9, 9);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("System", FontWeight.BOLD, 11.5));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.valueOf(line + 1), x + 25, cy);
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFill(Theme.TEXT);
        gc.setFont(font);
        gc.fillText(graph.shortLineName(line), x + 46, cy);
    }

    /**
     * Рисует в легенде обозначения пересадки и закрытой станции.
     *
     * @param gc   контекст рисования
     * @param x    левый край легенды
     * @param cy   центр первой строки по Y
     * @param rowH высота строки
     * @param font шрифт
     */
    private static void drawLegendExtras(GraphicsContext gc, double x, double cy, double rowH, Font font) {
        double r = 8;
        gc.setFill(Theme.line(0));
        gc.fillArc(x + 25 - r, cy - r, 2 * r, 2 * r, 90, 180, ArcType.ROUND);
        gc.setFill(Theme.line(2));
        gc.fillArc(x + 25 - r, cy - r, 2 * r, 2 * r, 270, 180, ArcType.ROUND);
        gc.setFill(Theme.TEXT);
        gc.setFont(font);
        gc.fillText("Пересадка", x + 46, cy);
        fillCircle(gc, x + 25, cy + rowH, 7, Theme.CLOSED);
        gc.setFill(Theme.TEXT);
        gc.fillText("Закрыта на реконструкцию", x + 46, cy + rowH);
    }
}
