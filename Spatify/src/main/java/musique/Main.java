package musique;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import musique.console.Console;
import musique.service.CatalogueChansons;
import musique.service.Plateforme;
import musique.service.Sauvegarde;

/**
 * Point d'entrée de Spatify.
 * Usage : <code>java musique.Main [chemin du fichier CSV]</code>
 * (par défaut : data/spotify_millsongdata.csv).
 */
public class Main {

    private Main() {
        // classe de lancement : pas d'instance
    }

    /** Fichier de chansons utilisé si aucun chemin n'est donné. */
    public static final String FICHIER_PAR_DEFAUT = "data/spotify_millsongdata.csv";

    /**
     * Charge le catalogue puis lance l'interface console.
     * @param args éventuellement le chemin du fichier CSV à charger
     */
    public static void main(String[] args) {
        Path fichier = Path.of(args.length > 0 ? args[0] : FICHIER_PAR_DEFAUT);
        CatalogueChansons catalogue = new CatalogueChansons();
        System.out.println("Chargement des chansons depuis " + fichier + "...");
        try {
            long debut = System.currentTimeMillis();
            catalogue.charger(fichier);
            long duree = System.currentTimeMillis() - debut;
            System.out.println(catalogue.taille() + " chansons chargées en " + duree + " ms"
                + (catalogue.getLignesIgnorees() > 0
                   ? " (" + catalogue.getLignesIgnorees() + " lignes ignorées)" : "") + ".");
        } catch (NoSuchFileException e) {
            System.out.println("Fichier introuvable : " + fichier.toAbsolutePath());
            System.out.println("Placez le fichier CSV dans le dossier data/, ou donnez son chemin :");
            System.out.println("  java -jar spatify-1.0.jar chemin/vers/fichier.csv");
            return;
        } catch (IOException e) {
            System.out.println("Impossible de lire " + fichier + " : " + e.getMessage());
            return;
        }
        Path sauvegarde = Sauvegarde.fichierPour(fichier);
        Plateforme plateforme;
        try {
            plateforme = Sauvegarde.chargerOuCreer(sauvegarde, catalogue);
        } catch (IOException e) {
            System.out.println("Sauvegarde illisible (" + e.getMessage() + ") : on repart de zéro.");
            plateforme = new Plateforme(catalogue);
        }
        new Console(plateforme).demarrer();
        try {
            Sauvegarde.enregistrer(plateforme, sauvegarde);
            System.out.println("Données enregistrées dans " + sauvegarde);
        } catch (IOException e) {
            System.out.println("Impossible d'enregistrer les données : " + e.getMessage());
        }
    }
}
