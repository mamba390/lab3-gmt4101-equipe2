package exercice1;

import javax.swing.*;
import java.awt.Color;
import java.util.*;

public class FenetrePrincipale extends JFrame {

    private static final long serialVersionUID = 1L;

    public FenetrePrincipale() {
        setTitle("Visualisation de la BD GeoFla");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Panneau de dessin
        DessinCarte panneauCarte = new DessinCarte();
        panneauCarte.setBorder(BorderFactory.createTitledBorder("Carte des départements"));
        panneauCarte.setBackground(Color.WHITE);

        // Chargement BD avec gestion d'erreur
        List<Map<String, Object>> donnees = chargerDonnees();
        
        if (donnees.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Aucune donnée n'a pu être chargée depuis la base de données",
                "Avertissement",
                JOptionPane.WARNING_MESSAGE);
        }

        // Liste des WKT
        List<String> listeWKT = new ArrayList<>();
        for (Map<String, Object> ligne : donnees) {
            Object wkt = ligne.get("wkt");
            if (wkt != null) {
                listeWKT.add(wkt.toString());
            }
        }

        panneauCarte.setGeometries(listeWKT);

        // Tableau attributaire
        if (!donnees.isEmpty()) {
            String[] nomsColonnes = donnees.get(0).keySet().toArray(new String[0]);
            Object[][] tableauValeurs = new Object[donnees.size()][nomsColonnes.length];

            for (int i = 0; i < donnees.size(); i++) {
                for (int j = 0; j < nomsColonnes.length; j++) {
                    tableauValeurs[i][j] = donnees.get(i).get(nomsColonnes[j]);
                }
            }

            JTable tableau = new JTable(tableauValeurs, nomsColonnes);
            tableau.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            JScrollPane scrollTableau = new JScrollPane(tableau);
            scrollTableau.setBorder(BorderFactory.createTitledBorder("Attributs"));

            // Division verticale
            JSplitPane separateur = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                                                   panneauCarte, scrollTableau);
            separateur.setDividerLocation(400);
            separateur.setResizeWeight(0.6); // 60% pour la carte

            add(separateur);
        } else {
            add(panneauCarte);
        }
    }

    private List<Map<String, Object>> chargerDonnees() {
        try {
            return DepartementDAO.getDepartements();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Erreur de connexion à la base de données:\n" + e.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
            return Collections.emptyList();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FenetrePrincipale frame = new FenetrePrincipale();
            frame.setLocationRelativeTo(null); // Centrer la fenêtre
            frame.setVisible(true);
        });
    }
}