package ru.sut.metro.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.sut.metro.algo.Dijkstra;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты построения графа и матрицы смежности.
 */
class MetroGraphTest {

    private MetroGraph graph;

    /** Создаёт граф по данным схемы 2025 года перед каждым тестом. */
    @BeforeEach
    void setUp() {
        graph = MetroGraph.createDefault();
    }

    /** Число вершин равно сумме станций всех линий. */
    @Test
    @DisplayName("75 вершин: по одной на каждую станцию каждой линии")
    void vertexCount() {
        assertEquals(75, graph.size());
        assertEquals(6, graph.lineCount());
    }

    /** На главной диагонали матрицы стоят нули. */
    @Test
    @DisplayName("На главной диагонали нули")
    void diagonalIsZero() {
        double[][] m = graph.adjacencyMatrix();
        for (int i = 0; i < m.length; i++) {
            assertEquals(0.0, m[i][i]);
        }
    }

    /** Матрица неориентированного графа симметрична. */
    @Test
    @DisplayName("Матрица симметрична")
    void matrixIsSymmetric() {
        double[][] m = graph.adjacencyMatrix();
        for (int i = 0; i < m.length; i++) {
            for (int j = 0; j < m.length; j++) {
                assertEquals(m[i][j], m[j][i], "ячейки [" + i + "][" + j + "]");
            }
        }
    }

    /** Рёбер ровно столько, сколько перегонов и переходов. */
    @Test
    @DisplayName("79 рёбер: 69 перегонов и 10 переходов")
    void edgeCount() {
        int rides = MetroData.LINES.stream().mapToInt(l -> l.stations().size() - 1).sum();
        assertEquals(69, rides);
        assertEquals(rides + MetroData.TRANSFERS.size(), graph.edgeCount());
    }

    /** Отсутствие ребра обозначено бесконечностью. */
    @Test
    @DisplayName("Нет ребра — POSITIVE_INFINITY")
    void missingEdgeIsInfinity() {
        assertEquals(Double.POSITIVE_INFINITY, graph.weight(0, graph.size() - 1));
    }

    /** Из любой вершины достижимы все остальные. */
    @Test
    @DisplayName("Граф связный")
    void graphIsConnected() {
        double[] dist = Dijkstra.run(graph.adjacencyMatrix(), 0).dist();
        for (double d : dist) {
            assertTrue(d < Double.POSITIVE_INFINITY);
        }
    }

    /** Копия матрицы не влияет на граф. */
    @Test
    @DisplayName("adjacencyMatrix возвращает копию")
    void matrixIsCopy() {
        double[][] m = graph.adjacencyMatrix();
        m[0][1] = 999;
        assertFalse(graph.weight(0, 1) == 999);
    }

    /** Закрытые станции отмечены. */
    @Test
    @DisplayName("Фрунзенская и Парк Победы закрыты")
    void closedStations() {
        long closed = java.util.stream.IntStream.range(0, graph.size()).filter(graph::isClosed).count();
        assertEquals(2, closed);
    }

    /** Ошибка в данных обнаруживается при построении. */
    @Test
    @DisplayName("Неверное число перегонов — исключение")
    void invalidDataRejected() {
        MetroData.LineData bad = new MetroData.LineData("Линия X", List.of("А", "Б"), List.of());
        assertThrows(IllegalArgumentException.class, () -> new MetroGraph(List.of(bad), List.of(), List.of()));
    }
}
