package ru.sut.metro.service;

import java.util.List;

/**
 * Станция с введённым названием не найдена. Содержит подсказки похожих названий.
 */
public class StationNotFoundException extends RouteException {

    /** Версия сериализованной формы. */
    private static final long serialVersionUID = 1L;

    /** Похожие названия станций. */
    private final transient List<String> suggestions;

    /**
     * Создаёт исключение для неизвестного названия.
     *
     * @param input       введённая строка
     * @param suggestions похожие названия (может быть пустым)
     */
    public StationNotFoundException(String input, List<String> suggestions) {
        super(buildMessage(input, suggestions));
        this.suggestions = List.copyOf(suggestions);
    }

    /**
     * Формирует текст сообщения с подсказками.
     *
     * @param input       введённая строка
     * @param suggestions похожие названия
     * @return текст сообщения
     */
    private static String buildMessage(String input, List<String> suggestions) {
        if (input.isBlank()) {
            return "Название станции не указано.";
        }
        String base = "Станция «" + input.trim() + "» не найдена.";
        return suggestions.isEmpty() ? base : base + " Возможно: " + String.join(", ", suggestions) + ".";
    }

    /**
     * Возвращает похожие названия станций.
     *
     * @return неизменяемый список подсказок
     */
    public List<String> suggestions() {
        return suggestions;
    }
}
