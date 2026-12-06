package ru.sut.metro.service;

import java.util.List;

/**
 * Найденный маршрут.
 *
 * @param steps        шаги маршрута в порядке следования
 * @param totalMinutes общее время в минутах
 */
public record Route(List<Step> steps, double totalMinutes) {

    /**
     * Шаг маршрута — прибытие в вершину.
     *
     * @param vertex          номер вершины
     * @param minutesFromStart время от начала поездки
     * @param viaTransfer     true, если в вершину пришли переходом с другой линии
     */
    public record Step(int vertex, double minutesFromStart, boolean viaTransfer) {
    }

    /**
     * Создаёт маршрут с неизменяемым списком шагов.
     *
     * @param steps        шаги маршрута
     * @param totalMinutes общее время
     */
    public Route {
        steps = List.copyOf(steps);
    }

    /**
     * Возвращает число пересадок.
     *
     * @return количество шагов, выполненных переходом
     */
    public long transferCount() {
        return steps.stream().filter(Step::viaTransfer).count();
    }

    /**
     * Возвращает число перегонов (переездов между соседними станциями одной линии).
     *
     * @return количество перегонов
     */
    public long rideCount() {
        return steps.size() - 1 - transferCount();
    }

    /**
     * Возвращает номера вершин маршрута.
     *
     * @return список вершин в порядке следования
     */
    public List<Integer> vertices() {
        return steps.stream().map(Step::vertex).toList();
    }

    /**
     * Проверяет, состоит ли маршрут из одной вершины (начало совпадает с концом).
     *
     * @return true для маршрута без движения
     */
    public boolean isTrivial() {
        return steps.size() == 1;
    }
}
