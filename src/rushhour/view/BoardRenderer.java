package rushhour.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import rushhour.model.Board;
import rushhour.model.Vehicle;

/** Dessin de la grille et des véhicules (partagé entre le jeu et l'éditeur). */
final class BoardRenderer {

    static final int CELL = 90;
    static final int ORIGIN_X = 30;
    static final int ORIGIN_Y = 30;

    private static final Color FRAME = new Color(0x4A4F58);
    private static final Color EMPTY = new Color(0xC9CCD3);
    private static final Color WINDOW = new Color(0xBFE3F5);
    private static final Color[] PALETTE = {
        new Color(0xFDD835), new Color(0x1E88E5), new Color(0x8E24AA), new Color(0x43A047),
        new Color(0xFB8C00), new Color(0x00ACC1), new Color(0xF06292), new Color(0x8D6E63),
        new Color(0x7CB342), new Color(0x5C6BC0), new Color(0x26A69A), new Color(0xFF7043),
        new Color(0xAB47BC), new Color(0x9E9D24)
    };

    private BoardRenderer() { }

    static int boardPixels() { return CELL * Board.SIZE; }

    static Color colorOf(Vehicle v) {
        if (v.isTarget()) return new Color(0xD32F2F);
        return PALETTE[(v.getId() - 'A') % PALETTE.length];
    }

    /**
     * @param moving    véhicule dessiné à une position fractionnaire (glissement / animation), ou null
     * @param movingPos position (en cases, le long de l'axe) du véhicule 'moving'
     * @param highlight véhicule mis en évidence (indice), ou null
     */
    static void paint(Graphics2D g, Board board, Vehicle moving, double movingPos, Vehicle highlight) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int size = boardPixels();
        int exitRow = exitRow(board);

        // cadre
        g.setColor(FRAME);
        g.fill(new RoundRectangle2D.Double(ORIGIN_X - 12, ORIGIN_Y - 12, size + 24, size + 24, 18, 18));

        // cases
        g.setColor(EMPTY);
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                g.fill(new RoundRectangle2D.Double(ORIGIN_X + c * CELL + 2, ORIGIN_Y + r * CELL + 2, CELL - 4, CELL - 4, 8, 8));
            }
        }

        // sortie : ouverture dans le cadre + flèche verte
        int ex = ORIGIN_X + size;
        int ey = ORIGIN_Y + exitRow * CELL;
        g.setColor(new Color(0xE8EAEE));
        g.fillRect(ex - 6, ey + 2, 24, CELL - 4);
        g.setColor(new Color(0x2E7D32));
        Polygon arrow = new Polygon(
            new int[] {ex + 2, ex + 2, ex + 30},
            new int[] {ey + CELL / 2 - 20, ey + CELL / 2 + 20, ey + CELL / 2}, 3);
        g.fillPolygon(arrow);

        // véhicules
        for (Vehicle v : board.getVehicles()) {
            double pos = v == moving ? movingPos : v.getAxisPos();
            paintVehicle(g, v, pos, v == highlight);
        }
    }

    private static int exitRow(Board board) {
        Vehicle t = board.getTarget();
        return t != null ? t.getRow() : Board.EXIT_ROW;
    }

    private static void paintVehicle(Graphics2D g, Vehicle v, double pos, boolean highlight) {
        double x, y, w, h;
        int len = v.getLength();
        if (v.isHorizontal()) {
            x = ORIGIN_X + pos * CELL;
            y = ORIGIN_Y + v.getRow() * CELL;
            w = len * CELL;
            h = CELL;
        } else {
            x = ORIGIN_X + v.getCol() * CELL;
            y = ORIGIN_Y + pos * CELL;
            w = CELL;
            h = len * CELL;
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(x + 6, y + 6, w - 12, h - 12, 20, 20);
        g.setColor(colorOf(v));
        g.fill(body);
        g.setColor(colorOf(v).darker());
        g.setStroke(new BasicStroke(2f));
        g.draw(body);

        // pare-brise (côté avant : droite ou bas)
        g.setColor(WINDOW);
        if (v.isHorizontal()) {
            g.fill(new RoundRectangle2D.Double(x + w - 34, y + 20, 14, h - 40, 6, 6));
        } else {
            g.fill(new RoundRectangle2D.Double(x + 20, y + h - 34, w - 40, 14, 6, 6));
        }

        // camion : trait de séparation cabine / remorque
        if (len == 3) {
            g.setColor(colorOf(v).darker());
            if (v.isHorizontal()) g.drawLine((int) (x + w - 44), (int) (y + 12), (int) (x + w - 44), (int) (y + h - 12));
            else g.drawLine((int) (x + 12), (int) (y + h - 44), (int) (x + w - 12), (int) (y + h - 44));
        }

        if (highlight) {
            g.setColor(new Color(0xFFC107));
            g.setStroke(new BasicStroke(5f));
            g.draw(new RoundRectangle2D.Double(x + 3, y + 3, w - 6, h - 6, 22, 22));
        }
        g.setStroke(new BasicStroke(1f));
    }
}
