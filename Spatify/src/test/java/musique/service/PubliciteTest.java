package musique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests de la règle de fréquence des publicités. */
class PubliciteTest {

    /** Simule n écoutes d'un Régulier et renvoie P (publicité) ou . (pas de publicité). */
    private static String simuler(int n) {
        StringBuilder trace = new StringBuilder();
        int sansPublicite = 0;
        for (int nbEcoutes = 0; nbEcoutes < n; nbEcoutes++) {
            boolean pub = Publicite.doitAfficher(nbEcoutes, sansPublicite);
            trace.append(pub ? 'P' : '.');
            sansPublicite = pub ? 0 : sansPublicite + 1;
        }
        return trace.toString();
    }

    @Test
    void publiciteAChaqueEcouteAuDebut() {
        assertEquals("PPPPP", simuler(5));
    }

    @Test
    void frequenceQuiDiminue() {
        assertEquals("PPPPP.P.P..P..P...P....P.....P", simuler(30));
    }
}
