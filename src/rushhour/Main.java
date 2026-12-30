package rushhour;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import rushhour.io.LevelLoader;
import rushhour.model.Level;
import rushhour.view.MainFrame;

/** Point d'entrée. Les niveaux sont lus dans le dossier "levels" (à la racine du projet). */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // look and feel par défaut
            }
            Path dir = Paths.get("levels");
            List<Level> levels = new ArrayList<>(LevelLoader.loadDirectory(dir));
            if (levels.isEmpty()) {
                JOptionPane.showMessageDialog(null,
                        "Aucun niveau trouvé dans le dossier \"" + dir.toAbsolutePath() + "\".\n"
                        + "Lancez le programme depuis la racine du projet (là où se trouve le dossier levels).",
                        "Embouteillage", JOptionPane.ERROR_MESSAGE);
            }
            new MainFrame(levels, dir).setVisible(true);
        });
    }
}
