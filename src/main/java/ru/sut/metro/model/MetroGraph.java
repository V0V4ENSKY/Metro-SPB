package ru.sut.metro.model;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Взвешенный неориентированный граф метрополитена, хранимый в матрице смежности.
 * Каждой станции на каждой линии соответствует отдельная вершина; рёбра — перегоны и переходы.
 * На главной диагонали матрицы стоят нули, при отсутствии прямого соединения —
 * {@link Double#POSITIVE_INFINITY}.
 */
public final class MetroGraph {

    /** Значение элемента матрицы при отсутствии прямого соединения. */
    public static final double NO_EDGE = Double.POSITIVE_INFINITY;

    /** Журнал событий класса. */
    private static final Logger LOG = LogManager.getLogger(MetroGraph.class);

    /** Полные названия линий. */
    private final List<String> lineNames = new ArrayList<>();
    /** Вершины графа в порядке нумерации. */
    private final List<Station> stations = new ArrayList<>();
    /** Номер первой вершины каждой линии. */
    private final List<Integer> lineOffsets = new ArrayList<>();
    /** Матрица смежности: время перегона или перехода в минутах. */
    private final double[][] adj;
    /** Признаки закрытых станций. */
    private final boolean[] closed;

    /**
     * Строит граф по описанию линий, переходов и закрытых станций.
     *
     * @param lines     линии с названиями станций и временем перегонов
     * @param transfers переходы между линиями
     * @param closedRef закрытые станции
     * @throws IllegalArgumentException если данные противоречивы
     */
    public MetroGraph(List<MetroData.LineData> lines, List<MetroData.TransferData> transfers,
                      List<MetroData.StationRef> closedRef) {
        addVertices(lines);
        adj = createEmptyMatrix(stations.size());
        addLineEdges(lines);
        transfers.forEach(t -> addEdge(vertexOf(t.from()), vertexOf(t.to()), t.minutes()));
        closed = new boolean[stations.size()];
        closedRef.forEach(ref -> closed[vertexOf(ref)] = true);
        LOG.info("Граф построен: вершин {}, рёбер {}", size(), edgeCount());
    }

    /**
     * Создаёт граф по данным схемы 2025 года из {@link MetroData}.
     *
     * @return граф метрополитена
     */
    public static MetroGraph createDefault() {
        return new MetroGraph(MetroData.LINES, MetroData.TRANSFERS, MetroData.CLOSED);
    }

    /**
     * Добавляет вершины для всех станций всех линий и запоминает номер первой вершины каждой линии.
     *
     * @param lines описание линий
     */
    private void addVertices(List<MetroData.LineData> lines) {
        for (int l = 0; l < lines.size(); l++) {
            MetroData.LineData line = lines.get(l);
            if (line.times().size() != line.stations().size() - 1) {
                throw new IllegalArgumentException("Неверное число перегонов на линии " + (l + 1));
            }
            lineNames.add(line.name());
            lineOffsets.add(stations.size());
            final int lineIndex = l;
            line.stations().forEach(name -> stations.add(new Station(name, lineIndex)));
        }
    }

    /**
     * Создаёт матрицу n × n с нулями на диагонали и бесконечностью в остальных ячейках.
     *
     * @param n число вершин
     * @return новая матрица
     */
    private static double[][] createEmptyMatrix(int n) {
        double[][] m = new double[n][n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(m[i], NO_EDGE);
            m[i][i] = 0.0;
        }
        return m;
    }

    /**
     * Добавляет рёбра между соседними станциями каждой линии.
     *
     * @param lines описание линий
     */
    private void addLineEdges(List<MetroData.LineData> lines) {
        for (int l = 0; l < lines.size(); l++) {
            List<Double> times = lines.get(l).times();
            int first = lineOffsets.get(l);
            for (int k = 0; k < times.size(); k++) {
                addEdge(first + k, first + k + 1, times.get(k));
            }
        }
    }

    /**
     * Добавляет неориентированное ребро: заполняет обе симметричные ячейки матрицы.
     *
     * @param u      первая вершина
     * @param v      вторая вершина
     * @param weight вес ребра в минутах
     */
    private void addEdge(int u, int v, double weight) {
        adj[u][v] = weight;
        adj[v][u] = weight;
    }

    /**
     * Находит вершину по ссылке на станцию.
     *
     * @param ref название станции и номер линии
     * @return номер вершины
     * @throws IllegalArgumentException если такой станции нет
     */
    private int vertexOf(MetroData.StationRef ref) {
        return IntStream.range(0, stations.size())
                .filter(i -> stations.get(i).name().equals(ref.name())
                        && stations.get(i).lineNumber() == ref.lineNumber())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Станция не найдена: " + ref));
    }

    /**
     * Возвращает число вершин графа.
     *
     * @return число вершин
     */
    public int size() {
        return stations.size();
    }

    /**
     * Возвращает число рёбер графа (пар вершин с конечным весом).
     *
     * @return число рёбер
     */
    public int edgeCount() {
        int n = size();
        return (int) IntStream.range(0, n)
                .mapToLong(i -> IntStream.range(i + 1, n).filter(j -> adj[i][j] != NO_EDGE).count())
                .sum();
    }

    /**
     * Возвращает вершину по номеру.
     *
     * @param v номер вершины
     * @return станция
     */
    public Station station(int v) {
        return stations.get(v);
    }

    /**
     * Возвращает неизменяемый список всех вершин.
     *
     * @return список станций в порядке нумерации вершин
     */
    public List<Station> stations() {
        return Collections.unmodifiableList(stations);
    }

    /**
     * Возвращает вес ребра между вершинами.
     *
     * @param u первая вершина
     * @param v вторая вершина
     * @return время в минутах или {@link #NO_EDGE}
     */
    public double weight(int u, int v) {
        return adj[u][v];
    }

    /**
     * Возвращает копию матрицы смежности, чтобы внешний код не мог изменить граф.
     *
     * @return копия матрицы
     */
    public double[][] adjacencyMatrix() {
        return Arrays.stream(adj).map(double[]::clone).toArray(double[][]::new);
    }

    /**
     * Проверяет, закрыта ли станция на реконструкцию.
     *
     * @param v номер вершины
     * @return true, если поезда проходят станцию без остановки
     */
    public boolean isClosed(int v) {
        return closed[v];
    }

    /**
     * Возвращает число линий.
     *
     * @return число линий
     */
    public int lineCount() {
        return lineNames.size();
    }

    /**
     * Возвращает полное название линии.
     *
     * @param line индекс линии (0 — линия 1)
     * @return название линии
     */
    public String lineName(int line) {
        return lineNames.get(line);
    }

    /**
     * Возвращает краткое название линии без номера и цвета, например «Кировско-Выборгская».
     *
     * @param line индекс линии
     * @return краткое название
     */
    public String shortLineName(int line) {
        String full = lineName(line);
        return full.substring(full.indexOf('—') + 2, full.indexOf(" ("));
    }

    /**
     * Возвращает номер первой вершины линии.
     *
     * @param line индекс линии
     * @return номер вершины первой станции линии
     */
    public int firstVertexOfLine(int line) {
        return lineOffsets.get(line);
    }
}
