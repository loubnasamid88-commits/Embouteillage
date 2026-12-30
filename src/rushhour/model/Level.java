package rushhour.model;

/** Un niveau : un nom et une configuration initiale de la grille. */
public class Level {
    private final String name;
    private final Board board;

    public Level(String name, Board board) {
        this.name = name;
        this.board = board;
    }

    public String getName() { return name; }

    /** Configuration initiale (ne pas la modifier : utiliser copy()). */
    public Board getBoard() { return board; }

    @Override
    public String toString() { return name; }
}
