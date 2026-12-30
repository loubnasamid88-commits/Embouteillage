package rushhour.view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;
import javax.swing.Timer;

import rushhour.model.Board;
import rushhour.model.GameListener;
import rushhour.model.GameModel;
import rushhour.model.Vehicle;

/** Vue de la partie : affiche la grille et gère le glisser-déposer des véhicules. */
public class GamePanel extends JPanel implements GameListener {

    private static final long serialVersionUID = 1L;

    private final GameModel model;

    private Vehicle moving;        // véhicule en cours de glissement ou d'animation
    private double movingPos;      // sa position fractionnaire (en cases)
    private double minPos, maxPos; // bornes du glissement
    private double grabOffset;     // décalage souris / début du véhicule (en pixels)
    private boolean animating;
    private boolean interactive = true;
    private Vehicle highlight;

    public GamePanel(GameModel model) {
        this.model = model;
        model.addListener(this);
        int w = BoardRenderer.ORIGIN_X * 2 + BoardRenderer.boardPixels() + 50;
        int h = BoardRenderer.ORIGIN_Y * 2 + BoardRenderer.boardPixels();
        setPreferredSize(new Dimension(w, h));
        setBackground(new Color(0xF4F5F8));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { onPress(e); }
            @Override public void mouseDragged(MouseEvent e) { onDrag(e); }
            @Override public void mouseReleased(MouseEvent e) { onRelease(); }
            @Override public void mouseMoved(MouseEvent e) { updateCursor(e); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (!interactive) setCursor(Cursor.getDefaultCursor());
    }

    public void setHighlight(Vehicle v) {
        this.highlight = v;
        repaint();
    }

    private Board board() { return model.getBoard(); }

    private Vehicle vehicleAt(MouseEvent e) {
        int c = (e.getX() - BoardRenderer.ORIGIN_X) / BoardRenderer.CELL;
        int r = (e.getY() - BoardRenderer.ORIGIN_Y) / BoardRenderer.CELL;
        if (e.getX() < BoardRenderer.ORIGIN_X || e.getY() < BoardRenderer.ORIGIN_Y) return null;
        if (r < 0 || c < 0 || r >= Board.SIZE || c >= Board.SIZE) return null;
        return board().getVehicleAt(r, c);
    }

    private void updateCursor(MouseEvent e) {
        boolean over = interactive && !animating && vehicleAt(e) != null;
        setCursor(Cursor.getPredefinedCursor(over ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private double axisPixel(Vehicle v, MouseEvent e) {
        return v.isHorizontal() ? e.getX() - BoardRenderer.ORIGIN_X : e.getY() - BoardRenderer.ORIGIN_Y;
    }

    private void onPress(MouseEvent e) {
        if (!interactive || animating || model.isSolved()) return;
        Vehicle v = vehicleAt(e);
        if (v == null) return;
        moving = v;
        movingPos = v.getAxisPos();
        minPos = movingPos - board().maxSlideBackward(v);
        maxPos = movingPos + board().maxSlideForward(v);
        grabOffset = axisPixel(v, e) - movingPos * BoardRenderer.CELL;
        highlight = null;
        repaint();
    }

    private void onDrag(MouseEvent e) {
        if (moving == null || animating) return;
        double p = (axisPixel(moving, e) - grabOffset) / BoardRenderer.CELL;
        movingPos = Math.max(minPos, Math.min(maxPos, p));
        repaint();
    }

    private void onRelease() {
        if (moving == null || animating) return;
        Vehicle v = moving;
        int delta = (int) Math.round(movingPos) - v.getAxisPos();
        moving = null;
        if (delta != 0) {
            model.moveVehicle(v, delta); // le modèle notifie la vue
        }
        repaint();
    }

    /** Anime le glissement d'un véhicule puis exécute 'done' (typiquement : appliquer le coup). */
    public void animateMove(Vehicle v, int delta, Runnable done) {
        animating = true;
        moving = v;
        highlight = null;
        final double from = v.getAxisPos();
        final double to = from + delta;
        final int steps = Math.max(10, Math.abs(delta) * 8);
        final int[] i = {0};
        Timer t = new Timer(14, null);
        t.addActionListener(ev -> {
            i[0]++;
            double f = (double) i[0] / steps;
            f = f * f * (3 - 2 * f); // adoucissement
            movingPos = from + (to - from) * f;
            repaint();
            if (i[0] >= steps) {
                t.stop();
                animating = false;
                moving = null;
                done.run();
                repaint();
            }
        });
        t.start();
    }

    @Override
    public void modelChanged() {
        moving = null;
        highlight = null;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        BoardRenderer.paint(g, board(), moving, movingPos, highlight);
    }
}
