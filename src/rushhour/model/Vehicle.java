package rushhour.model;

/**
 * Véhicule abstrait : occupe 'length' cases consécutives et ne peut glisser
 * que dans l'axe de son orientation. (row, col) = case en haut / à gauche.
 */
public abstract class Vehicle {

    /** Identifiant réservé à la voiture rouge (celle qui doit sortir). */
    public static final char TARGET_ID = 'R';

    private final char id;
    private final Orientation orientation;
    private int row;
    private int col;

    protected Vehicle(char id, Orientation orientation, int row, int col) {
        this.id = id;
        this.orientation = orientation;
        this.row = row;
        this.col = col;
    }

    /** Fabrique : 2 cases -> Car, 3 cases -> Truck. */
    public static Vehicle create(char id, int length, Orientation o, int row, int col) {
        switch (length) {
            case 2:  return new Car(id, o, row, col);
            case 3:  return new Truck(id, o, row, col);
            default: throw new IllegalArgumentException("Longueur invalide : " + length);
        }
    }

    public abstract int getLength();

    public abstract String getKind();

    public char getId() { return id; }
    public Orientation getOrientation() { return orientation; }
    public boolean isHorizontal() { return orientation == Orientation.HORIZONTAL; }
    public boolean isTarget() { return id == TARGET_ID; }
    public int getRow() { return row; }
    public int getCol() { return col; }

    /** Position le long de l'axe de déplacement (colonne si horizontal, ligne sinon). */
    public int getAxisPos() { return isHorizontal() ? col : row; }

    public void setAxisPos(int p) {
        if (isHorizontal()) col = p; else row = p;
    }

    public boolean occupies(int r, int c) {
        if (isHorizontal()) return r == row && c >= col && c < col + getLength();
        return c == col && r >= row && r < row + getLength();
    }

    public Vehicle copy() {
        return create(id, getLength(), orientation, row, col);
    }

    @Override
    public String toString() {
        return getKind() + " " + id + " (" + row + "," + col + ") " + orientation;
    }
}
