package ru.sut.metro.service;

import java.util.List;

/**
 * Название встречается на нескольких линиях: пользователь должен выбрать линию.
 */
public class AmbiguousStationException extends RouteException {

    /** Версия сериализованной формы. */
    private static final long serialVersionUID = 1L;

    /** Вершины-кандидаты на разных линиях. */
    private final transient List<Integer> options;

    /**
     * Создаёт исключение для неоднозначного названия.
     *
     * @param name    название станции
     * @param options вершины с этим названием
     */
    public AmbiguousStationException(String name, List<Integer> options) {
        super("Станция «" + name + "» есть на нескольких линиях — выберите линию.");
        this.options = List.copyOf(options);
    }

    /**
     * Возвращает вершины, между которыми нужно выбрать.
     *
     * @return неизменяемый список номеров вершин
     */
    public List<Integer> options() {
        return options;
    }
}
