package ru.sut.metro.service;

/**
 * Между выбранными станциями нет пути.
 */
public class NoPathException extends RouteException {

    /** Версия сериализованной формы. */
    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение об отсутствии пути.
     *
     * @param from подпись станции отправления
     * @param to   подпись станции назначения
     */
    public NoPathException(String from, String to) {
        super("Путь от «" + from + "» до «" + to + "» не существует.");
    }
}
