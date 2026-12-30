package rushhour.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rushhour.model.Board;
import rushhour.model.Level;
import rushhour.model.Orientation;
import rushhour.model.Vehicle;

/**
 * Lecture / écriture des niveaux (fichiers texte).
 *
 * Format :
 *   # Nom du niveau            (ligne de commentaire, la première donne le nom)
 *   ..AAB.                     (6 lignes de 6 caractères)
 *   ....B.                     '.' = case vide
 *   RR..BC                     'R' = voiture rouge (horizontale)
 *   ...DDC                     lettre = un véhicule (2 cases = voiture, 3 = camion)
 *   ...E..
 *   ...E..
 */
public final class LevelLoader {

    private LevelLoader() { }

    public static Level load(Path file) throws IOException, LevelFormatException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        String fallbackName = file.getFileName().toString().replaceFirst("\\.[^.]+$", "");
        return parse(lines, fallbackName);
    }

    public static Level parse(List<String> lines, String fallbackName) throws LevelFormatException {
        String name = fallbackName;
        boolean nameSet = false;
        List<String> rows = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("#")) {
                String txt = line.substring(1).trim();
                if (!nameSet && !txt.isEmpty()) { name = txt; nameSet = true; }
                continue;
            }
            rows.add(line);
        }
        if (rows.size() != Board.SIZE) {
            throw new LevelFormatException("Il faut " + Board.SIZE + " lignes de grille (trouvé : " + rows.size() + ").");
        }

        Map<Character, List<int[]>> cells = new LinkedHashMap<>();
        for (int r = 0; r < Board.SIZE; r++) {
            String row = rows.get(r);
            if (row.length() != Board.SIZE) {
                throw new LevelFormatException("La ligne " + (r + 1) + " doit avoir " + Board.SIZE + " caractères.");
            }
            for (int c = 0; c < Board.SIZE; c++) {
                char ch = Character.toUpperCase(row.charAt(c));
                if (ch == '.') continue;
                if (ch < 'A' || ch > 'Z') {
                    throw new LevelFormatException("Caractère invalide '" + ch + "' ligne " + (r + 1) + ".");
                }
                cells.computeIfAbsent(ch, k -> new ArrayList<>()).add(new int[] {r, c});
            }
        }

        Board board = new Board();
        for (Map.Entry<Character, List<int[]>> e : cells.entrySet()) {
            char id = e.getKey();
            List<int[]> list = e.getValue();
            int n = list.size();
            if (n != 2 && n != 3) {
                throw new LevelFormatException("Le véhicule '" + id + "' occupe " + n + " cases (2 ou 3 attendues).");
            }
            int r0 = list.get(0)[0], c0 = list.get(0)[1];
            Orientation o;
            if (list.get(1)[0] == r0) o = Orientation.HORIZONTAL;
            else if (list.get(1)[1] == c0) o = Orientation.VERTICAL;
            else throw new LevelFormatException("Le véhicule '" + id + "' n'est pas aligné.");
            for (int i = 0; i < n; i++) {
                int er = o == Orientation.HORIZONTAL ? r0 : r0 + i;
                int ec = o == Orientation.HORIZONTAL ? c0 + i : c0;
                if (list.get(i)[0] != er || list.get(i)[1] != ec) {
                    throw new LevelFormatException("Le véhicule '" + id + "' n'est pas contigu.");
                }
            }
            if (id == Vehicle.TARGET_ID && o != Orientation.HORIZONTAL) {
                throw new LevelFormatException("La voiture rouge 'R' doit être horizontale.");
            }
            board.addVehicle(Vehicle.create(id, n, o, r0, c0));
        }
        if (board.getTarget() == null) {
            throw new LevelFormatException("Aucune voiture rouge 'R' dans le niveau.");
        }
        return new Level(name, board);
    }

    /** Charge tous les fichiers .txt d'un dossier (triés par nom). Les fichiers invalides sont ignorés. */
    public static List<Level> loadDirectory(Path dir) {
        List<Level> result = new ArrayList<>();
        if (!Files.isDirectory(dir)) return result;
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.txt")) {
            for (Path p : ds) files.add(p);
        } catch (IOException ex) {
            return result;
        }
        Collections.sort(files);
        for (Path p : files) {
            try {
                result.add(load(p));
            } catch (IOException | LevelFormatException ex) {
                System.err.println("Niveau ignoré (" + p.getFileName() + ") : " + ex.getMessage());
            }
        }
        return result;
    }

    public static void save(Board board, String name, Path file) throws IOException {
        String content = "# " + name + "\n" + board.toText();
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
    }
}
