package musique.modele;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Un blind test : une suite d'extraits de paroles, un mode de jeu, des invités
 * et leurs scores. Il devient non modifiable dès la première invitation.
 * Les règles (qui peut créer, inviter, jouer) sont vérifiées par la plateforme.
 */
public class BlindTest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nom;
    private final Utilisateur createur;
    private final ModeJeu mode;
    private final int nbPropositions;
    private final List<Extrait> extraits = new ArrayList<>();
    private final Set<Utilisateur> invites = new LinkedHashSet<>();
    private final Map<Utilisateur, Integer> scores = new LinkedHashMap<>();   // ordre de jeu

    /**
     * Crée un blind test vide.
     * @param nom            nom du blind test
     * @param createur       membre qui le construit
     * @param mode           mode de jeu
     * @param nbPropositions nombre de propositions par question (mode QCM seulement)
     */
    public BlindTest(String nom, Utilisateur createur, ModeJeu mode, int nbPropositions) {
        this.nom = nom;
        this.createur = createur;
        this.mode = mode;
        this.nbPropositions = nbPropositions;
    }

    /**
     * Nom du blind test.
     * @return le nom
     */
    public String getNom() { return nom; }

    /**
     * Membre qui a construit le blind test.
     * @return le créateur
     */
    public Utilisateur getCreateur() { return createur; }

    /**
     * Mode de jeu.
     * @return le mode
     */
    public ModeJeu getMode() { return mode; }

    /**
     * Nombre de propositions par question en mode QCM.
     * @return le nombre de propositions
     */
    public int getNbPropositions() { return nbPropositions; }

    /**
     * Les extraits, dans l'ordre où ils seront posés.
     * @return les extraits (vue non modifiable)
     */
    public List<Extrait> getExtraits() {
        return Collections.unmodifiableList(extraits);
    }

    /**
     * Les membres invités.
     * @return les invités (vue non modifiable)
     */
    public Set<Utilisateur> getInvites() {
        return Collections.unmodifiableSet(invites);
    }

    /**
     * Indique si le blind test ne peut plus être modifié : c'est le cas
     * dès qu'il a été envoyé à une première personne.
     * @return vrai s'il est verrouillé
     */
    public boolean estVerrouille() {
        return !invites.isEmpty();
    }

    /**
     * Ajoute un extrait (une seule fois par chanson).
     * @param extrait extrait à ajouter
     * @return faux si un extrait de la même chanson existe déjà
     */
    public boolean ajouterExtrait(Extrait extrait) {
        for (Extrait e : extraits) {
            if (e.getChanson().equals(extrait.getChanson())) {
                return false;
            }
        }
        return extraits.add(extrait);
    }

    /**
     * Retire un extrait.
     * @param extrait extrait à retirer
     * @return faux s'il n'y était pas
     */
    public boolean retirerExtrait(Extrait extrait) {
        return extraits.remove(extrait);
    }

    /**
     * Ajoute un invité.
     * @param u membre invité
     */
    public void inviter(Utilisateur u) {
        invites.add(u);
    }

    /**
     * Indique si un membre est invité.
     * @param u membre
     * @return vrai s'il est invité
     */
    public boolean estInvite(Utilisateur u) {
        return invites.contains(u);
    }

    /**
     * Indique si un membre a déjà joué.
     * @param u membre
     * @return vrai s'il a déjà un score
     */
    public boolean aJoue(Utilisateur u) {
        return scores.containsKey(u);
    }

    /**
     * Enregistre le score d'un joueur.
     * @param u     joueur
     * @param score nombre de bonnes réponses
     */
    public void enregistrerScore(Utilisateur u, int score) {
        scores.put(u, score);
    }

    /**
     * Les résultats actuels, du meilleur score au moins bon
     * (à égalité : dans l'ordre où ils ont joué).
     * @return liste de couples (joueur, score)
     */
    public List<Map.Entry<Utilisateur, Integer>> getResultats() {
        List<Map.Entry<Utilisateur, Integer>> resultats = new ArrayList<>();
        for (Map.Entry<Utilisateur, Integer> e : scores.entrySet()) {
            resultats.add(Map.entry(e.getKey(), e.getValue()));
        }
        resultats.sort((a, b) -> b.getValue() - a.getValue());   // tri stable : décroissant
        return resultats;
    }

    /**
     * Retire un membre (désinscription) des invités et des scores.
     * @param u membre retiré
     */
    public void oublier(Utilisateur u) {
        invites.remove(u);
        scores.remove(u);
    }

    @Override
    public String toString() {
        return nom + " (" + extraits.size() + " extrait(s), " + mode + ")";
    }
}
