package musique.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import musique.modele.BlindTest;
import musique.modele.Chanson;
import musique.modele.Extrait;
import musique.modele.ModeJeu;
import musique.modele.Utilisateur;

/**
 * Une partie de blind test en cours : les questions sont posées une par une,
 * et chaque bonne réponse rapporte un point.
 * <ul>
 *   <li>mode TITRE : il faut taper le titre ;</li>
 *   <li>mode INTERPRETE : il faut taper l'interprète ;</li>
 *   <li>mode QCM : il faut choisir « titre — interprète » parmi plusieurs propositions,
 *       dont les mauvaises sont tirées au hasard dans le catalogue.</li>
 * </ul>
 * Majuscules, accents et ponctuation sont ignorés dans les réponses tapées.
 */
public class PartieBlindTest {

    private final BlindTest blindTest;
    private final Utilisateur joueur;
    private final List<List<String>> propositions = new ArrayList<>();   // une liste par question (QCM)
    private int numero = 0;   // question courante, à partir de 0
    private int score = 0;

    /**
     * Prépare une partie (utiliser plutôt {@link Plateforme#commencerPartie}).
     * @param blindTest blind test joué
     * @param joueur    joueur
     * @param catalogue catalogue où tirer les mauvaises propositions
     * @param hasard    générateur de nombres aléatoires
     */
    PartieBlindTest(BlindTest blindTest, Utilisateur joueur, CatalogueChansons catalogue, Random hasard) {
        this.blindTest = blindTest;
        this.joueur = joueur;
        if (blindTest.getMode() == ModeJeu.QCM) {
            for (Extrait e : blindTest.getExtraits()) {
                propositions.add(tirerPropositions(e.getChanson(), catalogue, hasard));
            }
        }
    }

    /** La bonne réponse et des mauvaises réponses différentes, mélangées. */
    private List<String> tirerPropositions(Chanson bonne, CatalogueChansons catalogue, Random hasard) {
        List<String> choix = new ArrayList<>();
        choix.add(bonne.toString());
        int essais = 0;
        while (choix.size() < blindTest.getNbPropositions() && essais < 1000) {
            String autre = catalogue.chansonAuHasard(hasard).toString();
            if (!choix.contains(autre)) {
                choix.add(autre);
            }
            essais++;   // évite une boucle infinie avec un tout petit catalogue
        }
        Collections.shuffle(choix, hasard);
        return choix;
    }

    /**
     * Blind test joué.
     * @return le blind test
     */
    public BlindTest getBlindTest() { return blindTest; }

    /**
     * Joueur de la partie.
     * @return le joueur
     */
    public Utilisateur getJoueur() { return joueur; }

    /**
     * Nombre de bonnes réponses jusqu'ici.
     * @return le score
     */
    public int getScore() { return score; }

    /**
     * Nombre total de questions.
     * @return le nombre de questions
     */
    public int getNbQuestions() { return blindTest.getExtraits().size(); }

    /**
     * Numéro de la question courante, à partir de 1 (pour l'affichage).
     * @return le numéro
     */
    public int getNumero() { return numero + 1; }

    /**
     * Indique si toutes les questions ont reçu une réponse.
     * @return vrai si la partie est finie
     */
    public boolean estTerminee() { return numero >= getNbQuestions(); }

    /**
     * Question courante.
     * @return l'extrait à faire deviner
     */
    public Extrait questionCourante() {
        return blindTest.getExtraits().get(numero);
    }

    /**
     * Propositions de la question courante (mode QCM seulement).
     * @return les propositions « titre — interprète », ou une liste vide hors QCM
     */
    public List<String> getPropositions() {
        return blindTest.getMode() == ModeJeu.QCM ? propositions.get(numero) : List.of();
    }

    /**
     * Réponse attendue pour la question courante.
     * @return le titre, l'interprète, ou « titre — interprète » selon le mode
     */
    public String bonneReponse() {
        Chanson c = questionCourante().getChanson();
        switch (blindTest.getMode()) {
            case TITRE:
                return c.getTitre();
            case INTERPRETE:
                return c.getArtiste();
            default:
                return c.toString();
        }
    }

    /**
     * Répond à la question courante, puis passe à la suivante.
     * @param reponse réponse tapée, ou proposition choisie en mode QCM
     * @return vrai si la réponse est bonne
     * @throws IllegalStateException si la partie est déjà terminée
     */
    public boolean repondre(String reponse) {
        if (estTerminee()) {
            throw new IllegalStateException("La partie est terminée.");
        }
        boolean juste = CatalogueChansons.mots(reponse).equals(CatalogueChansons.mots(bonneReponse()));
        if (juste) {
            score++;
        }
        numero++;
        return juste;
    }
}
