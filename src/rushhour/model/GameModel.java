package rushhour.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import rushhour.solver.Solver;

/** État d'une partie : grille, compteur de coups, historique (annulation). */
public class GameModel {

    private Level level;
    private Board board = new Board();
    private int[] initial = new int[0];
    private int moves;
    private int optimal = -1;
    private final Deque<int[]> history = new ArrayDeque<>();
    private final List<GameListener> listeners = new ArrayList<>();

    public void addListener(GameListener l) { listeners.add(l); }

    private void fire() {
        for (GameListener l : new ArrayList<>(listeners)) l.modelChanged();
    }

    public void loadLevel(Level level) {
        this.level = level;
        this.board = level.getBoard().copy();
        this.initial = board.snapshot();
        this.moves = 0;
        this.history.clear();
        Solver.Result r = Solver.solve(board);
        this.optimal = r.isSolved() ? r.getMoves().size() : -1;
        fire();
    }

    public void restart() {
        if (level == null) return;
        board.restore(initial);
        moves = 0;
        history.clear();
        fire();
    }

    /** Glisse un véhicule de delta cases = un coup. Retourne false si impossible. */
    public boolean moveVehicle(Vehicle v, int delta) {
        if (delta == 0 || !board.canSlide(v, delta)) return false;
        history.push(board.snapshot());
        board.slide(v, delta);
        moves++;
        fire();
        return true;
    }

    public boolean canUndo() { return !history.isEmpty(); }

    public void undo() {
        if (history.isEmpty()) return;
        board.restore(history.pop());
        moves--;
        fire();
    }

    public Level getLevel() { return level; }
    public Board getBoard() { return board; }
    public int getMoves() { return moves; }

    /** Nombre minimal de coups (BFS), -1 si le niveau n'a pas de solution. */
    public int getOptimal() { return optimal; }

    public boolean isSolved() { return board.isSolved(); }
}
