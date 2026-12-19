package musique.exception;

/** Levée quand on tente de s'inscrire avec un pseudo déjà pris. */
public class PseudoDejaUtiliseException extends SpatifyException {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     * @param pseudo le pseudo déjà utilisé
     */
    public PseudoDejaUtiliseException(String pseudo) {
        super("Le pseudo « " + pseudo + " » est déjà utilisé.");
    }
}
