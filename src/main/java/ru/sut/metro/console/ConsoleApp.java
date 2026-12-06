package ru.sut.metro.console;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.metro.model.MetroGraph;
import ru.sut.metro.model.Station;
import ru.sut.metro.service.AmbiguousStationException;
import ru.sut.metro.service.ClosedStationException;
import ru.sut.metro.service.RouteException;
import ru.sut.metro.service.Route;
import ru.sut.metro.service.RouteService;
import ru.sut.metro.service.StationNotFoundException;
import ru.sut.metro.service.TextFormat;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Консольный интерфейс: запрашивает станции и печатает маршрут.
 * Команды: «список» — все станции, «выход» — завершение работы.
 */
public final class ConsoleApp {

    /** Журнал событий класса. */
    private static final Logger LOG = LogManager.getLogger(ConsoleApp.class);
    /** Разделительная линия для вывода маршрута. */
    private static final String LINE = "-".repeat(64);

    /** Сервис поиска станций и маршрутов. */
    private final RouteService service;
    /** Источник ввода. */
    private final Scanner in;
    /** Поток вывода. */
    private final PrintStream out;

    /**
     * Создаёт консольное приложение.
     *
     * @param service сервис поиска маршрутов
     * @param in      источник ввода
     * @param out     поток вывода
     */
    public ConsoleApp(RouteService service, Scanner in, PrintStream out) {
        this.service = service;
        this.in = in;
        this.out = out;
    }

    /**
     * Запускает консольное приложение со стандартным вводом и выводом в UTF-8.
     */
    public static void launch() {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        Scanner in = new Scanner(System.in, StandardCharsets.UTF_8);
        new ConsoleApp(new RouteService(MetroGraph.createDefault()), in, out).run();
    }

    /**
     * Главный цикл: запрос станций и вывод маршрута до команды «выход».
     */
    public void run() {
        out.println("=== Поиск кратчайшего пути в метрополитене Санкт-Петербурга ===");
        out.println("Команды: «список» — все станции, «выход» — завершить работу.");
        try {
            while (true) {
                out.println();
                Integer from = askStation("Станция отправления: ");
                Integer to = from == null ? null : askStation("Станция назначения:  ");
                if (to == null) {
                    break;
                }
                printRoute(from, to);
            }
        } catch (NoSuchElementException e) {
            LOG.debug("Входной поток закрыт");
        }
        out.println("Работа завершена.");
    }

    /**
     * Запрашивает станцию, пока пользователь не введёт корректное название.
     *
     * @param prompt приглашение к вводу
     * @return номер вершины или null по команде «выход»
     */
    private Integer askStation(String prompt) {
        while (true) {
            out.print(prompt);
            String line = in.nextLine();
            String cmd = line.trim().toLowerCase();
            if (cmd.equals("выход") || cmd.equals("exit")) {
                return null;
            }
            if (cmd.equals("список")) {
                printAllStations();
                continue;
            }
            Integer v = tryResolve(line);
            if (v != null) {
                return v;
            }
        }
    }

    /**
     * Пытается определить вершину по названию, при необходимости спрашивая линию.
     *
     * @param line введённая строка
     * @return номер вершины или null, если нужно повторить ввод
     */
    private Integer tryResolve(String line) {
        try {
            int v = resolveWithLine(line);
            service.requireOpen(v);
            return v;
        } catch (ClosedStationException e) {
            out.println("  " + e.getMessage());
            return null;
        } catch (StationNotFoundException e) {
            out.println("  " + e.getMessage());
            if (e.suggestions().isEmpty()) {
                out.println("  Введите «список», чтобы увидеть все станции.");
            }
            return null;
        }
    }

    /**
     * Определяет вершину по названию; для одноимённых станций спрашивает линию.
     *
     * @param line введённая строка
     * @return номер вершины
     * @throws StationNotFoundException если название неизвестное
     */
    private int resolveWithLine(String line) throws StationNotFoundException {
        try {
            return service.resolve(line);
        } catch (AmbiguousStationException e) {
            return chooseLine(e.options());
        }
    }

    /**
     * Предлагает выбрать линию для станции, которая есть на нескольких линиях.
     *
     * @param options вершины-кандидаты
     * @return выбранная вершина
     */
    private int chooseLine(List<Integer> options) {
        out.println("  Станция «" + service.graph().station(options.get(0)).name() + "» есть на нескольких линиях:");
        IntStream.range(0, options.size()).forEach(i -> out.println("    " + (i + 1) + ") "
                + service.graph().lineName(service.graph().station(options.get(i)).line())));
        while (true) {
            out.print("  Выберите линию (1-" + options.size() + "): ");
            try {
                int k = Integer.parseInt(in.nextLine().trim());
                if (k >= 1 && k <= options.size()) {
                    return options.get(k - 1);
                }
            } catch (NumberFormatException e) {
                LOG.debug("Введён не номер линии");
            }
            out.println("  Введите число от 1 до " + options.size() + ".");
        }
    }

    /**
     * Находит и печатает маршрут; ошибки выводит сообщением.
     *
     * @param from вершина отправления
     * @param to   вершина назначения
     */
    private void printRoute(int from, int to) {
        out.println();
        try {
            Route route = service.findRoute(from, to);
            if (route.isTrivial()) {
                out.println("Станции совпадают: " + service.graph().station(from).label()
                        + ". Ехать никуда не нужно. Общее время: 0 минут.");
                return;
            }
            printSteps(route);
        } catch (RouteException e) {
            out.println(e.getMessage());
        }
    }

    /**
     * Печатает шаги маршрута, пересадки и итог.
     *
     * @param route маршрут
     */
    private void printSteps(Route route) {
        MetroGraph g = service.graph();
        List<Route.Step> steps = route.steps();
        out.println("Маршрут: " + g.station(steps.get(0).vertex()).label() + " → "
                + g.station(steps.get(steps.size() - 1).vertex()).label());
        out.println(LINE);
        for (int i = 0; i < steps.size(); i++) {
            printStep(steps, i);
        }
        out.println(LINE);
        out.println("Станций в маршруте: " + steps.size() + ", пересадок: " + route.transferCount());
        out.println("Общее время в пути: " + TextFormat.minutes(route.totalMinutes()) + " "
                + TextFormat.minutesWord(route.totalMinutes()));
    }

    /**
     * Печатает один шаг маршрута; перед сменой линии — строку пересадки и заголовок линии.
     *
     * @param steps шаги маршрута
     * @param i     индекс шага
     */
    private void printStep(List<Route.Step> steps, int i) {
        MetroGraph g = service.graph();
        Route.Step step = steps.get(i);
        Station s = g.station(step.vertex());
        if (step.viaTransfer()) {
            Station p = g.station(steps.get(i - 1).vertex());
            double walk = step.minutesFromStart() - steps.get(i - 1).minutesFromStart();
            out.println("   ⇄ ПЕРЕСАДКА: " + p.label() + " → " + s.label() + ", переход "
                    + TextFormat.minutes(walk) + " мин");
        }
        if (i == 0 || step.viaTransfer()) {
            out.println("[" + g.lineName(s.line()) + "]");
        }
        String time = (i == 0 || step.viaTransfer()) ? "" : "  (" + TextFormat.minutes(step.minutesFromStart()) + " мин)";
        String note = g.isClosed(step.vertex()) ? "  [закрыта — проезд без остановки]" : "";
        out.printf("  %2d. %s%s%s%n", i + 1, s.name(), time, note);
    }

    /**
     * Печатает названия всех станций по линиям.
     */
    private void printAllStations() {
        MetroGraph g = service.graph();
        for (int l = 0; l < g.lineCount(); l++) {
            final int line = l;
            String names = g.stations().stream()
                    .filter(s -> s.line() == line)
                    .map(Station::name)
                    .collect(Collectors.joining(", "));
            out.println(g.lineName(l) + ":");
            out.println("  " + names);
        }
    }
}
