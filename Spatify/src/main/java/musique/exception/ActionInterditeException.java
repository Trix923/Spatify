package musique.exception;

/** Levée quand un utilisateur tente une action que son profil ne permet pas. */
public class ActionInterditeException extends SpatifyException {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     * @param message raison du refus
     */
    public ActionInterditeException(String message) {
        super(message);
    }
}
