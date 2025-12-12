package exercice2;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Color;
import javax.swing.JPanel;
import org.locationtech.jts.geom.*;
import java.util.ArrayList;

public class LanceurWKT extends JPanel {

	private static final long serialVersionUID = 1L;
	private GestionGeometries gm;
    private Envelope baseEnvelope = new Envelope();

    // Compteur des géométries initiales chargées depuis fichier
    private int initialGeomCount = 0;

    public LanceurWKT(GestionGeometries gm){
        this.gm = gm;
    }

    //Met à jours l'envelope 
    public void updateEnvelope() {
        baseEnvelope = new Envelope();
        for (Geometry g : gm.getAll()) {
            baseEnvelope.expandToInclude(g.getEnvelopeInternal());
        }
    }

    //Pour le bouton clear
    public void resetInitialGeomCount() {
        initialGeomCount = 0;
    }
    
    private double currentScale = 1.0;

    public double getCurrentScale() {
        return currentScale;
    }
    
    @Override
    public void paintComponent(Graphics g){
        super.paintComponent(g);
        if(baseEnvelope.isNull()) return;

        Graphics2D g2 = (Graphics2D) g;

        int marge = 20;

        // ----- Calcul de l'enveloppe temporaire pour affichage -----
        Envelope displayEnvelope = new Envelope(baseEnvelope);

        // Ajouter toutes les géométries créées par les outils (après initialGeomCount)
        ArrayList<Geometry> allGeoms = gm.getAll();
        for(int i = initialGeomCount; i < allGeoms.size(); i++){
            displayEnvelope.expandToInclude(allGeoms.get(i).getEnvelopeInternal());
        }

        // ----- Calcul de l'échelle -----
        double scaleX = (getWidth() - 2*marge)/displayEnvelope.getWidth();
        double scaleY = (getHeight() - 2*marge)/displayEnvelope.getHeight();
        currentScale = Math.min(scaleX, scaleY);

        double offsetX = marge + (getWidth() - 2*marge - displayEnvelope.getWidth()*currentScale)/2.0;
        double offsetY = marge + (getHeight() - 2*marge - displayEnvelope.getHeight()*currentScale)/2.0;

        // ----- Dessin des géométries -----
        for(Geometry geom : gm.getAll()) {
            boolean isToolGeom = toolGeometries.contains(geom);
            drawGeom(g2, geom, currentScale, offsetX, offsetY, isToolGeom, displayEnvelope);
        }
    }

    // Dans LanceurWKT
    private ArrayList<Geometry> toolGeometries = new ArrayList<>();

    public void addToolGeometry(Geometry g) {
        gm.add(g);
        toolGeometries.add(g);
    }

    // Dessine une géométrie en fonction de son type (Point, LineString, Polygon)
    private void drawGeom(Graphics2D g2, Geometry geom, double scale, double offsetX, double offsetY, boolean isToolGeom, Envelope env){
        g2.setColor(isToolGeom ? Color.RED : Color.BLACK);

        if(geom instanceof Point){
            Point p = (Point)geom;
            int x = (int)((p.getX() - env.getMinX())*scale + offsetX);
            int y = (int)((env.getMaxY() - p.getY())*scale + offsetY);
            g2.fillOval(x-4, y-4, 8, 8);
        } else if(geom instanceof LineString) {
            drawLine(g2, (LineString)geom, scale, offsetX, offsetY, env);
        } else if(geom instanceof Polygon) {
            drawLine(g2, (LineString)((Polygon)geom).getExteriorRing(), scale, offsetX, offsetY, env);
        }
    }

    // Dessine une ligne (LineString) en convertissant les coordonnées vers le JPanel
    private void drawLine(Graphics2D g2, LineString ls, double scale, double offsetX, double offsetY, Envelope env){
        Coordinate[] c = ls.getCoordinates();
        for(int i=0; i<c.length-1; i++){
            int x1 = (int)((c[i].x - env.getMinX())*scale + offsetX);
            int y1 = (int)((env.getMaxY() - c[i].y)*scale + offsetY);
            int x2 = (int)((c[i+1].x - env.getMinX())*scale + offsetX);
            int y2 = (int)((env.getMaxY() - c[i+1].y)*scale + offsetY);
            g2.drawLine(x1, y1, x2, y2);
        }
    }

    // Ajoute une géométrie initiale (ou un MultiPolygon) et met à jour l'enveloppe
    public void addInitialGeometry(Geometry g) {
        if (g instanceof Polygon) {
            gm.add(g);
            baseEnvelope.expandToInclude(g.getEnvelopeInternal());
            initialGeomCount++;
        } else if (g instanceof MultiPolygon) {
            MultiPolygon mp = (MultiPolygon) g;
            for (int i = 0; i < mp.getNumGeometries(); i++) {
                Geometry poly = mp.getGeometryN(i);
                gm.add(poly);
                baseEnvelope.expandToInclude(poly.getEnvelopeInternal());
                initialGeomCount++;
            }
        } else {
            gm.add(g);
            baseEnvelope.expandToInclude(g.getEnvelopeInternal());
            initialGeomCount++;
        }
    }
}
