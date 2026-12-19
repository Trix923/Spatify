package musique.exception;

/**
 * Exception mère de toutes les erreurs « métier » de Spatify
 * (pseudo déjà pris, action interdite, etc.).
 */
public class SpatifyException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     * @param message description de l'erreur, affichable à l'utilisateur
     */
    public SpatifyException(String message) {
        super(message);
    }
}
