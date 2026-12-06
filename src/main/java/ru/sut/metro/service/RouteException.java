package ru.sut.metro.service;

/**
 * Базовое исключение ошибок поиска маршрута. Сообщение предназначено для показа пользователю.
 */
public class RouteException extends Exception {

    /** Версия сериализованной формы. */
    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с сообщением для пользователя.
     *
     * @param message текст ошибки
     */
    public RouteException(String message) {
        super(message);
    }
}
