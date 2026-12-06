package ru.sut.metro.ui;

import ru.sut.metro.model.MetroGraph;
import ru.sut.metro.model.Station;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Расположение станций на схеме в стиле официальной схемы метрополитена.
 * Координаты заданы на условной плоскости; станции одного пересадочного узла
 * имеют одинаковые координаты. Класс не зависит от JavaFX.
 */
public final class MapLayout {

    /** Сторона подписи относительно станции. */
    public enum Side {
        /** Справа. */ RIGHT,
        /** Слева. */ LEFT,
        /** Сверху. */ TOP,
        /** Снизу. */ BOTTOM,
        /** Сверху справа. */ TOP_RIGHT,
        /** Сверху слева. */ TOP_LEFT,
        /** Снизу справа. */ BOTTOM_RIGHT,
        /** Снизу слева. */ BOTTOM_LEFT
    }

    /**
     * Точка на условной плоскости схемы.
     *
     * @param x горизонтальная координата
     * @param y вертикальная координата
     */
    public record Point(double x, double y) {
    }

    /**
     * Положение станции и её подписи.
     *
     * @param point место станции
     * @param side  сторона подписи
     * @param dx    сдвиг подписи по X в десятых долях размера шрифта
     * @param dy    сдвиг подписи по Y в десятых долях размера шрифта
     */
    public record Placement(Point point, Side side, int dx, int dy) {
    }

    /** Границы условной плоскости. */
    public static final double MIN_X = 0, MAX_X = 1660, MIN_Y = 190, MAX_Y = 1900;

    /** Сокращения сторон подписи для таблицы координат. */
    private static final Side R = Side.RIGHT, L = Side.LEFT, T = Side.TOP, B = Side.BOTTOM;
    /** Сокращения диагональных сторон подписи для таблицы координат. */
    private static final Side TR = Side.TOP_RIGHT, TL = Side.TOP_LEFT, BR = Side.BOTTOM_RIGHT, BL = Side.BOTTOM_LEFT;

    /** Координаты и подписи станций по линиям, в порядке станций в данных. */
    private static final Object[][][] COORDS = {
            {{980, 220, R}, {980, 288, R}, {980, 356, R}, {980, 425, R}, {980, 482, R},
             {980, 613, R}, {980, 694, R}, {980, 773, R}, {980, 860, R}, {980, 953, TR},
             {980, 1068, BL, -4, 14}, {815, 1208, R, 3, 4}, {690, 1265, TL, 0, -6}, {475, 1363, TL}, {338, 1427, TL},
             {262, 1522, TL, 0, -15}, {262, 1578, R}, {262, 1630, L}, {262, 1692, L}},
            {{690, 220, R}, {690, 280, R}, {690, 347, R}, {690, 415, R}, {690, 482, R},
             {690, 552, R}, {690, 692, R}, {690, 816, R}, {690, 953, TR}, {690, 1068, BL},
             {690, 1265, L, 0, -5}, {690, 1363, R}, {690, 1418, L}, {690, 1507, L}, {690, 1568, L},
             {690, 1632, L}, {690, 1676, L}, {690, 1722, L}},
            {{185, 553, R}, {185, 660, R}, {185, 826, R}, {478, 953, T, -18, 0}, {690, 953, BR},
             {980, 953, BR}, {1225, 1068, TR, 0, -24}, {1225, 1505, R}, {1225, 1593, R},
             {1225, 1680, R}, {1225, 1768, R}, {1225, 1858, R}},
            {{440, 1012, L}, {690, 1068, BR, 14, 0}, {980, 1068, TR}, {1105, 1068, B},
             {1225, 1068, TR}, {1405, 1120, R}, {1405, 1210, R}, {1405, 1400, R}, {1405, 1505, R}},
            {{390, 405, R}, {390, 483, R}, {390, 670, R}, {438, 770, R}, {478, 816, R},
             {625, 986, L}, {690, 1068, TR}, {815, 1208, BR, 22, 10}, {912, 1320, R}, {975, 1393, R},
             {1002, 1505, R}, {1002, 1593, R}, {1002, 1680, R}, {1002, 1768, R}, {1002, 1858, R}},
            {{150, 1575, L}, {262, 1522, TL}}
    };

    /** Изгибы линий: {линия, номер перегона, x1, y1, x2, y2, ...}. */
    private static final int[][] BENDS = {
            {0, 10, 980, 1118, 950, 1150},
            {0, 14, 290, 1448, 262, 1480},
            {2, 2, 185, 922, 216, 953},
            {2, 5, 1196, 953, 1225, 982},
            {3, 0, 462, 1052, 494, 1068},
            {3, 4, 1376, 1068, 1405, 1097},
            {4, 2, 390, 712, 410, 742},
            {4, 9, 1002, 1422}
    };

    /** Граф метрополитена. */
    private final MetroGraph graph;
    /** Положение каждой вершины на схеме. */
    private final List<Placement> placements = new ArrayList<>();
    /** Промежуточные точки изгибов перегонов. */
    private final Map<Long, List<Point>> bends = new HashMap<>();

    /**
     * Создаёт раскладку схемы для графа.
     *
     * @param graph граф метрополитена
     * @throws IllegalStateException если координаты заданы не для всех станций
     */
    public MapLayout(MetroGraph graph) {
        this.graph = graph;
        for (Object[][] line : COORDS) {
            for (Object[] c : line) {
                placements.add(toPlacement(c));
            }
        }
        if (placements.size() != graph.size()) {
            throw new IllegalStateException("Координаты заданы для " + placements.size()
                    + " станций из " + graph.size());
        }
        for (int[] b : BENDS) {
            bends.put(key(b[0], b[1]), toPoints(b));
        }
    }

    /**
     * Преобразует строку массива COORDS в описание положения.
     *
     * @param c {x, y, сторона[, dx, dy]}
     * @return положение станции
     */
    private static Placement toPlacement(Object[] c) {
        int dx = c.length > 3 ? (Integer) c[3] : 0;
        int dy = c.length > 4 ? (Integer) c[4] : 0;
        return new Placement(new Point((Integer) c[0], (Integer) c[1]), (Side) c[2], dx, dy);
    }

    /**
     * Извлекает промежуточные точки изгиба из строки массива BENDS.
     *
     * @param b {линия, перегон, x1, y1, ...}
     * @return список точек
     */
    private static List<Point> toPoints(int[] b) {
        List<Point> pts = new ArrayList<>();
        for (int i = 2; i + 1 < b.length; i += 2) {
            pts.add(new Point(b[i], b[i + 1]));
        }
        return pts;
    }

    /**
     * Ключ для поиска изгиба перегона.
     *
     * @param line    индекс линии
     * @param segment номер перегона на линии
     * @return ключ
     */
    private static long key(int line, int segment) {
        return line * 1000L + segment;
    }

    /**
     * Возвращает положение станции.
     *
     * @param v номер вершины
     * @return положение и сторона подписи
     */
    public Placement placement(int v) {
        return placements.get(v);
    }

    /**
     * Возвращает точки ломаной для перегона между соседними вершинами одной линии.
     *
     * @param u первая вершина
     * @param v вторая вершина
     * @return точки от u до v, включая изгибы
     */
    public List<Point> edgePoints(int u, int v) {
        int a = Math.min(u, v);
        int b = Math.max(u, v);
        int line = graph.station(a).line();
        List<Point> pts = new ArrayList<>();
        pts.add(placement(a).point());
        pts.addAll(bends.getOrDefault(key(line, a - graph.firstVertexOfLine(line)), List.of()));
        pts.add(placement(b).point());
        if (u > v) {
            java.util.Collections.reverse(pts);
        }
        return pts;
    }

    /**
     * Возвращает вершины, расположенные в той же точке, что и v (пересадочный узел).
     *
     * @param v номер вершины
     * @return список вершин узла, включая v
     */
    public List<Integer> nodeOf(int v) {
        Point p = placement(v).point();
        List<Integer> node = new ArrayList<>();
        for (int u = 0; u < placements.size(); u++) {
            if (placements.get(u).point().equals(p)) {
                node.add(u);
            }
        }
        return node;
    }

    /**
     * Возвращает подпись станции на схеме (как на официальной схеме, с переносами строк).
     *
     * @param v номер вершины
     * @return текст подписи
     */
    public String labelOf(int v) {
        Station s = graph.station(v);
        String text = switch (s.name()) {
            case "Технологический институт" -> s.name() + " " + (s.line() == 0 ? "1" : "2");
            case "Площадь Александра Невского" -> "Площадь\nАлександра Невского " + (s.line() == 2 ? "1" : "2");
            case "Проспект Большевиков" -> "Проспект\nБольшевиков";
            default -> s.name();
        };
        return graph.isClosed(v) ? text + "\nзакрыта" : text;
    }
}
