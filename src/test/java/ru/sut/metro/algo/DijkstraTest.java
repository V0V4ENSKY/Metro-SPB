package ru.sut.metro.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.sut.metro.model.MetroGraph;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты алгоритма Дейкстры.
 */
class DijkstraTest {

    private static final double INF = Double.POSITIVE_INFINITY;
    private static final double EPS = 1e-9;

    /**
     * Вычисляет расстояния между всеми парами вершин алгоритмом Флойда–Уоршелла (эталон).
     *
     * @param matrix матрица смежности
     * @return матрица кратчайших расстояний
     */
    private static double[][] floydWarshall(double[][] matrix) {
        int n = matrix.length;
        double[][] d = new double[n][];
        for (int i = 0; i < n; i++) {
            d[i] = matrix[i].clone();
        }
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    d[i][j] = Math.min(d[i][j], d[i][k] + d[k][j]);
                }
            }
        }
        return d;
    }

    /** Результаты совпадают с независимым алгоритмом для всех пар вершин. */
    @Test
    @DisplayName("Совпадение с Флойдом–Уоршеллом для всех 5625 пар")
    void matchesFloydWarshall() {
        double[][] m = MetroGraph.createDefault().adjacencyMatrix();
        double[][] expected = floydWarshall(m);
        for (int s = 0; s < m.length; s++) {
            double[] dist = Dijkstra.run(m, s).dist();
            for (int t = 0; t < m.length; t++) {
                assertEquals(expected[s][t], dist[t], EPS, "пара " + s + " → " + t);
            }
        }
    }

    /** Восстановленный путь проходит по рёбрам и его длина равна расстоянию. */
    @Test
    @DisplayName("Маршруты для всех пар корректны")
    void pathsAreConsistent() {
        double[][] m = MetroGraph.createDefault().adjacencyMatrix();
        for (int s = 0; s < m.length; s++) {
            Dijkstra.ShortestPaths r = Dijkstra.run(m, s);
            for (int t = 0; t < m.length; t++) {
                List<Integer> path = r.pathTo(t);
                assertEquals(s, path.get(0));
                assertEquals(t, path.get(path.size() - 1));
                double sum = 0;
                for (int i = 0; i + 1 < path.size(); i++) {
                    double w = m[path.get(i)][path.get(i + 1)];
                    assertTrue(w < INF, "ребро должно существовать");
                    sum += w;
                }
                assertEquals(r.dist()[t], sum, EPS);
            }
        }
    }

    /** Недостижимая вершина остаётся с бесконечным расстоянием и без предшественника. */
    @Test
    @DisplayName("Несвязный граф: dist = ∞, prev = −1")
    void unreachableVertex() {
        double[][] m = {{0, 2, INF}, {2, 0, INF}, {INF, INF, 0}};
        Dijkstra.ShortestPaths r = Dijkstra.run(m, 0);
        assertFalse(r.isReachable(2));
        assertEquals(-1, r.prev()[2]);
        assertEquals(2.0, r.dist()[1]);
        assertEquals(0, r.prev()[1]);
    }

    /** Путь из вершины в саму себя имеет нулевую длину. */
    @Test
    @DisplayName("Начало совпадает с концом")
    void sameVertex() {
        double[][] m = MetroGraph.createDefault().adjacencyMatrix();
        Dijkstra.ShortestPaths r = Dijkstra.run(m, 10);
        assertEquals(0.0, r.dist()[10]);
        assertEquals(List.of(10), r.pathTo(10));
    }

    /** Алгоритм выбирает более быстрый путь, даже если в нём больше рёбер. */
    @Test
    @DisplayName("Выбирается путь с меньшим весом, а не с меньшим числом рёбер")
    void prefersLighterPath() {
        double[][] m = {{0, 10, 1, INF}, {10, 0, INF, 1}, {1, INF, 0, 1}, {INF, 1, 1, 0}};
        Dijkstra.ShortestPaths r = Dijkstra.run(m, 0);
        assertEquals(3.0, r.dist()[1]);
        assertEquals(List.of(0, 2, 3, 1), r.pathTo(1));
    }
}
