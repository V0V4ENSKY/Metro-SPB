package ru.sut.metro.algo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Алгоритм Дейкстры на матрице смежности. Реализован без сторонних библиотек:
 * минимум ищется линейным просмотром, соседи — просмотром строки матрицы. Сложность O(n²).
 */
public final class Dijkstra {

    /**
     * Результат работы алгоритма.
     *
     * @param dist кратчайшие расстояния от источника; {@link Double#POSITIVE_INFINITY} — недостижимо
     * @param prev предшественники вершин в кратчайших путях; −1 у источника и недостижимых вершин
     */
    public record ShortestPaths(double[] dist, int[] prev) {

        /**
         * Проверяет, достижима ли вершина из источника.
         *
         * @param target вершина
         * @return true, если путь существует
         */
        public boolean isReachable(int target) {
            return dist[target] != Double.POSITIVE_INFINITY;
        }

        /**
         * Восстанавливает кратчайший путь от источника до вершины.
         *
         * @param target конечная вершина
         * @return вершины пути в порядке следования
         */
        public List<Integer> pathTo(int target) {
            return restorePath(prev, target);
        }
    }

    /** Закрытый конструктор: класс содержит только статические методы. */
    private Dijkstra() {
    }

    /**
     * Находит кратчайшие расстояния от источника до всех вершин.
     *
     * @param matrix матрица смежности с неотрицательными весами
     * @param source номер вершины-источника
     * @return массивы расстояний и предшественников
     */
    public static ShortestPaths run(double[][] matrix, int source) {
        int n = matrix.length;
        double[] dist = new double[n];
        int[] prev = new int[n];
        boolean[] visited = new boolean[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(prev, -1);
        dist[source] = 0.0;
        for (int step = 0; step < n; step++) {
            int u = nearestUnvisited(dist, visited);
            if (u == -1) {
                break;
            }
            visited[u] = true;
            relaxNeighbours(matrix, u, dist, prev, visited);
        }
        return new ShortestPaths(dist, prev);
    }

    /**
     * Ищет непосещённую вершину с минимальной конечной оценкой расстояния.
     *
     * @param dist    текущие оценки
     * @param visited признаки посещения
     * @return номер вершины или −1, если таких вершин нет
     */
    private static int nearestUnvisited(double[] dist, boolean[] visited) {
        int best = -1;
        for (int i = 0; i < dist.length; i++) {
            if (!visited[i] && dist[i] != Double.POSITIVE_INFINITY && (best == -1 || dist[i] < dist[best])) {
                best = i;
            }
        }
        return best;
    }

    /**
     * Выполняет релаксацию рёбер вершины u, просматривая строку u матрицы.
     *
     * @param matrix  матрица смежности
     * @param u       текущая вершина
     * @param dist    оценки расстояний (изменяются)
     * @param prev    предшественники (изменяются)
     * @param visited признаки посещения
     */
    private static void relaxNeighbours(double[][] matrix, int u, double[] dist, int[] prev, boolean[] visited) {
        double[] row = matrix[u];
        for (int v = 0; v < row.length; v++) {
            if (v == u || visited[v] || row[v] == Double.POSITIVE_INFINITY) {
                continue;
            }
            double candidate = dist[u] + row[v];
            if (candidate < dist[v]) {
                dist[v] = candidate;
                prev[v] = u;
            }
        }
    }

    /**
     * Восстанавливает путь по массиву предшественников.
     *
     * @param prev   массив предшественников
     * @param target конечная вершина
     * @return вершины от источника до target
     */
    public static List<Integer> restorePath(int[] prev, int target) {
        List<Integer> path = new ArrayList<>();
        for (int v = target; v != -1; v = prev[v]) {
            path.add(v);
        }
        Collections.reverse(path);
        return path;
    }
}
