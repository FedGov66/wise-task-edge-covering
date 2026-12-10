import ru.leti.wise.task.graph.model.Edge;
import ru.leti.wise.task.graph.model.Graph;
import ru.leti.wise.task.graph.model.Vertex;
import ru.leti.wise.task.plugin.graph.GraphCharacteristic;

import java.util.*;

/**
 * Вычисляет число рёберного покрытия графа rho(G) — минимальное число рёбер,
 * покрывающих все вершины графа.
 *
 * По теореме Галлаи для графа без изолированных вершин:
 * rho(G) = |V| - nu(G),
 * где nu(G) — число паросочетания (размер наибольшего паросочетания),
 * вычисляемое алгоритмом сжатия цветков Эдмондса за O(|V|^3).
 *
 * Если в графе есть хотя бы одна изолированная вершина, рёберного покрытия
 * не существует — возвращается -1. Для пустого графа (|V| = 0) возвращается 0.
 */
public class EdgeCoveringNumber implements GraphCharacteristic {

    @Override
    public int run(Graph graph) {
        if (graph == null || graph.getVertexList() == null || graph.getVertexList().isEmpty()) {
            return 0;
        }

        List<Vertex> vertices = graph.getVertexList();
        int n = vertices.size();

        Map<Integer, Integer> idToIndex = new HashMap<>(n * 2);
        for (int i = 0; i < n; i++) {
            idToIndex.put(vertices.get(i).getId(), i);
        }

        boolean[] hasIncidentEdge = new boolean[n];
        List<Set<Integer>> adjSets = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            adjSets.add(new HashSet<>());
        }

        List<Edge> edges = graph.getEdgeList();
        if (edges != null) {
            for (Edge edge : edges) {
                Integer u = idToIndex.get(edge.getSource());
                Integer v = idToIndex.get(edge.getTarget());
                if (u == null || v == null) {
                    continue;
                }
                hasIncidentEdge[u] = true;
                hasIncidentEdge[v] = true;
                if (!u.equals(v)) {
                    adjSets.get(u).add(v);
                    adjSets.get(v).add(u);
                }
            }
        }

        for (boolean incident : hasIncidentEdge) {
            if (!incident) {
                return -1;
            }
        }

        List<List<Integer>> adj = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            adj.add(new ArrayList<>(adjSets.get(i)));
        }

        int maxMatching = findMaxMatching(n, adj);
        return n - maxMatching;
    }

    /**
     * Алгоритм сжатия цветков Эдмондса для нахождения размера наибольшего
     * паросочетания в произвольном неориентированном графе.
     */
    private int findMaxMatching(int n, List<List<Integer>> adj) {
        int[] match = new int[n];
        int[] parent = new int[n];
        int[] base = new int[n];
        boolean[] used = new boolean[n];
        boolean[] blossom = new boolean[n];
        Arrays.fill(match, -1);

        for (int i = 0; i < n; i++) {
            if (match[i] == -1) {
                int v = findAugmentingPath(i, n, adj, match, parent, base, used, blossom);
                while (v != -1) {
                    int pv = parent[v];
                    int ppv = match[pv];
                    match[v] = pv;
                    match[pv] = v;
                    v = ppv;
                }
            }
        }

        int matchingSize = 0;
        for (int i = 0; i < n; i++) {
            if (match[i] != -1 && i < match[i]) {
                matchingSize++;
            }
        }
        return matchingSize;
    }

    private int findAugmentingPath(
            int root,
            int n,
            List<List<Integer>> adj,
            int[] match,
            int[] parent,
            int[] base,
            boolean[] used,
            boolean[] blossom
    ) {
        Arrays.fill(used, false);
        Arrays.fill(parent, -1);
        for (int i = 0; i < n; i++) {
            base[i] = i;
        }

        used[root] = true;
        int[] queue = new int[n];
        int qHead = 0;
        int qTail = 0;
        queue[qTail++] = root;

        while (qHead < qTail) {
            int v = queue[qHead++];
            for (int to : adj.get(v)) {
                if (base[v] == base[to] || match[v] == to) {
                    continue;
                }
                if (to == root || (match[to] != -1 && parent[match[to]] != -1)) {
                    int curBase = lca(v, to, n, match, parent, base);
                    Arrays.fill(blossom, false);
                    markPath(v, curBase, to, match, parent, base, blossom);
                    markPath(to, curBase, v, match, parent, base, blossom);
                    for (int i = 0; i < n; i++) {
                        if (blossom[base[i]]) {
                            base[i] = curBase;
                            if (!used[i]) {
                                used[i] = true;
                                queue[qTail++] = i;
                            }
                        }
                    }
                } else if (parent[to] == -1) {
                    parent[to] = v;
                    if (match[to] == -1) {
                        return to;
                    }
                    int next = match[to];
                    used[next] = true;
                    queue[qTail++] = next;
                }
            }
        }
        return -1;
    }

    private int lca(int a, int b, int n, int[] match, int[] parent, int[] base) {
        boolean[] visited = new boolean[n];
        while (true) {
            a = base[a];
            visited[a] = true;
            if (match[a] == -1) {
                break;
            }
            a = parent[match[a]];
        }
        while (true) {
            b = base[b];
            if (visited[b]) {
                return b;
            }
            b = parent[match[b]];
        }
    }

    private void markPath(
            int v,
            int b,
            int children,
            int[] match,
            int[] parent,
            int[] base,
            boolean[] blossom
    ) {
        while (base[v] != b) {
            blossom[base[v]] = true;
            blossom[base[match[v]]] = true;
            parent[v] = children;
            children = match[v];
            v = parent[match[v]];
        }
    }
}
