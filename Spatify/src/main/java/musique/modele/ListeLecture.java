package musique.modele;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Une liste de lecture, privée ou collaborative.
 * Une liste collaborative a, en plus de son propriétaire, des abonnés
 * qui peuvent eux aussi y ajouter ou retirer des chansons (co-propriétaires).
 */
public class ListeLecture implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nom;
    private final Utilisateur proprietaire;
    private final boolean collaborative;
    private final Set<Utilisateur> abonnes = new LinkedHashSet<>();
    private final List<Chanson> chansons = new ArrayList<>();

    /**
     * Crée une liste vide, sans abonné.
     * @param nom           nom de la liste
     * @param proprietaire  créateur de la liste
     * @param collaborative vrai pour une liste collaborative
     */
    public ListeLecture(String nom, Utilisateur proprietaire, boolean collaborative) {
        this.nom = nom;
        this.proprietaire = proprietaire;
        this.collaborative = collaborative;
    }

    /**
     * Nom de la liste.
     * @return le nom
     */
    public String getNom() { return nom; }

    /**
     * Créateur de la liste.
     * @return le propriétaire
     */
    public Utilisateur getProprietaire() { return proprietaire; }

    /**
     * Indique si la liste est collaborative.
     * @return vrai pour une liste collaborative, faux pour une liste privée
     */
    public boolean estCollaborative() { return collaborative; }

    /**
     * Les abonnés (vue non modifiable).
     * @return les abonnés (vue non modifiable)
     */
    public Set<Utilisateur> getAbonnes() {
        return Collections.unmodifiableSet(abonnes);
    }

    /**
     * Indique si <code>u</code> est le propriétaire ou un abonné.
     * @param u utilisateur
     * @return vrai si <code>u</code> est le propriétaire ou un abonné
     */
    public boolean estCoProprietaire(Utilisateur u) {
        return u == proprietaire || abonnes.contains(u);
    }

    /**
     * Ajoute un abonné (sans vérification : c'est le rôle de la plateforme).
     * @param u nouvel abonné
     */
    public void abonner(Utilisateur u) {
        if (u == proprietaire) {
            return;   // le propriétaire n'est pas un abonné
        }
        abonnes.add(u);
    }

    /**
     * Retire un abonné.
     * @param u abonné à retirer
     */
    public void desabonner(Utilisateur u) {
        abonnes.remove(u);
    }

    /**
     * Faux si la chanson était déjà dans la liste.
     * @param chanson chanson à ajouter
     * @return faux si la chanson était déjà dans la liste
     */
    public boolean ajouter(Chanson chanson) {
        if (chansons.contains(chanson)) {
            return false;
        }
        return chansons.add(chanson);
    }

    /**
     * Faux si la chanson n'était pas dans la liste.
     * @param chanson chanson à retirer
     * @return faux si la chanson n'était pas dans la liste
     */
    public boolean retirer(Chanson chanson) {
        return chansons.remove(chanson);
    }

    /**
     * Indique si la chanson est dans la liste.
     * @param chanson chanson cherchée
     * @return vrai si la chanson est dans la liste
     */
    public boolean contient(Chanson chanson) {
        return chansons.contains(chanson);
    }

    /**
     * Une copie des chansons, dans l'ordre d'ajout.
     * @return une copie des chansons, dans l'ordre d'ajout
     */
    public List<Chanson> getChansons() {
        return new ArrayList<>(chansons);
    }

    /**
     * Le nombre de chansons.
     * @return le nombre de chansons
     */
    public int taille() {
        return chansons.size();
    }

    @Override
    public String toString() {
        return nom + (collaborative ? " [collaborative]" : " [privée]")
            + " — " + proprietaire.getPseudo() + " — " + chansons.size() + " chanson(s)";
    }
}
