package ru.sut.metro;

import javafx.application.Application;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.metro.console.ConsoleApp;
import ru.sut.metro.ui.MetroApp;

import java.util.Arrays;

/**
 * Точка входа. Без аргументов открывает графический интерфейс на JavaFX,
 * с аргументом {@code --console} — консольный режим.
 * Отдельный класс-запускатель нужен, чтобы приложение стартовало из jar-файла,
 * в котором JavaFX находится в classpath.
 */
public final class Launcher {

    /** Журнал событий класса. */
    private static final Logger LOG = LogManager.getLogger(Launcher.class);

    /** Закрытый конструктор: класс содержит только метод main. */
    private Launcher() {
    }

    /**
     * Запускает приложение.
     *
     * @param args аргументы командной строки; {@code --console} включает консольный режим
     */
    public static void main(String[] args) {
        boolean console = Arrays.stream(args).anyMatch("--console"::equalsIgnoreCase);
        LOG.info("Запуск приложения, режим: {}", console ? "консоль" : "JavaFX");
        try {
            if (console) {
                ConsoleApp.launch();
            } else {
                Application.launch(MetroApp.class, args);
            }
        } catch (RuntimeException e) {
            LOG.error("Аварийное завершение", e);
            throw e;
        }
        LOG.info("Приложение завершено");
    }
}
