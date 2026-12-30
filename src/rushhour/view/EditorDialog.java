package rushhour.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

import rushhour.io.LevelLoader;
import rushhour.model.Board;
import rushhour.model.Level;
import rushhour.model.Orientation;
import rushhour.model.Vehicle;
import rushhour.solver.Solver;

/**
 * Éditeur de niveaux : clic gauche = poser un véhicule (la case cliquée est son
 * extrémité haut / gauche), clic droit = supprimer. Le niveau est vérifié par le solveur BFS.
 */
public class EditorDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final Board board = new Board();
    private final JRadioButton redBtn = new JRadioButton("Voiture rouge", true);
    private final JRadioButton carBtn = new JRadioButton("Voiture (2 cases)");
    private final JRadioButton truckBtn = new JRadioButton("Camion (3 cases)");
    private final JRadioButton horizBtn = new JRadioButton("Horizontal", true);
    private final JRadioButton vertBtn = new JRadioButton("Vertical");
    private final JTextField nameField = new JTextField("Mon niveau");
    private final JLabel status = new JLabel(" ");
    private final Path levelsDir;
    private Level result;

    public EditorDialog(JFrame owner, Path levelsDir) {
        super(owner, "Éditeur de niveaux", true);
        this.levelsDir = levelsDir;

        JPanel canvas = new JPanel() {
            private static final long serialVersionUID = 1L;
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                BoardRenderer.paint((Graphics2D) g, board, null, 0, null);
            }
        };
        int w = BoardRenderer.ORIGIN_X * 2 + BoardRenderer.boardPixels() + 50;
        int h = BoardRenderer.ORIGIN_Y * 2 + BoardRenderer.boardPixels();
        canvas.setPreferredSize(new Dimension(w, h));
        canvas.setBackground(new Color(0xF4F5F8));
        canvas.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int c = (e.getX() - BoardRenderer.ORIGIN_X) / BoardRenderer.CELL;
                int r = (e.getY() - BoardRenderer.ORIGIN_Y) / BoardRenderer.CELL;
                if (e.getX() < BoardRenderer.ORIGIN_X || e.getY() < BoardRenderer.ORIGIN_Y
                        || r < 0 || c < 0 || r >= Board.SIZE || c >= Board.SIZE) return;
                if (SwingUtilities.isRightMouseButton(e)) {
                    Vehicle v = board.getVehicleAt(r, c);
                    if (v != null) board.removeVehicle(v);
                } else {
                    place(r, c);
                }
                status.setText(" ");
                canvas.repaint();
            }
        });

        ButtonGroup kind = new ButtonGroup();
        kind.add(redBtn); kind.add(carBtn); kind.add(truckBtn);
        ButtonGroup orient = new ButtonGroup();
        orient.add(horizBtn); orient.add(vertBtn);
        redBtn.addActionListener(e -> { horizBtn.setSelected(true); vertBtn.setEnabled(false); horizBtn.setEnabled(false); });
        carBtn.addActionListener(e -> { vertBtn.setEnabled(true); horizBtn.setEnabled(true); });
        truckBtn.addActionListener(e -> { vertBtn.setEnabled(true); horizBtn.setEnabled(true); });
        vertBtn.setEnabled(false);
        horizBtn.setEnabled(false);

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 16));
        side.add(title("Outil"));
        side.add(redBtn); side.add(carBtn); side.add(truckBtn);
        side.add(Box.createVerticalStrut(10));
        side.add(title("Orientation"));
        side.add(horizBtn); side.add(vertBtn);
        side.add(Box.createVerticalStrut(10));
        side.add(title("Nom du niveau"));
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        side.add(nameField);
        side.add(Box.createVerticalStrut(10));
        JLabel help = new JLabel("<html><i>Clic gauche : poser<br>Clic droit : supprimer</i></html>");
        side.add(help);
        side.add(Box.createVerticalStrut(10));
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        side.add(status);
        side.add(Box.createVerticalGlue());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton clear = new JButton("Vider");
        JButton check = new JButton("Vérifier (BFS)");
        JButton save = new JButton("Enregistrer...");
        JButton play = new JButton("Jouer ce niveau");
        JButton close = new JButton("Fermer");
        clear.addActionListener(e -> { board.clear(); status.setText(" "); canvas.repaint(); });
        check.addActionListener(e -> check());
        save.addActionListener(e -> save());
        play.addActionListener(e -> play());
        close.addActionListener(e -> dispose());
        buttons.add(clear); buttons.add(check); buttons.add(save); buttons.add(play); buttons.add(close);

        add(canvas, BorderLayout.CENTER);
        add(side, BorderLayout.EAST);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    private static JLabel title(String t) {
        JLabel l = new JLabel(t);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 14f));
        return l;
    }

    private void place(int r, int c) {
        Vehicle old = null;
        Vehicle v;
        if (redBtn.isSelected()) {
            old = board.getTarget();
            if (old != null) board.removeVehicle(old);
            v = Vehicle.create(Vehicle.TARGET_ID, 2, Orientation.HORIZONTAL, Board.EXIT_ROW, c);
        } else {
            char id = board.nextFreeId();
            if (id == 0) { Toolkit.getDefaultToolkit().beep(); return; }
            int len = truckBtn.isSelected() ? 3 : 2;
            Orientation o = vertBtn.isSelected() ? Orientation.VERTICAL : Orientation.HORIZONTAL;
            v = Vehicle.create(id, len, o, r, c);
        }
        if (!board.addVehicle(v)) {
            if (old != null) board.addVehicle(old);
            Toolkit.getDefaultToolkit().beep();
        }
    }

    /** Vérifie le niveau avec le solveur. Retourne le nombre de coups optimal, ou -1 (message affiché). */
    private int validateLevel() {
        if (board.getTarget() == null) {
            status.setText("Placez la voiture rouge.");
            return -1;
        }
        if (board.isSolved()) {
            status.setText("Déjà résolu : reculez la voiture rouge.");
            return -1;
        }
        Solver.Result r = Solver.solve(board);
        if (!r.isSolved()) {
            status.setText("Aucune solution !");
            return -1;
        }
        return r.getMoves().size();
    }

    private void check() {
        int n = validateLevel();
        if (n >= 0) status.setText("<html>Solvable en " + n + " coups<br>(optimal)</html>");
    }

    private void save() {
        int n = validateLevel();
        if (n < 0) {
            JOptionPane.showMessageDialog(this, "Le niveau n'est pas valide :\n" + status.getText().replaceAll("<[^>]*>", " "),
                    "Enregistrement impossible", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser(levelsDir.toFile());
        fc.setFileFilter(new FileNameExtensionFilter("Niveaux (*.txt)", "txt"));
        fc.setSelectedFile(new File(levelsDir.toFile(), "niveau_perso.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".txt")) f = new File(f.getParentFile(), f.getName() + ".txt");
        try {
            LevelLoader.save(board, nameField.getText().trim().isEmpty() ? "Mon niveau" : nameField.getText().trim(), f.toPath());
            status.setText("<html>Enregistré (optimal : " + n + ")</html>");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur d'écriture", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void play() {
        if (validateLevel() < 0) return;
        String name = nameField.getText().trim().isEmpty() ? "Mon niveau" : nameField.getText().trim();
        result = new Level(name, board.copy());
        dispose();
    }

    /** Niveau à jouer si l'utilisateur a cliqué sur "Jouer ce niveau", sinon null. */
    public Level getResult() { return result; }
}
