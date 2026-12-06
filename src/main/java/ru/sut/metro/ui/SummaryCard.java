package ru.sut.metro.ui;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import ru.sut.metro.service.Route;
import ru.sut.metro.service.TextFormat;

/**
 * Карточка итога: общее время в пути, число перегонов и пересадок.
 */
public final class SummaryCard extends VBox {

    /** Общее время в пути. */
    private final Label time = new Label();
    /** Число перегонов и пересадок. */
    private final Label info = new Label();

    /**
     * Создаёт скрытую карточку итога.
     */
    public SummaryCard() {
        Label caption = new Label("В пути");
        caption.getStyleClass().add("muted");
        time.getStyleClass().add("summary-time");
        info.getStyleClass().add("muted");
        getChildren().addAll(caption, time, info);
        getStyleClass().add("card");
        hideCard();
    }

    /**
     * Показывает итог для маршрута.
     *
     * @param route найденный маршрут
     */
    public void showRoute(Route route) {
        long rides = route.rideCount();
        long transfers = route.transferCount();
        String ridesText = rides + " " + TextFormat.plural(rides, "перегон", "перегона", "перегонов");
        String transfersText = transfers == 0 ? "без пересадок"
                : transfers + " " + TextFormat.plural(transfers, "пересадка", "пересадки", "пересадок");
        show(route.totalMinutes(), route.isTrivial() ? "ехать не нужно" : ridesText + " · " + transfersText);
    }

    /**
     * Показывает карточку с заданными значениями.
     *
     * @param minutes общее время
     * @param details пояснение
     */
    private void show(double minutes, String details) {
        time.setText(TextFormat.minutes(minutes) + " мин");
        info.setText(details);
        setVisible(true);
        setManaged(true);
    }

    /**
     * Скрывает карточку.
     */
    public void hideCard() {
        setVisible(false);
        setManaged(false);
    }
}
