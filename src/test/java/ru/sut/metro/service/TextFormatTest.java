package ru.sut.metro.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Тесты форматирования времени и согласования слов.
 */
class TextFormatTest {

    /** Целое число минут выводится без дробной части. */
    @Test
    @DisplayName("Формат минут")
    void minutesFormat() {
        assertEquals("49", TextFormat.minutes(49.0));
        assertEquals("49.5", TextFormat.minutes(49.5));
    }

    /** Форма слова «минута» согласуется с числом. */
    @Test
    @DisplayName("Согласование «минута / минуты / минут»")
    void minutesWord() {
        assertEquals("минута", TextFormat.minutesWord(21));
        assertEquals("минуты", TextFormat.minutesWord(3));
        assertEquals("минут", TextFormat.minutesWord(12));
        assertEquals("минуты", TextFormat.minutesWord(1.5));
    }

    /** Нормализация названий. */
    @Test
    @DisplayName("Нормализация названий станций")
    void normalize() {
        assertEquals("площадь ленина", NameNormalizer.normalize("  Площадь   ЛЕНИНА "));
        assertEquals("звездная", NameNormalizer.normalize("Звёздная"));
        assertEquals("", NameNormalizer.normalize(null));
    }
}
