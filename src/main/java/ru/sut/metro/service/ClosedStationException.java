package ru.sut.metro.service;

/**
 * Выбрана станция, закрытая на реконструкцию.
 */
public class ClosedStationException extends RouteException {

    /** Версия сериализованной формы. */
    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение для закрытой станции.
     *
     * @param stationName название станции
     */
    public ClosedStationException(String stationName) {
        super("«" + stationName + "» закрыта на реконструкцию — поезда идут без остановки.");
    }
}
