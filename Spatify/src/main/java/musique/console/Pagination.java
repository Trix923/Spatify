package musique.console;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

/**
 * Affiche une liste page par page et permet d'y choisir un élément.
 * Commandes : numéro = choisir, s = page suivante, p = page précédente,
 * t = changer le tri (si un tri est proposé), q = quitter.
 */
public class Pagination {

    /** Nombre d'éléments affichés par page. */
    public static final int TAILLE_PAGE = 10;

    private final Scanner scanner;

    /**
     * Crée une pagination qui lit les commandes au clavier.
     * @param scanner lecteur de l'entrée clavier, partagé avec la console
     */
    public Pagination(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Parcourt une liste sans possibilité de tri.
     * @param <T>      type des éléments
     * @param titre    titre affiché au-dessus de la liste
     * @param elements éléments à parcourir (affichés avec leur toString)
     * @return l'élément choisi, ou null si l'utilisateur quitte ou si la liste est vide
     */
    public <T> T choisir(String titre, List<T> elements) {
        return choisir(titre, elements, null, null);
    }

    /**
     * Parcourt une liste page par page. La liste est d'abord affichée dans
     * l'ordre reçu (ordre d'ajout) ; la commande t bascule vers l'autre tri et retour.
     * @param <T>      type des éléments
     * @param titre    titre affiché au-dessus de la liste
     * @param elements éléments à parcourir, dans l'ordre d'ajout
     * @param autreTri autre ordre proposé, ou null s'il n'y en a pas
     * @param nomTri   nom de cet autre ordre, pour l'affichage (ex. « titre »)
     * @return l'élément choisi, ou null si l'utilisateur quitte ou si la liste est vide
     */
    public <T> T choisir(String titre, List<T> elements, Comparator<T> autreTri, String nomTri) {
        if (elements.isEmpty()) {
            System.out.println("(" + titre + " : aucun élément)");
            return null;
        }
        List<T> affichee = elements;
        boolean trie = false;
        int nbPages = (elements.size() + TAILLE_PAGE - 1) / TAILLE_PAGE;
        int page = 0;
        while (true) {
            int debut = page * TAILLE_PAGE;
            int fin = Math.min(debut + TAILLE_PAGE, affichee.size());
            String ordre = (autreTri == null) ? "" : ", tri : " + (trie ? nomTri : "ordre d'ajout");
            System.out.println("\n--- " + titre + " (page " + (page + 1) + "/" + nbPages
                + ", " + affichee.size() + " élément(s)" + ordre + ") ---");
            for (int i = debut; i < fin; i++) {
                System.out.println("  " + (i + 1) + ". " + affichee.get(i));
            }
            System.out.print("Numéro pour choisir, s = suivante, p = précédente"
                + (autreTri == null ? "" : ", t = changer le tri") + ", q = quitter : ");
            if (!scanner.hasNextLine()) {
                return null;
            }
            String saisie = scanner.nextLine().trim().toLowerCase();
            switch (saisie) {
                case "q" -> {
                    return null;
                }
                case "s" -> {
                    if (page < nbPages - 1) {
                        page++;
                    } else {
                        System.out.println("C'est la dernière page.");
                    }
                }
                case "p" -> {
                    if (page > 0) {
                        page--;
                    } else {
                        System.out.println("C'est la première page.");
                    }
                }
                case "t" -> {
                    if (autreTri == null) {
                        System.out.println("Pas d'autre tri pour cette liste.");
                    } else {
                        trie = !trie;
                        if (trie) {
                            affichee = new ArrayList<>(elements);
                            affichee.sort(autreTri);
                        } else {
                            affichee = elements;
                        }
                        page = 0;
                    }
                }
                default -> {
                    try {
                        int numero = Integer.parseInt(saisie);
                        if (numero >= 1 && numero <= affichee.size()) {
                            return affichee.get(numero - 1);
                        }
                        System.out.println("Numéro hors de la liste.");
                    } catch (NumberFormatException e) {
                        System.out.println("Saisie non reconnue.");
                    }
                }
            }
        }
    }
}
