package exercice2;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;

import org.locationtech.jts.geom.*;
import org.locationtech.jts.io.WKTReader;

public class FenetrePrincipale extends JFrame {
	private static final long serialVersionUID = 1L;
	private JTextField fileField;
    private LanceurWKT canvas;
    private GestionGeometries geomManager = new GestionGeometries();

    public FenetrePrincipale() {
        super("Boîte à outils JTS");

        // -------- ZONE HAUTE --------
        JButton loadBtn = new JButton("Charger WKT");
        JButton bufferBtn = new JButton("Buffer");
        JButton areaBtn = new JButton("Aire");
        JButton interBtn = new JButton("Intersection?");
        JButton unionBtn = new JButton("Union");

        fileField = new JTextField(25);

        // 1ère ligne : chargement fichier
        JPanel ligne1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ligne1.add(new JLabel("Fichier WKT:"));
        ligne1.add(fileField);
        ligne1.add(loadBtn);

        // 2ème ligne : outils JTS
        JPanel ligne2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ligne2.add(new JLabel("Outils JTS:"));
        ligne2.add(bufferBtn);
        ligne2.add(areaBtn);
        ligne2.add(interBtn);
        ligne2.add(unionBtn);

        // Panel principal pour la zone haute, vertical
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(ligne1);
        top.add(ligne2);

        // -------- CENTRE --------
        canvas = new LanceurWKT(geomManager);

        // -------- BAS --------
        JButton clearBtn = new JButton("Effacer Tout");
        JPanel bottom = new JPanel();
        bottom.add(clearBtn);

        // Ajouter les panneaux à la fenêtre
        add(top, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        // -------- ACTIONS --------
        loadBtn.addActionListener(e -> chargerWKT());
        bufferBtn.addActionListener(e -> doBuffer());
        areaBtn.addActionListener(e -> doAire());
        interBtn.addActionListener(e -> doIntersection());
        unionBtn.addActionListener(e -> doUnion());
        clearBtn.addActionListener(e -> { geomManager.clear(); canvas.resetInitialGeomCount(); canvas.repaint(); });

        setSize(800,600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setVisible(true);
    }

    // Ouvre un sélecteur de fichier dans le dossier WKT
    private void chargerWKT() {
        JFileChooser fc = new JFileChooser(new File("wkt"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                // Lit le fichier choisi et affiche son nom dans le champ texte
                File f = fc.getSelectedFile();
                fileField.setText(f.getName());
                String wkt = Files.readString(f.toPath());
                Geometry g = new WKTReader().read(wkt);

                // Ajoute la géométrie à la zone de dessin
                canvas.addInitialGeometry(g);
                canvas.updateEnvelope();
                canvas.repaint();

            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Erreur lecture fichier");
            }
        }
    }

    // Demande une distance à l'utilisateur
    private void doBuffer() {
        String d = JOptionPane.showInputDialog(this,"Distance [1-25]:");
        if(d == null) return;

        try {
        	
            // Vérifie la validité de la distance
            double dist = Double.parseDouble(d);
            if(dist < 1 || dist > 25) {
                JOptionPane.showMessageDialog(this,"Distance invalide");
                return;
            }

            // Calcule un buffer pour chaque géométrie
            ArrayList<Geometry> copy = new ArrayList<>(geomManager.getAll());
            for(Geometry g : copy) canvas.addToolGeometry(g.buffer(dist)); 

            canvas.repaint();
        } catch(Exception ex) {
            JOptionPane.showMessageDialog(this,"Valeur invalide");
        }
    }

    private void doAire() {
        // Vérifie qu'une seule géométrie est présente
        if(geomManager.size() != 1) {
            JOptionPane.showMessageDialog(this,"Une seule géométrie requise");
            return;
        }

        // Calcule l'enveloppe et son aire
        Geometry g = geomManager.get(0);
        Geometry env = g.getEnvelope();

        canvas.addToolGeometry(env);
        JOptionPane.showMessageDialog(this,"Aire = " + env.getArea());
        canvas.repaint();
    }

    private void doIntersection() {
        // Vérifie que deux géométries sont disponibles
        if(geomManager.size() != 2) {
            JOptionPane.showMessageDialog(this,"Besoin exactement de 2 géométries");
            return;
        }

        Geometry g1 = geomManager.get(0);
        Geometry g2 = geomManager.get(1);
        Geometry inter = g1.intersection(g2);

        // Pas d'intersection
        if(inter.isEmpty()) {
            JOptionPane.showMessageDialog(this,"Aucune intersection");
        } else {
            // Conversion en ellipse si intersection ponctuelle
            double scale = canvas.getCurrentScale(); 
            double radiusPixels = 8.0;
            double radiusCoords = radiusPixels / scale;

            Geometry interEllipse = inter.buffer(radiusCoords);
            canvas.addToolGeometry(interEllipse);
            canvas.repaint();
            JOptionPane.showMessageDialog(this,"Intersection détectée !");
        }
    }


    private void doUnion() {
        // Vérifie que deux géométries sont présentes
        if (geomManager.size() != 2) {
            JOptionPane.showMessageDialog(this, "Besoin exactement de 2 géométries");
            return;
        }

        Geometry g1 = geomManager.get(0);
        Geometry g2 = geomManager.get(1);

        // Vérifie si les géométries se touchent ou se chevauchent
        if (!g1.touches(g2) && !g1.intersects(g2)) {
            JOptionPane.showMessageDialog(this, "Les géométries ne se touchent pas, union impossible !");
            return;
        }

        // Ajoute la géométrie union
        Geometry unionGeom = g1.union(g2);
        canvas.addToolGeometry(unionGeom);
        canvas.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FenetrePrincipale frame = new FenetrePrincipale();
            frame.setLocationRelativeTo(null);
        });
    }
}
