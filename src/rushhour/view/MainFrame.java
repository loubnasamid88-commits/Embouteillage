package rushhour.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.nio.file.Path;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

import rushhour.io.LevelFormatException;
import rushhour.io.LevelLoader;
import rushhour.model.Board;
import rushhour.model.GameListener;
import rushhour.model.GameModel;
import rushhour.model.Level;
import rushhour.model.Vehicle;
import rushhour.solver.Solver;

/** Fenêtre principale : grille + panneau de contrôle. */
public class MainFrame extends JFrame implements GameListener {

    private static final long serialVersionUID = 1L;

    private final GameModel model = new GameModel();
    private final GamePanel panel = new GamePanel(model);
    private final List<Level> levels;
    private final Path levelsDir;

    private final JComboBox<Level> combo = new JComboBox<>();
    private final JLabel movesLabel = new JLabel();
    private final JLabel optimalLabel = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final JButton prevBtn = new JButton("◀ Précédent");
    private final JButton nextBtn = new JButton("Suivant ▶");
    private final JButton restartBtn = new JButton("Recommencer");
    private final JButton undoBtn = new JButton("Annuler le coup");
    private final JButton hintBtn = new JButton("Indice");
    private final JButton solveBtn = new JButton("Résoudre (BFS)");
    private final JButton openBtn = new JButton("Ouvrir un fichier...");
    private final JButton editorBtn = new JButton("Éditeur de niveaux");

    private boolean ignoreCombo;
    private boolean winShown;
    private boolean busy;
    private int playToken;

    public MainFrame(List<Level> levels, Path levelsDir) {
        super("Embouteillage — Rush Hour");
        this.levels = levels;
        this.levelsDir = levelsDir;
        model.addListener(this);

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 20));
        side.setPreferredSize(new Dimension(250, 0));

        JLabel title = new JLabel("Embouteillage");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        side.add(left(title));
        side.add(Box.createVerticalStrut(12));

        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        for (Level l : levels) combo.addItem(l);
        combo.addActionListener(e -> {
            if (!ignoreCombo && combo.getSelectedIndex() >= 0) loadLevel(combo.getSelectedIndex());
        });
        side.add(combo);
        side.add(Box.createVerticalStrut(14));

        movesLabel.setFont(movesLabel.getFont().deriveFont(Font.BOLD, 18f));
        optimalLabel.setFont(optimalLabel.getFont().deriveFont(Font.BOLD, 18f));
        optimalLabel.setForeground(new Color(0x2E7D32));
        side.add(left(movesLabel));
        side.add(left(optimalLabel));
        side.add(Box.createVerticalStrut(10));
        side.add(left(status));
        side.add(Box.createVerticalStrut(14));

        for (JButton b : new JButton[] {prevBtn, nextBtn, restartBtn, undoBtn, hintBtn, solveBtn, openBtn, editorBtn}) {
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            side.add(b);
            side.add(Box.createVerticalStrut(6));
        }

        prevBtn.addActionListener(e -> shiftLevel(-1));
        nextBtn.addActionListener(e -> shiftLevel(1));
        restartBtn.addActionListener(e -> { stopPlayback(); model.restart(); });
        undoBtn.addActionListener(e -> model.undo());
        hintBtn.addActionListener(e -> showHint());
        solveBtn.addActionListener(e -> { if (busy) stopPlayback(); else solveAndPlay(); });
        openBtn.addActionListener(e -> openFile());
        editorBtn.addActionListener(e -> openEditor());

        add(panel, BorderLayout.CENTER);
        add(side, BorderLayout.EAST);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);

        if (!levels.isEmpty()) loadLevel(0);
    }

    private static JLabel left(JLabel l) {
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    // ---------- gestion des niveaux ----------

    private void loadLevel(int index) {
        stopPlayback();
        ignoreCombo = true;
        combo.setSelectedIndex(index);
        ignoreCombo = false;
        winShown = false;
        status.setText(" ");
        model.loadLevel(levels.get(index));
    }

    private void shiftLevel(int d) {
        int i = combo.getSelectedIndex() + d;
        if (i >= 0 && i < levels.size()) loadLevel(i);
    }

    private void addAndLoad(Level l) {
        levels.add(l);
        ignoreCombo = true;
        combo.addItem(l);
        ignoreCombo = false;
        loadLevel(levels.size() - 1);
    }

    private void openFile() {
        JFileChooser fc = new JFileChooser(levelsDir.toFile());
        fc.setFileFilter(new FileNameExtensionFilter("Niveaux (*.txt)", "txt"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            addAndLoad(LevelLoader.load(fc.getSelectedFile().toPath()));
        } catch (java.io.IOException | LevelFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Fichier de niveau invalide", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openEditor() {
        stopPlayback();
        EditorDialog dlg = new EditorDialog(this, levelsDir);
        dlg.setVisible(true);
        Level l = dlg.getResult();
        if (l != null) addAndLoad(l);
    }

    // ---------- aide : indice, solveur ----------

    private void showHint() {
        Solver.Result r = Solver.solve(model.getBoard());
        if (!r.isSolved() || r.getMoves().isEmpty()) {
            status.setText("<html>Rien à suggérer.</html>");
            return;
        }
        Solver.Move m = r.getMoves().get(0);
        Vehicle v = model.getBoard().getVehicles().get(m.getVehicleIndex());
        panel.setHighlight(v);
        int n = Math.abs(m.getDelta());
        String dir = v.isHorizontal() ? (m.getDelta() > 0 ? "vers la droite" : "vers la gauche")
                                      : (m.getDelta() > 0 ? "vers le bas" : "vers le haut");
        status.setText("<html>Indice : déplacez le véhicule en jaune de " + n + " case" + (n > 1 ? "s" : "") + " " + dir
                + ".<br>Il reste " + r.getMoves().size() + " coup(s) au minimum.</html>");
    }

    private void solveAndPlay() {
        Solver.Result r = Solver.solve(model.getBoard());
        if (!r.isSolved()) {
            status.setText("<html>Aucune solution depuis cette position.</html>");
            return;
        }
        if (r.getMoves().isEmpty()) return;
        status.setText("<html>BFS : " + r.getMoves().size() + " coups, " + r.getExplored()
                + " états explorés en " + r.getMillis() + " ms.</html>");
        setBusy(true);
        final int token = ++playToken;
        playStep(r.getMoves(), 0, token);
    }

    private void playStep(List<Solver.Move> moves, int i, int token) {
        if (token != playToken) return;
        if (i >= moves.size()) { setBusy(false); return; }
        Solver.Move m = moves.get(i);
        Vehicle v = model.getBoard().getVehicles().get(m.getVehicleIndex());
        panel.animateMove(v, m.getDelta(), () -> {
            if (token != playToken) return;
            model.moveVehicle(v, m.getDelta());
            Timer pause = new Timer(250, e -> playStep(moves, i + 1, token));
            pause.setRepeats(false);
            pause.start();
        });
    }

    private void stopPlayback() {
        playToken++;
        if (busy) setBusy(false);
    }

    private void setBusy(boolean b) {
        busy = b;
        panel.setInteractive(!b);
        for (JButton btn : new JButton[] {prevBtn, nextBtn, restartBtn, undoBtn, hintBtn, openBtn, editorBtn}) {
            btn.setEnabled(!b);
        }
        combo.setEnabled(!b);
        solveBtn.setText(b ? "Arrêter" : "Résoudre (BFS)");
        if (!b) refreshButtons();
    }

    // ---------- observateur du modèle ----------

    private void refreshButtons() {
        int i = combo.getSelectedIndex();
        prevBtn.setEnabled(i > 0);
        nextBtn.setEnabled(i >= 0 && i < levels.size() - 1);
        undoBtn.setEnabled(model.canUndo());
    }

    @Override
    public void modelChanged() {
        movesLabel.setText("Coups : " + model.getMoves());
        optimalLabel.setText("Optimal : " + (model.getOptimal() >= 0 ? model.getOptimal() : "—"));
        if (!busy) refreshButtons();
        if (model.isSolved()) {
            if (!winShown) {
                winShown = true;
                SwingUtilities.invokeLater(this::showWin);
            }
        } else {
            winShown = false;
        }
    }

    private void showWin() {
        int opt = model.getOptimal();
        String msg = "Niveau résolu en " + model.getMoves() + " coups"
                + (opt >= 0 ? " (optimal : " + opt + ")." : ".");
        if (opt >= 0 && model.getMoves() == opt) msg += "\nParfait, c'est la solution optimale !";
        boolean hasNext = combo.getSelectedIndex() < levels.size() - 1;
        Object[] options = hasNext ? new Object[] {"Niveau suivant", "Rester"} : new Object[] {"OK"};
        int c = JOptionPane.showOptionDialog(this, msg, "Bravo !", JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);
        if (hasNext && c == 0) shiftLevel(1);
    }
}
