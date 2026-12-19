package musique.modele;

/** Notification : un ami recommande une chanson. */
public class Recommandation extends Notification {

    private static final long serialVersionUID = 1L;

    private final Chanson chanson;

    /**
     * Crée une recommandation non lue.
     * @param expediteur utilisateur qui recommande la chanson
     * @param chanson    chanson recommandée
     */
    public Recommandation(Utilisateur expediteur, Chanson chanson) {
        super(expediteur);
        this.chanson = chanson;
    }

    /**
     * Chanson recommandée.
     * @return la chanson
     */
    public Chanson getChanson() { return chanson; }

    @Override
    public String getTexte() {
        return getExpediteur().getPseudo() + " vous recommande : " + chanson;
    }
}
