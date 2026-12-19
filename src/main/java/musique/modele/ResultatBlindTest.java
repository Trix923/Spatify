package musique.modele;

/** Notification : quelqu'un vient de jouer à un blind test que vous avez créé ou joué. */
public class ResultatBlindTest extends Notification {

    private static final long serialVersionUID = 1L;

    private final BlindTest blindTest;
    private final int score;

    /**
     * Crée une notification de résultat non lue.
     * @param joueur    utilisateur qui vient de jouer
     * @param blindTest blind test joué
     * @param score     nombre de bonnes réponses
     */
    public ResultatBlindTest(Utilisateur joueur, BlindTest blindTest, int score) {
        super(joueur);
        this.blindTest = blindTest;
        this.score = score;
    }

    /**
     * Blind test concerné.
     * @return le blind test
     */
    public BlindTest getBlindTest() { return blindTest; }

    /**
     * Score obtenu par le joueur.
     * @return le nombre de bonnes réponses
     */
    public int getScore() { return score; }

    @Override
    public String getTexte() {
        return getExpediteur().getPseudo() + " a obtenu " + score + "/" + blindTest.getExtraits().size()
            + " au blind test « " + blindTest.getNom() + " »";
    }
}
