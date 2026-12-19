package musique.exception;

/** Levée quand la connexion échoue (pseudo inconnu ou mauvais mot de passe). */
public class IdentifiantsInvalidesException extends SpatifyException {

    private static final long serialVersionUID = 1L;

    /** Crée l'exception, avec un message qui ne dit pas lequel des deux est faux. */
    public IdentifiantsInvalidesException() {
        super("Pseudo ou mot de passe incorrect.");
    }
}
