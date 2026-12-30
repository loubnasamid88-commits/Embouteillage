package rushhour.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Grille 6x6 contenant les véhicules. Aucune dépendance à l'interface graphique. */
public class Board {

    public static final int SIZE = 6;
    /** Ligne de la sortie (la voiture rouge est placée sur cette ligne). */
    public static final int EXIT_ROW = 2;

    private final List<Vehicle> vehicles = new ArrayList<>();

    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    /** Ajoute un véhicule s'il est dans la grille, ne chevauche rien et si son id est libre. */
    public boolean addVehicle(Vehicle v) {
        if (v.getRow() < 0 || v.getCol() < 0) return false;
        int endR = v.isHorizontal() ? v.getRow() : v.getRow() + v.getLength() - 1;
        int endC = v.isHorizontal() ? v.getCol() + v.getLength() - 1 : v.getCol();
        if (endR >= SIZE || endC >= SIZE) return false;
        if (v.isTarget() && !v.isHorizontal()) return false;
        for (Vehicle o : vehicles) {
            if (o.getId() == v.getId()) return false;
        }
        for (int i = 0; i < v.getLength(); i++) {
            int r = v.isHorizontal() ? v.getRow() : v.getRow() + i;
            int c = v.isHorizontal() ? v.getCol() + i : v.getCol();
            if (getVehicleAt(r, c) != null) return false;
        }
        vehicles.add(v);
        return true;
    }

    public boolean removeVehicle(Vehicle v) {
        return vehicles.remove(v);
    }

    public void clear() {
        vehicles.clear();
    }

    public Vehicle getVehicleAt(int r, int c) {
        for (Vehicle v : vehicles) {
            if (v.occupies(r, c)) return v;
        }
        return null;
    }

    public Vehicle getTarget() {
        for (Vehicle v : vehicles) {
            if (v.isTarget()) return v;
        }
        return null;
    }

    private boolean isInside(int r, int c) {
        return r >= 0 && c >= 0 && r < SIZE && c < SIZE;
    }

    /** Nombre de cases libres devant le véhicule (sens croissant : droite ou bas). */
    public int maxSlideForward(Vehicle v) {
        int n = 0;
        while (true) {
            int nr = v.isHorizontal() ? v.getRow() : v.getRow() + v.getLength() + n;
            int nc = v.isHorizontal() ? v.getCol() + v.getLength() + n : v.getCol();
            if (!isInside(nr, nc) || getVehicleAt(nr, nc) != null) return n;
            n++;
        }
    }

    /** Nombre de cases libres derrière le véhicule (sens décroissant : gauche ou haut). */
    public int maxSlideBackward(Vehicle v) {
        int n = 0;
        while (true) {
            int nr = v.isHorizontal() ? v.getRow() : v.getRow() - 1 - n;
            int nc = v.isHorizontal() ? v.getCol() - 1 - n : v.getCol();
            if (!isInside(nr, nc) || getVehicleAt(nr, nc) != null) return n;
            n++;
        }
    }

    public boolean canSlide(Vehicle v, int delta) {
        if (delta > 0) return delta <= maxSlideForward(v);
        if (delta < 0) return -delta <= maxSlideBackward(v);
        return true;
    }

    /** Fait glisser le véhicule de 'delta' cases (négatif = gauche / haut). */
    public void slide(Vehicle v, int delta) {
        if (!canSlide(v, delta)) {
            throw new IllegalArgumentException("Déplacement impossible : " + v + " delta=" + delta);
        }
        v.setAxisPos(v.getAxisPos() + delta);
    }

    /** La voiture rouge touche le bord droit : la sortie est atteinte. */
    public boolean isSolved() {
        Vehicle t = getTarget();
        return t != null && t.getCol() + t.getLength() == SIZE;
    }

    /** Sauvegarde des positions (même ordre que la liste des véhicules). */
    public int[] snapshot() {
        int[] s = new int[vehicles.size()];
        for (int i = 0; i < s.length; i++) s[i] = vehicles.get(i).getAxisPos();
        return s;
    }

    public void restore(int[] snapshot) {
        for (int i = 0; i < snapshot.length; i++) vehicles.get(i).setAxisPos(snapshot[i]);
    }

    public Board copy() {
        Board b = new Board();
        for (Vehicle v : vehicles) b.vehicles.add(v.copy());
        return b;
    }

    /** Prochain identifiant libre (A, B, C... en sautant 'R'), ou 0 s'il n'y en a plus. */
    public char nextFreeId() {
        for (char ch = 'A'; ch <= 'Z'; ch++) {
            if (ch == Vehicle.TARGET_ID) continue;
            boolean used = false;
            for (Vehicle v : vehicles) {
                if (v.getId() == ch) { used = true; break; }
            }
            if (!used) return ch;
        }
        return 0;
    }

    /** Représentation texte : 6 lignes de 6 caractères ('.' = vide). */
    public String toText() {
        char[][] g = new char[SIZE][SIZE];
        for (char[] row : g) Arrays.fill(row, '.');
        for (Vehicle v : vehicles) {
            for (int i = 0; i < v.getLength(); i++) {
                int r = v.isHorizontal() ? v.getRow() : v.getRow() + i;
                int c = v.isHorizontal() ? v.getCol() + i : v.getCol();
                g[r][c] = v.getId();
            }
        }
        StringBuilder sb = new StringBuilder();
        for (char[] row : g) sb.append(new String(row)).append('\n');
        return sb.toString();
    }
}
