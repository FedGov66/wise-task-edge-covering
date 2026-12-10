import org.junit.jupiter.api.Test;
import ru.leti.wise.task.graph.model.Color;
import ru.leti.wise.task.graph.model.Edge;
import ru.leti.wise.task.graph.model.Graph;
import ru.leti.wise.task.graph.model.Vertex;
import ru.leti.wise.task.graph.util.JsonUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class EdgeCoveringNumberTest {

    private final EdgeCoveringNumber plugin = new EdgeCoveringNumber();

    @Test
    void emptyGraphHasZeroEdgeCover() {
        Graph graph = buildGraph(new int[]{}, new int[][]{}, false);
        assertThat(plugin.run(graph)).isEqualTo(0);
    }

    @Test
    void singleIsolatedVertexHasNoEdgeCover() {
        Graph graph = buildGraph(new int[]{1}, new int[][]{}, false);
        assertThat(plugin.run(graph)).isEqualTo(-1);
    }

    @Test
    void singleVertexWithSelfLoopHasEdgeCoverOne() {
        Graph graph = buildGraph(new int[]{1}, new int[][]{{1, 1}}, false);
        assertThat(plugin.run(graph)).isEqualTo(1);
    }

    @Test
    void pathsP2P3P4P5() {
        assertThat(plugin.run(buildGraph(new int[]{1, 2}, new int[][]{{1, 2}}, false))).isEqualTo(1);
        assertThat(plugin.run(buildGraph(new int[]{1, 2, 3}, new int[][]{{1, 2}, {2, 3}}, false))).isEqualTo(2);
        assertThat(plugin.run(buildGraph(new int[]{1, 2, 3, 4}, new int[][]{{1, 2}, {2, 3}, {3, 4}}, false))).isEqualTo(2);
        assertThat(plugin.run(buildGraph(new int[]{1, 2, 3, 4, 5}, new int[][]{{1, 2}, {2, 3}, {3, 4}, {4, 5}}, false))).isEqualTo(3);
    }

    @Test
    void oddCyclesC3AndC5() {
        Graph c3 = buildGraph(new int[]{1, 2, 3}, new int[][]{{1, 2}, {2, 3}, {3, 1}}, false);
        assertThat(plugin.run(c3)).isEqualTo(2);

        Graph c5 = buildGraph(new int[]{1, 2, 3, 4, 5}, new int[][]{{1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 1}}, false);
        assertThat(plugin.run(c5)).isEqualTo(3);
    }

    @Test
    void starGraphK14() {
        Graph star = buildGraph(
                new int[]{0, 1, 2, 3, 4},
                new int[][]{{0, 1}, {0, 2}, {0, 3}, {0, 4}},
                false
        );
        assertThat(plugin.run(star)).isEqualTo(4);
    }

    @Test
    void completeGraphsK4AndK5() {
        assertThat(plugin.run(completeGraph(4))).isEqualTo(2);
        assertThat(plugin.run(completeGraph(5))).isEqualTo(3);
    }

    @Test
    void petersenGraphHasPerfectMatching() {
        int[] vertices = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9};
        int[][] edges = {
                {0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 0},
                {5, 7}, {7, 9}, {9, 6}, {6, 8}, {8, 5},
                {0, 5}, {1, 6}, {2, 7}, {3, 8}, {4, 9}
        };
        Graph petersen = buildGraph(vertices, edges, false);
        assertThat(plugin.run(petersen)).isEqualTo(5);
    }

    @Test
    void directedBlossomGraphFromJsonResource() throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("blossom_graph.json")) {
            assertThat(is).isNotNull();
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            Graph graph = JsonUtils.deserializeGraph(json);
            assertThat(graph.isDirect()).isTrue();
            // Совершенное паросочетание: (1,2), (3,5), (4,6) -> nu(G) = 3, rho(G) = 6 - 3 = 3
            assertThat(plugin.run(graph)).isEqualTo(3);
        }
    }

    @Test
    void disconnectedGraphs() {
        // K2 U K3: 5 вершин, nu = 1 + 1 = 2, rho = 3
        Graph k2UnionK3 = buildGraph(
                new int[]{10, 20, 30, 40, 50},
                new int[][]{{10, 20}, {30, 40}, {40, 50}, {50, 30}},
                false
        );
        assertThat(plugin.run(k2UnionK3)).isEqualTo(3);

        // K2 U K1: есть изолированная вершина 30 -> -1
        Graph withIsolated = buildGraph(
                new int[]{10, 20, 30},
                new int[][]{{10, 20}},
                false
        );
        assertThat(plugin.run(withIsolated)).isEqualTo(-1);
    }

    @Test
    void directedGraphUsesUnderlyingIncidence() {
        Graph directed = buildGraph(
                new int[]{1, 2, 3, 4},
                new int[][]{{1, 2}, {2, 3}, {3, 4}},
                true
        );
        assertThat(plugin.run(directed)).isEqualTo(2);
    }

    @Test
    void matchesBruteForceOnRandomSmallGraphs() {
        Random random = new Random(42);
        for (int trial = 0; trial < 200; trial++) {
            int n = 1 + random.nextInt(6); // 1..6 вершин
            int[] vertices = new int[n];
            for (int i = 0; i < n; i++) {
                vertices[i] = (i + 1) * 7; // несмежные ID
            }
            List<int[]> edgeList = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    if (random.nextDouble() < 0.4) {
                        edgeList.add(new int[]{vertices[i], vertices[j]});
                    }
                }
            }
            int[][] edges = edgeList.toArray(new int[0][]);
            Graph graph = buildGraph(vertices, edges, false);

            int expected = bruteForceEdgeCoveringNumber(n, vertices, edges);
            assertThat(plugin.run(graph))
                    .as("Trial %d (n=%d, m=%d)", trial, n, edges.length)
                    .isEqualTo(expected);
        }
    }

    private int bruteForceEdgeCoveringNumber(int n, int[] vertices, int[][] edges) {
        int m = edges.length;
        int fullMask = (1 << n) - 1;
        int[] edgeMasks = new int[m];
        for (int i = 0; i < m; i++) {
            int u = indexOf(vertices, edges[i][0]);
            int v = indexOf(vertices, edges[i][1]);
            edgeMasks[i] = (1 << u) | (1 << v);
        }

        int best = Integer.MAX_VALUE;
        for (int subset = 0; subset < (1 << m); subset++) {
            int bits = Integer.bitCount(subset);
            if (bits >= best) {
                continue;
            }
            int covered = 0;
            for (int i = 0; i < m; i++) {
                if ((subset & (1 << i)) != 0) {
                    covered |= edgeMasks[i];
                }
            }
            if (covered == fullMask) {
                best = bits;
            }
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }

    private int indexOf(int[] arr, int value) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == value) {
                return i;
            }
        }
        return -1;
    }

    private Graph completeGraph(int n) {
        int[] vertices = new int[n];
        for (int i = 0; i < n; i++) {
            vertices[i] = i + 1;
        }
        List<int[]> edges = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                edges.add(new int[]{i + 1, j + 1});
            }
        }
        return buildGraph(vertices, edges.toArray(new int[0][]), false);
    }

    private Graph buildGraph(int[] vertexIds, int[][] edgePairs, boolean isDirect) {
        List<Vertex> vertices = new ArrayList<>();
        for (int id : vertexIds) {
            vertices.add(Vertex.builder()
                    .id(id)
                    .color(Color.GRAY)
                    .weight(0)
                    .label(String.valueOf(id))
                    .xCoordinate(0)
                    .yCoordinate(0)
                    .build());
        }
        List<Edge> edges = new ArrayList<>();
        for (int[] pair : edgePairs) {
            edges.add(Edge.builder()
                    .source(pair[0])
                    .target(pair[1])
                    .color(Color.GRAY)
                    .weight(0)
                    .label("")
                    .build());
        }
        return Graph.builder()
                .vertexCount(vertices.size())
                .edgeCount(edges.size())
                .isDirect(isDirect)
                .vertexList(vertices)
                .edgeList(edges)
                .build();
    }
}
