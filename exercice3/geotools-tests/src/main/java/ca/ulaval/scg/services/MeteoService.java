package exercice1;

import javax.swing.*;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

import org.postgis.PGgeometry;
import org.postgis.Point;
import org.postgis.Polygon;
import org.postgis.MultiPolygon;
import org.postgis.LinearRing;

public class DessinCarte extends JPanel {
    
    private static final long serialVersionUID = 1L;

    // Liste des formes géométriques converties en Shape Java
    private List<Shape> shapes = new ArrayList<>();

    // Bornes min/max du nuage de points pour calculer l’emprise
    private double minX, minY, maxX, maxY;

    // Indique si des données ont été chargées
    private boolean hasData = false;

    /**
     * Charge une liste de géométries WKT, les convertit en Shape,
     * calcule les bornes, puis déclenche un repaint().
     */
    public void setGeometries(List<String> wkts) {
        shapes.clear();

        // Reset des bornes
        minX = Double.POSITIVE_INFINITY;
        minY = Double.POSITIVE_INFINITY;
        maxX = Double.NEGATIVE_INFINITY;
        maxY = Double.NEGATIVE_INFINITY;

        try {
            for (String wkt : wkts) {

                // Convertit le WKT en objet PostGIS
                PGgeometry pg = new PGgeometry(wkt);
                Object geo = pg.getGeometry();

                // Cas simple : un seul polygone
                if (geo instanceof Polygon) {
                    traiterPolygon((Polygon) geo);

                // Cas multipolygone : on traite chaque polygone
                } else if (geo instanceof MultiPolygon) {
                    MultiPolygon mp = (MultiPolygon) geo;
                    for (int i = 0; i < mp.numPolygons(); i++) {
                        traiterPolygon(mp.getPolygon(i));
                    }
                }
            }

            hasData = !shapes.isEmpty();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Erreur lors du chargement des géométries: " + e.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
        }

        repaint();  // redessine la carte
    }

    /**
     * Convertit un Polygon PostGIS en Path2D Java
     * et met à jour les bornes min/max.
     */
    private void traiterPolygon(Polygon poly) {

        if (poly.numRings() == 0) return;  // aucun contour

        LinearRing ring = poly.getRing(0); // on prend uniquement l’enveloppe externe
        if (ring.numPoints() < 2) return;

        Path2D path = new Path2D.Double();

        // Premier point
        Point p0 = ring.getPoint(0);
        updateBounds(p0.x, p0.y);
        path.moveTo(p0.x, p0.y);

        // Points suivants
        for (int i = 1; i < ring.numPoints(); i++) {
            Point pi = ring.getPoint(i);
            updateBounds(pi.x, pi.y);
            path.lineTo(pi.x, pi.y);
        }

        path.closePath();
        shapes.add(path);
    }

    // Met à jour l'emprise globale
    private void updateBounds(double x, double y) {
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
    }

    /**
     * Dessine toutes les formes converties, en appliquant une transformation
     * affine pour adapter l’échelle et centrer la carte.
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (!hasData || shapes.isEmpty()) return;

        Graphics2D g2 = (Graphics2D) g;

        // Rend le dessin plus lisse
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

        int marge = 20;
        double w = getWidth() - 2 * marge;
        double h = getHeight() - 2 * marge;

        // Dimensions réelles des données
        double dataWidth = maxX - minX;
        double dataHeight = maxY - minY;

        if (dataWidth == 0 || dataHeight == 0) return;

        // Échelle uniforme
        double scaleX = w / dataWidth;
        double scaleY = h / dataHeight;
        double scale = Math.min(scaleX, scaleY) * 0.95;

        // Calcul des centres
        double centreDataX   = (minX + maxX) / 2.0;
        double centreDataY   = (minY + maxY) / 2.0;
        double centrePanelX  = getWidth() / 2.0;
        double centrePanelY  = getHeight() / 2.0;

        // Transformation : recentrer + mise à l’échelle + inversion Y
        AffineTransform at = new AffineTransform();
        at.translate(centrePanelX, centrePanelY);
        at.scale(scale, -scale);
        at.translate(-centreDataX, -centreDataY);

        // Dessin final
        for (Shape s : shapes) {
            Shape transformed = at.createTransformedShape(s);

            g2.setColor(new Color(200, 230, 255)); // remplissage
            g2.fill(transformed);

            g2.setColor(new Color(0, 0, 180)); // contour
            g2.draw(transformed);
        }
    }
}
