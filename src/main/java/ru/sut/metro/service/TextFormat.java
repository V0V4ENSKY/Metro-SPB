package ru.sut.metro.service;

import java.util.Locale;

/**
 * Форматирование чисел и согласование слов с числительными.
 */
public final class TextFormat {

    /** Закрытый конструктор: класс содержит только статические методы. */
    private TextFormat() {
    }

    /**
     * Форматирует число минут: целое — без дробной части, иначе с одним знаком после точки.
     *
     * @param minutes число минут
     * @return строковое представление
     */
    public static String minutes(double minutes) {
        if (minutes == Math.rint(minutes)) {
            return String.valueOf((long) minutes);
        }
        return String.format(Locale.US, "%.1f", minutes);
    }

    /**
     * Подбирает форму слова «минута» для числа минут.
     *
     * @param minutes число минут
     * @return «минута», «минуты» или «минут»
     */
    public static String minutesWord(double minutes) {
        if (minutes != Math.rint(minutes)) {
            return "минуты";
        }
        return plural((long) minutes, "минута", "минуты", "минут");
    }

    /**
     * Подбирает форму существительного для целого числа.
     *
     * @param k    число
     * @param one  форма для 1 («пересадка»)
     * @param few  форма для 2–4 («пересадки»)
     * @param many форма для 5–20 («пересадок»)
     * @return нужная форма слова
     */
    public static String plural(long k, String one, String few, String many) {
        long n100 = Math.abs(k) % 100;
        long n10 = n100 % 10;
        if (n100 >= 11 && n100 <= 14) {
            return many;
        }
        if (n10 == 1) {
            return one;
        }
        return (n10 >= 2 && n10 <= 4) ? few : many;
    }
}
