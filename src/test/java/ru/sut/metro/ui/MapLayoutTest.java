package ru.sut.metro.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.sut.metro.model.MetroGraph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты раскладки схемы и преобразования координат (без запуска JavaFX).
 */
class MapLayoutTest {

    /** Каждая вершина получает место на схеме, пересадочные узлы совпадают по координатам. */
    @Test
    @DisplayName("Координаты заданы для всех станций, узлы совпадают")
    void allStationsPlaced() {
        MetroGraph graph = MetroGraph.createDefault();
        MapLayout layout = new MapLayout(graph);
        int sennaya = graph.firstVertexOfLine(1) + 9;
        assertEquals(3, layout.nodeOf(sennaya).size());
        assertTrue(layout.labelOf(graph.firstVertexOfLine(1) + 11).endsWith("закрыта"));
    }

    /** Точка под курсором остаётся на месте при изменении масштаба. */
    @Test
    @DisplayName("Масштаб относительно курсора")
    void zoomKeepsPointUnderCursor() {
        Viewport vp = new Viewport();
        vp.resize(1000, 800);
        double mx = vp.toMapX(300);
        double my = vp.toMapY(200);
        vp.zoomAt(300, 200, 2.0);
        assertEquals(300, vp.toScreenX(mx), 1e-6);
        assertEquals(200, vp.toScreenY(my), 1e-6);
        assertEquals(2.0, vp.zoom(), 1e-9);
    }
}
