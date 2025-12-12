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
    
    private List<Shape> shapes = new ArrayList<>();
    private double minX, minY, maxX, maxY;
    private boolean hasData = false;

    public void setGeometries(List<String> wkts) {
        shapes.clear();
        
        // Initialisation des bounds
        minX = Double.POSITIVE_INFINITY;
        minY = Double.POSITIVE_INFINITY;
        maxX = Double.NEGATIVE_INFINITY;
        maxY = Double.NEGATIVE_INFINITY;

        try {
            for (String wkt : wkts) {
                PGgeometry pg = new PGgeometry(wkt);
                Object geo = pg.getGeometry();

                if (geo instanceof Polygon) {
                    traiterPolygon((Polygon) geo);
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

        repaint();
    }

    private void traiterPolygon(Polygon poly) {
        if (poly.numRings() == 0) return;
        
        LinearRing ring = poly.getRing(0);
        if (ring.numPoints() < 2) return;

        Path2D path = new Path2D.Double();
        Point p0 = ring.getPoint(0);
        
        updateBounds(p0.x, p0.y);
        path.moveTo(p0.x, p0.y);

        for (int i = 1; i < ring.numPoints(); i++) {
            Point pi = ring.getPoint(i);
            updateBounds(pi.x, pi.y);
            path.lineTo(pi.x, pi.y);
        }
        
        path.closePath();
        shapes.add(path);
    }
    
    private void updateBounds(double x, double y) {
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (!hasData || shapes.isEmpty()) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g;
        
        // Antialiasing
        g2.setRenderingHint(
            java.awt.RenderingHints.KEY_ANTIALIASING,
            java.awt.RenderingHints.VALUE_ANTIALIAS_ON
        );
        
        // Dimensions avec marges
        int marge = 20;
        double w = getWidth() - 2 * marge;
        double h = getHeight() - 2 * marge;

        // Calcul de l'échelle
        double dataWidth = maxX - minX;
        double dataHeight = maxY - minY;
        
        if (dataWidth == 0 || dataHeight == 0) return;
        
        double scaleX = w / dataWidth;
        double scaleY = h / dataHeight;
        double scale = Math.min(scaleX, scaleY) * 0.95;

        // Centrage
        double centreDataX = (minX + maxX) / 2.0;
        double centreDataY = (minY + maxY) / 2.0;
        double centrePanneauX = getWidth() / 2.0;
        double centrePanneauY = getHeight() / 2.0;

        // Transformation
        AffineTransform at = new AffineTransform();
        at.translate(centrePanneauX, centrePanneauY);
        at.scale(scale, -scale);
        at.translate(-centreDataX, -centreDataY);

        // Dessiner
        for (Shape s : shapes) {
            Shape transformed = at.createTransformedShape(s);
            
            // Remplissage
            g2.setColor(new Color(200, 230, 255));
            g2.fill(transformed);
            
            // Contour
            g2.setColor(new Color(0, 0, 180));
            g2.draw(transformed);
        }
    }
}