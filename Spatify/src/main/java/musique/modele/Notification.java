package musique.modele;

import java.io.Serializable;

/**
 * Une notification reçue par un utilisateur. Classe abstraite : il en existe
 * trois sortes, chacune avec son propre texte ({@link Recommandation},
 * {@link InvitationBlindTest}, {@link ResultatBlindTest}).
 */
public abstract class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Utilisateur expediteur;
    private boolean lue = false;

    /**
     * Initialise une notification non lue.
     * @param expediteur utilisateur à l'origine de la notification
     */
    protected Notification(Utilisateur expediteur) {
        this.expediteur = expediteur;
    }

    /**
     * Utilisateur à l'origine de la notification.
     * @return l'expéditeur
     */
    public Utilisateur getExpediteur() { return expediteur; }

    /**
     * Indique si la notification a déjà été vue.
     * @return vrai si elle a été lue
     */
    public boolean estLue() { return lue; }

    /** Marque la notification comme lue. */
    public void marquerLue() {
        lue = true;
    }

    /**
     * Texte à afficher, propre à chaque sorte de notification.
     * @return le texte de la notification
     */
    public abstract String getTexte();

    @Override
    public String toString() {
        return getTexte();
    }
}
