package musique.service;

import java.util.Random;

/**
 * Publicités imposées aux membres Réguliers avant l'écoute.
 * <p>
 * Leur fréquence diminue avec l'usage : il faut
 * <code>nbEcoutes / ECOUTES_PAR_PALIER</code> écoutes sans publicité avant la suivante.
 * Avec un palier de 5 : une publicité avant chacune des 5 premières écoutes,
 * puis une écoute sur deux, puis une sur trois, etc.
 * </p>
 */
public class Publicite {

    /** Nombre d'écoutes après lequel l'écart entre deux publicités augmente de 1. */
    public static final int ECOUTES_PAR_PALIER = 5;

    private static final String[] MESSAGES = {
        "*** SUPER PROMO : la brosse à dents connectée qui chante pendant que vous brossez ! ***",
        "*** Passez à NiveauPlus et dites adieu à cette publicité (et à ses cousines). ***",
        "*** Vous aussi, réveillez-vous au son d'un klaxon de 120 dB. Offre limitée ! ***",
        "*** Ce message publicitaire durera exactement aussi longtemps qu'il le faut. ***"
    };

    private static final Random HASARD = new Random();

    private Publicite() {
        // classe utilitaire : que des méthodes de classe, pas d'instance
    }

    /**
     * Indique si une publicité doit être diffusée avant la prochaine écoute.
     * @param nbEcoutes           nombre total d'écoutes déjà faites par l'utilisateur
     * @param ecoutesSansPublicite nombre d'écoutes faites sans publicité depuis la dernière
     * @return vrai s'il faut diffuser une publicité
     */
    public static boolean doitAfficher(int nbEcoutes, int ecoutesSansPublicite) {
        return ecoutesSansPublicite >= nbEcoutes / ECOUTES_PAR_PALIER;
    }

    /**
     * Tire un message publicitaire au hasard.
     * @return le message
     */
    public static String messageAuHasard() {
        return MESSAGES[HASARD.nextInt(MESSAGES.length)];
    }
}
