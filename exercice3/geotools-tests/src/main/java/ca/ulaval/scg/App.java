package ca.ulaval.scg;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;

import org.geotools.api.data.DataStore;
import org.geotools.api.data.DataStoreFinder;
import org.geotools.api.data.Query;
import org.geotools.api.data.SimpleFeatureSource;
import org.geotools.api.data.SimpleFeatureStore;
import org.geotools.api.data.Transaction;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.filter.Filter;
import org.geotools.api.filter.FilterFactory;
import org.geotools.api.style.ChannelSelection;
import org.geotools.api.style.ContrastEnhancement;
import org.geotools.api.style.ContrastMethod;
import org.geotools.api.style.FeatureTypeStyle;
import org.geotools.api.style.Graphic;
import org.geotools.api.style.Mark;
import org.geotools.api.style.PointSymbolizer;
import org.geotools.api.style.RasterSymbolizer;
import org.geotools.api.style.SelectedChannelType;
import org.geotools.api.style.Style;
import org.geotools.api.style.StyleFactory;
import org.geotools.coverage.GridSampleDimension;
import org.geotools.coverage.grid.GridCoverage2D;
import org.geotools.coverage.grid.io.AbstractGridFormat;
import org.geotools.coverage.grid.io.GridCoverage2DReader;
import org.geotools.coverage.grid.io.GridFormatFinder;
import org.geotools.data.DefaultTransaction;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.data.simple.SimpleFeatureCollection;
import org.geotools.data.util.NullProgressListener;
import org.geotools.factory.CommonFactoryFinder;
import org.geotools.feature.visitor.MaxVisitor;
import org.geotools.feature.visitor.MinVisitor;
import org.geotools.filter.text.cql2.CQL;
import org.geotools.filter.text.cql2.CQLException;
import org.geotools.map.FeatureLayer;
import org.geotools.map.GridReaderLayer;
import org.geotools.map.Layer;
import org.geotools.map.MapContent;
import org.geotools.styling.SLD;
import org.geotools.styling.StyleBuilder;
import org.geotools.styling.StyleFactoryImpl;
import org.geotools.swing.JMapFrame;
import org.geotools.swing.data.JFileDataStoreChooser;
import org.geotools.swing.table.FeatureCollectionTableModel;
import org.geotools.util.factory.Hints;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.HttpURLConnection;
import javax.swing.JTextPane;
import org.geotools.swing.event.MapMouseAdapter;
import org.geotools.swing.event.MapMouseEvent;

public class App extends JMapFrame {

    private MapContent map;
    private DataStore store;
    private GridCoverage2DReader reader;
    private Layer shpLayer;
    private JTable table;
    private String query = "include"; // include selects everything in the QueryWindow!;
    private MapMouseAdapter weatherListener; // Ajouter cette ligne

    public static void main(String[] args) throws Exception {
        JMapFrame frame = new App();
        frame.setSize(1024, 768);
        frame.setVisible(true);
    }

    public App() throws Exception {
        super();

        File file = new File("/Users/mbaye/Desktop/data/ne_10m_populated_places/ne_10m_populated_places.shp");

        Map params = new HashMap();
        params.put( "url", file.toURI().toURL() );
        //params.put( "charset", "ISO-8859-1" );
        params.put( "charset", "UTF-8" );

        // Read and add the shapefile data source
        store = DataStoreFinder.getDataStore(params);
        SimpleFeatureSource featureSource = store.getFeatureSource(store.getTypeNames()[0]);

        // Read and add the raster context
        File rasterFile = new File("/Users/mbaye/Desktop/data/HYP_50M_SR_W/HYP_50M_SR_W.tif");
        AbstractGridFormat format = GridFormatFinder.findFormat(rasterFile);

        Hints hints = new Hints();
        hints = new Hints(Hints.FORCE_LONGITUDE_FIRST_AXIS_ORDER, Boolean.TRUE);
        reader = format.getReader(rasterFile, hints);

        // Create a map content and add our shapefile and raster image to it
        map = new MapContent();
        map.setTitle("Quickstart");

        Style rasterStyle = createRGBStyle();
        Layer rasterLayer = new GridReaderLayer(reader, rasterStyle);
        map.addLayer(rasterLayer);

        Style style = SLD.createPointStyle("Square", Color.RED, Color.RED, 1, 5);
        shpLayer = new FeatureLayer(featureSource, style);
        map.addLayer(shpLayer);

        // Create the Map Frame and set properties and dimensions
        setMapContent(map);
        enableToolBar(true);
        enableStatusBar(true);

        // Add the Query button and its listener
        JToolBar toolBar = getToolBar();
        JButton btnQuery = new JButton("Query");
        btnQuery.setFont(new Font("Arial", Font.PLAIN, 20));
        toolBar.addSeparator();
        toolBar.add(btnQuery);

        btnQuery.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                try {
                    showQueryWindow();
                } catch (CQLException e1) {
                    e1.printStackTrace();
                } catch (IOException e1) {
                    e1.printStackTrace();
                }
            }
        });

        // Add the Export button and its listener
        JButton btnExport = new JButton("Export");
        btnExport.setFont(new Font("Arial", Font.PLAIN, 20));
        toolBar.addSeparator();
        toolBar.add(btnExport);

        btnExport.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                String newPath = "/Users/mbaye/Desktop/data/pop_selection.shp";
                JFileDataStoreChooser chooser = new JFileDataStoreChooser("shp");
                chooser.setDialogTitle("Save shapefile");
                chooser.setSelectedFile(new File(newPath));

                File newFile;

                int returnVal = chooser.showSaveDialog(null);
                if (returnVal == JFileDataStoreChooser.APPROVE_OPTION) {
                    newFile = chooser.getSelectedFile();

                    try {
                        String typeName = store.getTypeNames()[0];
                        SimpleFeatureSource source = store.getFeatureSource(typeName);

                        ShapefileDataStoreFactory dataStoreFactory = new ShapefileDataStoreFactory();

                        Map params = new HashMap();
                        params.put("url", newFile.toURI().toURL());
                        params.put("create spatial index", Boolean.TRUE);

                        ShapefileDataStore newDataStore = 
                                (ShapefileDataStore) dataStoreFactory.createNewDataStore(params);                   
                        newDataStore.createSchema(source.getFeatures().getSchema());

                        Transaction transaction = new DefaultTransaction("create");

                        typeName = newDataStore.getTypeNames()[0];
                        SimpleFeatureSource featureSource = newDataStore.getFeatureSource(typeName);
                        SimpleFeatureType SHAPE_TYPE = featureSource.getSchema();

                        if (featureSource instanceof SimpleFeatureStore) {
                            SimpleFeatureStore featureStore = (SimpleFeatureStore) featureSource;

                            try {
                                Filter filter = CQL.toFilter(query);
                                SimpleFeatureCollection collection = source.getFeatures(filter);
                                featureStore.setTransaction(transaction);
                                featureStore.addFeatures(collection);
                                transaction.commit();
                            } catch (Exception problem) {
                                problem.printStackTrace();
                                transaction.rollback();
                            } finally {
                                transaction.close();
                            }
                        } else {
                            System.out.println(typeName + " does not support read/write access");
                        }
                    } catch (IOException e1) {
                        e1.printStackTrace();
                    }

                }
            }
        });

        // Add the Query button and its listener
        JToggleButton btnStyling = new JToggleButton("Thematic");
        btnStyling.setFont(new Font("Arial", Font.PLAIN, 20));
        toolBar.addSeparator();
        toolBar.add(btnStyling);

        btnStyling.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                try {
                    String typeName = store.getTypeNames()[0];
                    SimpleFeatureSource source = store.getFeatureSource(typeName);
                    SimpleFeatureCollection fc = source.getFeatures();

                    AbstractButton abstractButton = (AbstractButton) e.getSource();
                    boolean selected = abstractButton.getModel().isSelected();
                    
                    if (selected) {
                        StyleBuilder builder = new StyleBuilder();
                        Mark mark= builder.createMark("circle", new Color(0x5858d5), new Color(0xccc), 1);

                        Style style = null;
                        StyleFactory factory = new StyleFactoryImpl();
                        style = factory.createStyle();

                        String overlayIndicator = "POP_MAX";

                        MaxVisitor maxVisitor = new MaxVisitor(overlayIndicator);
                        fc.accepts(maxVisitor, new NullProgressListener());

                        MinVisitor minVisitor = new MinVisitor(overlayIndicator);
                        fc.accepts(minVisitor, new NullProgressListener());

                        Comparable maxValue, minValue;

                        maxValue = maxVisitor.getMax();
                        minValue = minVisitor.getMin();

                        final FilterFactory ff = builder.getFilterFactory();

                        double minPxSize = 5.0;
                        double maxPxSize = 100.0;
                        Double maxDblVal = 20.0; 
                        Double minDblVal = 5.0;

                        if (maxValue instanceof Number) {
                            maxDblVal = ((Number) maxValue).doubleValue();
                        }

                        if (minValue instanceof Number) {
                            minDblVal = ((Number) minValue).doubleValue();
                        }

                        Double a,b;

                        a = (minPxSize - maxPxSize) / (minDblVal - maxDblVal);
                        b = maxPxSize - maxDblVal * a ;

                        // y = a * x + b    (y = size in px, x size in the GT store)

                        org.geotools.api.filter.expression.Expression sizeExpression;

                        sizeExpression = ff.add(ff.multiply(ff.literal(a), 
                                ff.property(overlayIndicator)), ff.literal(b));

                        Graphic graphic = builder.createGraphic(null, mark, null);
                        graphic.setSize(sizeExpression);
                        PointSymbolizer sym = builder.createPointSymbolizer(graphic);
                        String geomAtt = fc.getSchema().getGeometryDescriptor().getLocalName();
                        org.geotools.api.filter.expression.Expression geomExp = ff.function(
                                "interiorPoint", ff.property(geomAtt));
                        sym.setGeometry(geomExp);
                        FeatureTypeStyle propStyle = builder.createFeatureTypeStyle(sym);
                        style.featureTypeStyles().add(propStyle);

                        map.removeLayer(shpLayer);
                        shpLayer = new FeatureLayer(source, style);
                        map.addLayer(shpLayer);
                    } else {
                        map.removeLayer(shpLayer);
                        Style style = SLD.createPointStyle("Square", Color.RED, Color.RED, 1, 5);
                        shpLayer = new FeatureLayer(source, style);
                        map.addLayer(shpLayer);

                    }
                } catch (IllegalStateException e1) {
                    e1.printStackTrace();
                } catch (IOException e1) {
                    e1.printStackTrace();
                }
            }
        });
        
        // ajouter le bouton de température et son listener
        JToggleButton btnWeather = new JToggleButton("Weather");
        btnWeather.setFont(new Font("Arial", Font.PLAIN, 20));
        toolBar.addSeparator();
        toolBar.add(btnWeather);

        btnWeather.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                AbstractButton abstractButton = (AbstractButton) e.getSource();
                boolean selected = abstractButton.getModel().isSelected();
                
                if (selected) {
                    // Activer le mode Weather : créer et ajouter le MouseListener
                    weatherListener = new MapMouseAdapter() {
                        @Override
                        public void onMouseClicked(MapMouseEvent ev) {
                            try {
                                // Récupérer les coordonnées du clic directement
                                double lon = ev.getWorldPos().getOrdinate(0);
                                double lat = ev.getWorldPos().getOrdinate(1);
                                
                                // Appeler la servlet
                                String weatherData = getWeatherData(lat, lon);
                                
                                // Afficher le résultat
                                showWeatherWindow(weatherData);
                                
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }
                        }
                    };
                    getMapPane().addMouseListener(weatherListener);
                    
                } else {
                    // Désactiver le mode Weather : retirer le listener
                    if (weatherListener != null) {
                        getMapPane().removeMouseListener(weatherListener);
                        weatherListener = null;
                    }
                }
            }
        });

    }

    private Style createRGBStyle() {
        GridCoverage2D cov = null;
        StyleFactory sf = CommonFactoryFinder.getStyleFactory();
        FilterFactory ff = CommonFactoryFinder.getFilterFactory();

        try {
            cov = reader.read(null);
        } catch (IOException giveUp) {
            throw new RuntimeException(giveUp);
        }
        // We need at least three bands to create an RGB style
        int numBands = cov.getNumSampleDimensions();
        if (numBands < 3) {
            return null;
        }
        // Get the names of the bands
        String[] sampleDimensionNames = new String[numBands];
        for (int i = 0; i < numBands; i++) {
            GridSampleDimension dim = cov.getSampleDimension(i);
            sampleDimensionNames[i] = dim.getDescription().toString();
        }
        final int RED = 0, GREEN = 1, BLUE = 2;
        int[] channelNum = { -1, -1, -1 };
        // We examine the band names looking for "red...", "green...", "blue...".
        // Note that the channel numbers we record are indexed from 1, not 0.
        for (int i = 0; i < numBands; i++) {
            String name = sampleDimensionNames[i].toLowerCase();
            if (name != null) {
                if (name.matches("red.*")) {
                    channelNum[RED] = i + 1;
                } else if (name.matches("green.*")) {
                    channelNum[GREEN] = i + 1;
                } else if (name.matches("blue.*")) {
                    channelNum[BLUE] = i + 1;
                }
            }
        }
        // If we didn't find named bands "red...", "green...", "blue..."
        // we fall back to using the first three bands in order
        if (channelNum[RED] < 0 || channelNum[GREEN] < 0 || channelNum[BLUE] < 0) {
            channelNum[RED] = 1;
            channelNum[GREEN] = 2;
            channelNum[BLUE] = 3;
        }
        // Now we create a RasterSymbolizer using the selected channels
        SelectedChannelType[] sct = new SelectedChannelType[cov.getNumSampleDimensions()];
        ContrastEnhancement ce = sf.contrastEnhancement(ff.literal(1.0), ContrastMethod.NORMALIZE);
        for (int i = 0; i < 3; i++) {
            sct[i] = sf.createSelectedChannelType(String.valueOf(channelNum[i]), ce);
        }
        RasterSymbolizer sym = sf.getDefaultRasterSymbolizer();
        ChannelSelection sel = sf.channelSelection(sct[RED], sct[GREEN], sct[BLUE]);
        sym.setChannelSelection(sel);

        return SLD.wrapSymbolizers(sym);
    }

    private void showQueryWindow() throws CQLException, IOException {
        JFrame queryFrame = new JFrame("Query data");
        queryFrame.getContentPane().setLayout(new BorderLayout());

        final JTextField text = new JTextField(80);
        text.setText(query);
        queryFrame.getContentPane().add(text, BorderLayout.NORTH);

        JButton btn = new JButton("Go!");
        queryFrame.getContentPane().add(btn, BorderLayout.CENTER);

        btn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                try {
                    query = text.getText();
                    Filter filter = CQL.toFilter(query);
                    SimpleFeatureSource source = store.getFeatureSource(store.getTypeNames()[0]);
                    SimpleFeatureCollection features = source.getFeatures(filter);
                    FeatureCollectionTableModel model = new FeatureCollectionTableModel(features);
                    table.setModel(model);
                    ((FeatureLayer)shpLayer).setQuery(new Query("ne_10m_populated_places",filter));
                } catch (IOException e1) {
                    e1.printStackTrace();
                } catch (CQLException e1) {
                    e1.printStackTrace();
                }           
            }
        });

        table = new JTable();
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setModel(new DefaultTableModel(5, 5));
        table.setPreferredScrollableViewportSize(new Dimension(500, 200));

        JScrollPane scrollPane = new JScrollPane(table);
        queryFrame.getContentPane().add(scrollPane, BorderLayout.SOUTH);

        SimpleFeatureSource source = store.getFeatureSource(store.getTypeNames()[0]);

        Filter filter = CQL.toFilter(text.getText());
        SimpleFeatureCollection features = source.getFeatures(filter);
        FeatureCollectionTableModel model = new FeatureCollectionTableModel(features);
        table.setModel(model);

        queryFrame.pack();
        queryFrame.setVisible(true);
    }
    
    
    /**
     * Appelle la servlet pour récupérer les données météo
     */
    private String getWeatherData(double lat, double lon) throws IOException {

        // Construit l’URL avec la latitude et longitude
        String urlString = String.format(
            "http://localhost:8080/meteo/details?lat=%.6f&lon=%.6f",
            lat, lon
        );

        // Ouvre la connexion HTTP
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET"); // Requête GET

        // Lit la réponse envoyée par la servlet
        BufferedReader reader = new BufferedReader(
            new InputStreamReader(conn.getInputStream())
        );

        StringBuilder response = new StringBuilder();
        String line;

        // Accumule les lignes de réponse
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close(); // On ferme le lecteur
        return response.toString(); // On retourne le HTML/JSON
    }

    /**
     * Affiche une fenêtre avec les données météo en HTML
     */
    private void showWeatherWindow(String htmlContent) {

        JFrame weatherFrame = new JFrame("Weather Info"); // Fenêtre
        weatherFrame.setSize(400, 200);

        JTextPane textPane = new JTextPane(); // Zone texte HTML
        textPane.setContentType("text/html");
        textPane.setText(htmlContent);
        textPane.setEditable(false);

        weatherFrame.add(new JScrollPane(textPane)); // Ajout avec scroll
        weatherFrame.setVisible(true); // Affichage
    }


}



