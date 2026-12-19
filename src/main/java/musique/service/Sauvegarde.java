package musique.service;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistance des données de la plateforme (option) : membres, amis, listes,
 * notifications, écoutes et blind tests sont enregistrés dans un fichier, puis
 * rechargés au lancement suivant. Le catalogue n'est pas enregistré : il est
 * relu depuis le CSV.
 * <p>
 * On utilise la sérialisation de Java : <code>ObjectOutputStream.writeObject</code>
 * écrit la plateforme et tous les objets qu'elle référence ; il suffit que leurs
 * classes implémentent {@link java.io.Serializable}.
 * </p>
 */
public final class Sauvegarde {

    /** Nom du fichier de sauvegarde, placé à côté du fichier CSV. */
    public static final String NOM_FICHIER = "spatify.sav";

    private Sauvegarde() {
        // classe utilitaire : pas d'instance
    }

    /**
     * Emplacement de la sauvegarde pour un fichier de chansons donné.
     * @param csv fichier CSV des chansons
     * @return le fichier de sauvegarde, dans le même dossier
     */
    public static Path fichierPour(Path csv) {
        Path dossier = csv.toAbsolutePath().getParent();
        return dossier.resolve(NOM_FICHIER);
    }

    /**
     * Enregistre toutes les données de la plateforme.
     * @param plateforme plateforme à enregistrer
     * @param fichier    fichier de destination (remplacé s'il existe)
     * @throws IOException si l'écriture échoue
     */
    public static void enregistrer(Plateforme plateforme, Path fichier) throws IOException {
        try (ObjectOutputStream sortie = new ObjectOutputStream(Files.newOutputStream(fichier))) {
            sortie.writeObject(plateforme);
        }
    }

    /**
     * Recharge une plateforme enregistrée et lui rattache le catalogue.
     * @param fichier   fichier de sauvegarde
     * @param catalogue catalogue déjà chargé depuis le CSV
     * @return la plateforme, dans l'état où elle a été enregistrée
     * @throws IOException si le fichier est illisible ou ne contient pas une sauvegarde de Spatify
     */
    public static Plateforme charger(Path fichier, CatalogueChansons catalogue) throws IOException {
        try (ObjectInputStream entree = new ObjectInputStream(Files.newInputStream(fichier))) {
            Plateforme plateforme = (Plateforme) entree.readObject();
            plateforme.setCatalogue(catalogue);
            return plateforme;
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("Ce fichier n'est pas une sauvegarde de Spatify.", e);
        }
    }

    /**
     * Recharge la sauvegarde si elle existe, sinon crée une plateforme neuve.
     * @param fichier   fichier de sauvegarde
     * @param catalogue catalogue déjà chargé
     * @return la plateforme
     * @throws IOException si une sauvegarde existe mais ne peut pas être lue
     */
    public static Plateforme chargerOuCreer(Path fichier, CatalogueChansons catalogue)
            throws IOException {
        if (Files.exists(fichier)) {
            return charger(fichier, catalogue);
        }
        return new Plateforme(catalogue);
    }
}
