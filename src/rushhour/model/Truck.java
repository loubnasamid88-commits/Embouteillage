package rushhour.model;

/** Camion : 3 cases. */
public class Truck extends Vehicle {
    public Truck(char id, Orientation o, int row, int col) {
        super(id, o, row, col);
    }

    @Override public int getLength() { return 3; }
    @Override public String getKind() { return "Camion"; }
}
