package rushhour.solver;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import rushhour.model.Board;
import rushhour.model.Vehicle;

/**
 * Solveur par parcours en largeur (BFS) sur le graphe des états.
 * Un état = positions (le long de leur axe) de tous les véhicules.
 * Un coup = un véhicule glisse d'une ou plusieurs cases dans un sens.
 * Le BFS garantit que la solution trouvée comporte un nombre minimal de coups.
 */
public final class Solver {

    private Solver() { }

    /** Un coup : le véhicule d'indice 'vehicleIndex' glisse de 'delta' cases (signé). */
    public static final class Move {
        private final int vehicleIndex;
        private final int delta;

        public Move(int vehicleIndex, int delta) {
            this.vehicleIndex = vehicleIndex;
            this.delta = delta;
        }

        public int getVehicleIndex() { return vehicleIndex; }
        public int getDelta() { return delta; }
    }

    /** Résultat de la résolution. */
    public static final class Result {
        private final boolean solved;
        private final List<Move> moves;
        private final int explored;
        private final long millis;

        Result(boolean solved, List<Move> moves, int explored, long millis) {
            this.solved = solved;
            this.moves = moves;
            this.explored = explored;
            this.millis = millis;
        }

        public boolean isSolved() { return solved; }
        public List<Move> getMoves() { return moves; }
        /** Nombre d'états distincts visités. */
        public int getExplored() { return explored; }
        public long getMillis() { return millis; }
    }

    private static final class Node {
        final char[] pos;
        final Node parent;
        final Move move;

        Node(char[] pos, Node parent, Move move) {
            this.pos = pos;
            this.parent = parent;
            this.move = move;
        }
    }

    public static Result solve(Board board) {
        long t0 = System.nanoTime();
        List<Vehicle> vs = board.getVehicles();
        int n = vs.size();
        final int size = Board.SIZE;

        int target = -1;
        boolean[] horiz = new boolean[n];
        int[] fixed = new int[n];
        int[] len = new int[n];
        char[] start = new char[n];
        for (int i = 0; i < n; i++) {
            Vehicle v = vs.get(i);
            horiz[i] = v.isHorizontal();
            fixed[i] = horiz[i] ? v.getRow() : v.getCol();
            len[i] = v.getLength();
            start[i] = (char) v.getAxisPos();
            if (v.isTarget()) target = i;
        }
        if (target < 0) {
            return new Result(false, Collections.<Move>emptyList(), 0, 0);
        }

        Queue<Node> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Node root = new Node(start, null, null);
        queue.add(root);
        visited.add(new String(start));

        Node goal = null;
        boolean[] occ = new boolean[size * size];

        while (!queue.isEmpty()) {
            Node cur = queue.poll();
            if (cur.pos[target] + len[target] == size) {
                goal = cur;
                break;
            }
            // Occupation de la grille pour cet état
            java.util.Arrays.fill(occ, false);
            for (int i = 0; i < n; i++) {
                for (int k = 0; k < len[i]; k++) {
                    int r = horiz[i] ? fixed[i] : cur.pos[i] + k;
                    int c = horiz[i] ? cur.pos[i] + k : fixed[i];
                    occ[r * size + c] = true;
                }
            }
            for (int i = 0; i < n; i++) {
                // sens + : droite ou bas
                for (int step = 1; ; step++) {
                    int p = cur.pos[i] + len[i] - 1 + step;
                    if (p >= size) break;
                    int idx = horiz[i] ? fixed[i] * size + p : p * size + fixed[i];
                    if (occ[idx]) break;
                    enqueue(cur, i, step, queue, visited);
                }
                // sens - : gauche ou haut
                for (int step = 1; ; step++) {
                    int p = cur.pos[i] - step;
                    if (p < 0) break;
                    int idx = horiz[i] ? fixed[i] * size + p : p * size + fixed[i];
                    if (occ[idx]) break;
                    enqueue(cur, i, -step, queue, visited);
                }
            }
        }

        long ms = (System.nanoTime() - t0) / 1_000_000;
        if (goal == null) {
            return new Result(false, Collections.<Move>emptyList(), visited.size(), ms);
        }
        List<Move> path = new ArrayList<>();
        for (Node x = goal; x.parent != null; x = x.parent) path.add(x.move);
        Collections.reverse(path);
        return new Result(true, path, visited.size(), ms);
    }

    private static void enqueue(Node cur, int vehicle, int delta, Queue<Node> queue, Set<String> visited) {
        char[] next = cur.pos.clone();
        next[vehicle] = (char) (next[vehicle] + delta);
        String key = new String(next);
        if (visited.add(key)) {
            queue.add(new Node(next, cur, new Move(vehicle, delta)));
        }
    }
}
