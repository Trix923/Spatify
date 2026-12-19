package musique.gui;

import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

import musique.Main;
import musique.service.CatalogueChansons;
import musique.service.Plateforme;
import musique.service.Sauvegarde;

/**
 * Point d'entrée de la version graphique de Spatify.
 * Usage : <code>java -cp spatify.jar musique.gui.SpatifyGui [chemin du CSV]</code>.
 * Si le fichier n'est pas trouvé, l'application propose de le choisir.
 */
public final class SpatifyGui {

    private SpatifyGui() {
        // classe de lancement : pas d'instance
    }

    /**
     * Lance l'interface graphique.
     * @param args éventuellement le chemin du fichier CSV à charger
     */
    public static void main(String[] args) {
        Path fichier = Path.of(args.length > 0 ? args[0] : Main.FICHIER_PAR_DEFAUT);
        // Swing n'est pas « thread-safe » : on construit l'interface dans son propre fil (EDT)
        SwingUtilities.invokeLater(() -> demarrer(fichier));
    }

    private static void demarrer(Path fichier) {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            UIManager.put("nimbusFocus", Theme.ACCENT);
            UIManager.put("nimbusSelectionBackground", Theme.ACCENT);
            UIManager.put("control", Theme.FOND);
        } catch (Exception e) {
            // apparence par défaut si Nimbus est indisponible : sans gravité
        }
        if (!Files.exists(fichier)) {
            fichier = choisirFichier(fichier);
            if (fichier == null) {
                System.exit(0);
            }
        }
        charger(fichier);
    }

    /** Demande à l'utilisateur où se trouve le fichier CSV. */
    private static Path choisirFichier(Path absent) {
        JOptionPane.showMessageDialog(null,
            "Fichier introuvable :\n" + absent.toAbsolutePath()
            + "\n\nIndiquez où se trouve le fichier de chansons (CSV).",
            "Spatify", JOptionPane.WARNING_MESSAGE);
        JFileChooser selecteur = new JFileChooser(new File("."));
        selecteur.setFileFilter(new FileNameExtensionFilter("Fichiers CSV", "csv"));
        if (selecteur.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            return selecteur.getSelectedFile().toPath();
        }
        return null;
    }

    /**
     * Charge le catalogue en arrière-plan (SwingWorker) avec une petite fenêtre
     * d'attente, pour que l'interface ne se fige pas pendant la lecture du CSV.
     */
    private static void charger(Path fichier) {
        JFrame attente = new JFrame("Spatify");
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        p.add(new JLabel("Chargement des chansons…"), BorderLayout.NORTH);
        JProgressBar barre = new JProgressBar();
        barre.setIndeterminate(true);
        p.add(barre, BorderLayout.CENTER);
        attente.setContentPane(p);
        attente.pack();
        attente.setLocationRelativeTo(null);
        attente.setVisible(true);

        Path sauvegarde = Sauvegarde.fichierPour(fichier);
        new SwingWorker<CatalogueChansons, Void>() {
            @Override
            protected CatalogueChansons doInBackground() throws Exception {
                CatalogueChansons catalogue = new CatalogueChansons();
                catalogue.charger(fichier);   // travail long, hors du fil de l'interface
                return catalogue;
            }

            @Override
            protected void done() {
                attente.dispose();
                CatalogueChansons catalogue;
                try {
                    catalogue = get();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(null, "Impossible de lire " + fichier
                        + " :\n" + e.getCause(), "Spatify", JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                    return;
                }
                Plateforme plateforme;
                try {
                    plateforme = Sauvegarde.chargerOuCreer(sauvegarde, catalogue);
                } catch (IOException e) {
                    JOptionPane.showMessageDialog(null, "La sauvegarde " + sauvegarde
                        + " est illisible :\n" + e.getMessage() + "\n\nSpatify repart de zéro.",
                        "Spatify", JOptionPane.WARNING_MESSAGE);
                    plateforme = new Plateforme(catalogue);
                }
                new FenetreSpatify(plateforme, sauvegarde).setVisible(true);
                // l'index des paroles se construit en arrière-plan pendant qu'on se connecte
                Thread index = new Thread(catalogue::preparerRechercheParoles, "index-paroles");
                index.setDaemon(true);
                index.start();
            }
        }.execute();
    }
}
