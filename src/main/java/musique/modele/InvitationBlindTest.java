package musique.modele;

/** Notification : un ami vous invite à jouer à son blind test. */
public class InvitationBlindTest extends Notification {

    private static final long serialVersionUID = 1L;

    private final BlindTest blindTest;

    /**
     * Crée une invitation non lue.
     * @param createur  créateur du blind test
     * @param blindTest blind test auquel on est invité
     */
    public InvitationBlindTest(Utilisateur createur, BlindTest blindTest) {
        super(createur);
        this.blindTest = blindTest;
    }

    /**
     * Blind test concerné.
     * @return le blind test
     */
    public BlindTest getBlindTest() { return blindTest; }

    @Override
    public String getTexte() {
        return getExpediteur().getPseudo() + " vous invite au blind test « " + blindTest.getNom() + " »";
    }
}
