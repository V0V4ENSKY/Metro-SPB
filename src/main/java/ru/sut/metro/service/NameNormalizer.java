package ru.sut.metro.service;

import java.util.Locale;

/**
 * Приведение названий станций к единому виду для сравнения без учёта регистра,
 * буквы «ё», дефисов и лишних пробелов.
 */
public final class NameNormalizer {

    /** Русская локаль для перевода в нижний регистр. */
    private static final Locale RU = Locale.forLanguageTag("ru");

    /** Закрытый конструктор: класс содержит только статические методы. */
    private NameNormalizer() {
    }

    /**
     * Нормализует строку: обрезает пробелы, переводит в нижний регистр, заменяет «ё» на «е»,
     * дефисы — на пробелы и сжимает повторяющиеся пробелы.
     *
     * @param s исходная строка (null считается пустой)
     * @return нормализованная строка
     */
    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.trim()
                .toLowerCase(RU)
                .replace('ё', 'е')
                .replace('-', ' ')
                .replaceAll("\\s+", " ");
    }
}
