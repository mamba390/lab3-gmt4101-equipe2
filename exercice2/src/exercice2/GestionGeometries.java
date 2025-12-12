package exercice2;

import java.util.ArrayList;
import org.locationtech.jts.geom.Geometry;

/**
 * Classe utilitaire de gestion de collection de géométries JTS.
 * Permet d'ajouter, récupérer, lister et effacer facilement les géométries
 * utilisées par l'application.
 */
public class GestionGeometries {
    private ArrayList<Geometry> geomList = new ArrayList<>();
    public void add(Geometry g){ geomList.add(g); }
    public int size(){ return geomList.size(); }
    public Geometry get(int i){ return geomList.get(i); }
    public ArrayList<Geometry> getAll(){ return geomList; }
    public void clear(){ geomList.clear(); }
}