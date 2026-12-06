package ru.sut.metro.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.metro.algo.Dijkstra;
import ru.sut.metro.model.MetroGraph;
import ru.sut.metro.model.Station;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Поиск станций по названию и построение маршрута с минимальным временем.
 * Используется и консольным, и графическим интерфейсом.
 */
public final class RouteService {

    /** Сколько подсказок показывать при ошибке ввода. */
    private static final int MAX_HINTS = 3;

    /** Журнал событий класса. */
    private static final Logger LOG = LogManager.getLogger(RouteService.class);

    /** Граф метрополитена. */
    private final MetroGraph graph;

    /**
     * Создаёт сервис для графа метрополитена.
     *
     * @param graph граф метрополитена
     */
    public RouteService(MetroGraph graph) {
        this.graph = graph;
    }

    /**
     * Возвращает граф, с которым работает сервис.
     *
     * @return граф метрополитена
     */
    public MetroGraph graph() {
        return graph;
    }

    /**
     * Находит все вершины, название которых совпадает с введённым без учёта регистра и «ё».
     *
     * @param input введённое название
     * @return номера вершин (пустой список, если совпадений нет)
     */
    public List<Integer> findByName(String input) {
        String key = NameNormalizer.normalize(input);
        return IntStream.range(0, graph.size())
                .filter(v -> NameNormalizer.normalize(graph.station(v).name()).equals(key))
                .boxed()
                .toList();
    }

    /**
     * Подбирает вершины для подсказок при вводе: сначала названия, начинающиеся с введённой строки,
     * затем содержащие её.
     *
     * @param input введённая строка
     * @return номера вершин, отсортированные по названию
     */
    public List<Integer> suggestVertices(String input) {
        String key = NameNormalizer.normalize(input);
        if (key.isEmpty()) {
            return List.of();
        }
        Comparator<Integer> byName = Comparator.comparing(v -> graph.station(v).name());
        List<Integer> starts = matching(name -> name.startsWith(key)).sorted(byName).toList();
        List<Integer> contains = matching(name -> !name.startsWith(key) && name.contains(key)).sorted(byName).toList();
        List<Integer> result = new ArrayList<>(starts);
        result.addAll(contains);
        return result;
    }

    /**
     * Возвращает поток вершин, нормализованное название которых удовлетворяет условию.
     *
     * @param condition условие на нормализованное название
     * @return поток номеров вершин
     */
    private Stream<Integer> matching(java.util.function.Predicate<String> condition) {
        return IntStream.range(0, graph.size())
                .filter(v -> condition.test(NameNormalizer.normalize(graph.station(v).name())))
                .boxed();
    }

    /**
     * Возвращает уникальные похожие названия для сообщения об ошибке.
     *
     * @param input введённая строка
     * @return до трёх названий
     */
    public List<String> similarNames(String input) {
        if (NameNormalizer.normalize(input).length() < 2) {
            return List.of();
        }
        return suggestVertices(input).stream()
                .map(v -> graph.station(v).name())
                .distinct()
                .limit(MAX_HINTS)
                .toList();
    }

    /**
     * Определяет вершину по введённому названию.
     *
     * @param input введённое название
     * @return номер вершины
     * @throws StationNotFoundException  если название пустое или неизвестное
     * @throws AmbiguousStationException если станция есть на нескольких линиях
     */
    public int resolve(String input) throws StationNotFoundException, AmbiguousStationException {
        List<Integer> found = findByName(input);
        if (found.isEmpty()) {
            LOG.warn("Станция не найдена: «{}»", input);
            throw new StationNotFoundException(input == null ? "" : input, similarNames(input));
        }
        if (found.size() > 1) {
            throw new AmbiguousStationException(graph.station(found.get(0)).name(), found);
        }
        return found.get(0);
    }

    /**
     * Строит маршрут с минимальным суммарным временем проезда и пересадок.
     *
     * @param from вершина отправления
     * @param to   вершина назначения
     * @return найденный маршрут
     * @throws ClosedStationException если начало или конец — закрытая станция
     * @throws NoPathException        если путь не существует
     */
    public Route findRoute(int from, int to) throws ClosedStationException, NoPathException {
        requireOpen(from);
        requireOpen(to);
        Dijkstra.ShortestPaths paths = Dijkstra.run(graph.adjacencyMatrix(), from);
        if (!paths.isReachable(to)) {
            LOG.warn("Путь не найден: {} -> {}", graph.station(from).label(), graph.station(to).label());
            throw new NoPathException(graph.station(from).label(), graph.station(to).label());
        }
        Route route = toRoute(paths.pathTo(to), paths.dist());
        LOG.info("Маршрут {} -> {}: {} мин, пересадок {}", graph.station(from).label(),
                graph.station(to).label(), TextFormat.minutes(route.totalMinutes()), route.transferCount());
        return route;
    }

    /**
     * Проверяет, что станция открыта для начала или окончания поездки.
     *
     * @param v номер вершины
     * @throws ClosedStationException если станция закрыта
     */
    public void requireOpen(int v) throws ClosedStationException {
        if (graph.isClosed(v)) {
            LOG.warn("Выбрана закрытая станция: {}", graph.station(v).label());
            throw new ClosedStationException(graph.station(v).name());
        }
    }

    /**
     * Превращает список вершин в маршрут с временем и признаками пересадок.
     *
     * @param path вершины маршрута
     * @param dist расстояния от источника
     * @return маршрут
     */
    private Route toRoute(List<Integer> path, double[] dist) {
        List<Route.Step> steps = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            int v = path.get(i);
            boolean transfer = i > 0 && isTransfer(path.get(i - 1), v);
            steps.add(new Route.Step(v, dist[v], transfer));
        }
        return new Route(steps, dist[path.get(path.size() - 1)]);
    }

    /**
     * Проверяет, является ли ребро переходом между линиями.
     *
     * @param u первая вершина
     * @param v вторая вершина
     * @return true, если вершины на разных линиях
     */
    public boolean isTransfer(int u, int v) {
        Station a = graph.station(u);
        Station b = graph.station(v);
        return a.line() != b.line();
    }
}
