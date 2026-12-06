package ru.sut.metro.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.sut.metro.model.MetroGraph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты поиска станций и построения маршрутов.
 */
class RouteServiceTest {

    private RouteService service;

    /** Создаёт сервис перед каждым тестом. */
    @BeforeEach
    void setUp() {
        service = new RouteService(MetroGraph.createDefault());
    }

    /**
     * Находит вершину по названию и номеру линии.
     *
     * @param name       название станции
     * @param lineNumber номер линии, начиная с 1
     * @return номер вершины
     */
    private int vertex(String name, int lineNumber) {
        return service.findByName(name).stream()
                .filter(v -> service.graph().station(v).lineNumber() == lineNumber)
                .findFirst().orElseThrow();
    }

    /**
     * Возвращает время маршрута между станциями.
     *
     * @param a     станция отправления
     * @param lineA линия станции отправления
     * @param b     станция назначения
     * @param lineB линия станции назначения
     * @return время в минутах
     * @throws RouteException если маршрут не найден
     */
    private double time(String a, int lineA, String b, int lineB) throws RouteException {
        return service.findRoute(vertex(a, lineA), vertex(b, lineB)).totalMinutes();
    }

    /** Контрольные маршруты с заранее посчитанным временем. */
    @Test
    @DisplayName("Контрольные маршруты")
    void controlRoutes() throws RouteException {
        assertEquals(49.5, time("Девяткино", 1, "Купчино", 2));
        assertEquals(44.0, time("Девяткино", 1, "Юго-Западная", 6));
        assertEquals(28.5, time("Звёздная", 2, "Площадь Александра Невского", 4));
        assertEquals(25.5, time("Горный институт", 4, "Юго-Западная", 6));
        assertEquals(1.5, time("Технологический институт", 1, "Технологический институт", 2));
    }

    /** Число пересадок и перегонов в маршруте. */
    @Test
    @DisplayName("Подсчёт пересадок и перегонов")
    void transfersAndRides() throws RouteException {
        Route r = service.findRoute(vertex("Горный институт", 4), vertex("Юго-Западная", 6));
        assertEquals(3, r.transferCount());
        assertEquals(6, r.rideCount());
    }

    /** Регистр, «ё», дефисы и лишние пробелы не учитываются. */
    @Test
    @DisplayName("Ввод без учёта регистра, «ё», дефисов и пробелов")
    void normalization() throws RouteException {
        int expected = vertex("Звёздная", 2);
        assertEquals(expected, service.resolve("  ЗВЕЗДНАЯ "));
        assertEquals(vertex("Комендантский проспект", 5), service.resolve("комендантский-проспект"));
    }

    /** Одноимённые станции требуют выбора линии. */
    @Test
    @DisplayName("Одноимённые станции — AmbiguousStationException")
    void ambiguousName() {
        AmbiguousStationException e = assertThrows(AmbiguousStationException.class,
                () -> service.resolve("технологический институт"));
        assertEquals(2, e.options().size());
    }

    /** Неизвестное название — исключение с подсказками. */
    @Test
    @DisplayName("Неизвестная станция — подсказки похожих названий")
    void unknownName() {
        StationNotFoundException e = assertThrows(StationNotFoundException.class, () -> service.resolve("звезд"));
        assertTrue(e.suggestions().contains("Звёздная"));
        assertThrows(StationNotFoundException.class, () -> service.resolve("Арбатская"));
        assertThrows(StationNotFoundException.class, () -> service.resolve("   "));
    }

    /** Закрытую станцию нельзя выбрать началом поездки, но через неё можно проехать. */
    @Test
    @DisplayName("Закрытая станция: нельзя выбрать, можно проехать")
    void closedStation() throws RouteException {
        int closed = vertex("Фрунзенская", 2);
        assertThrows(ClosedStationException.class, () -> service.findRoute(closed, vertex("Купчино", 2)));
        Route r = service.findRoute(vertex("Электросила", 2), vertex("Технологический институт", 2));
        assertTrue(r.vertices().contains(closed));
    }

    /** Совпадение начала и конца даёт маршрут без движения. */
    @Test
    @DisplayName("Начало совпадает с концом — 0 минут")
    void sameStation() throws RouteException {
        int v = vertex("Спортивная", 5);
        Route r = service.findRoute(v, v);
        assertTrue(r.isTrivial());
        assertEquals(0.0, r.totalMinutes());
    }

    /** Подсказки при вводе: сначала совпадения с начала названия. */
    @Test
    @DisplayName("Подсказки сортируются: сначала начало названия")
    void suggestionsOrder() {
        var list = service.suggestVertices("пл");
        assertTrue(list.size() >= 4);
        assertTrue(service.graph().station(list.get(0)).name().startsWith("Площадь"));
    }
}
