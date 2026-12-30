package rushhour.model;

/** Voiture : 2 cases. */
public class Car extends Vehicle {
    public Car(char id, Orientation o, int row, int col) {
        super(id, o, row, col);
    }

    @Override public int getLength() { return 2; }
    @Override public String getKind() { return isTarget() ? "Voiture rouge" : "Voiture"; }
}
