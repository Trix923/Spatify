package musique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import musique.exception.ActionInterditeException;
import musique.exception.SpatifyException;
import musique.modele.BlindTest;
import musique.modele.Chanson;
import musique.modele.InvitationBlindTest;
import musique.modele.ModeJeu;
import musique.modele.Notification;
import musique.modele.ResultatBlindTest;
import musique.modele.Utilisateur;

/**
 * Tests des options : écoutes globales, tris personnels, blind tests.
 * alice (NiveauPlus) est amie avec bob (Régulier) et carol (NiveauPlus) ; dave n'est l'ami de personne.
 */
class OptionsPlateformeTest {

    private Plateforme plateforme;
    private Utilisateur admin;
    private Utilisateur alice;
    private Utilisateur bob;
    private Utilisateur carol;
    private Utilisateur dave;
    private Chanson c1;
    private Chanson c2;
    private Chanson c3;

    @BeforeEach
    void preparer() throws IOException, SpatifyException {
        Path fichier = Files.createTempFile("spatify", ".csv");
        StringBuilder csv = new StringBuilder("artist,song,link,text\n");
        for (int i = 1; i <= 12; i++) {
            csv.append("Artiste ").append(i).append(",Chanson ").append(i).append(",/l").append(i)
               .append(",\"paroles numéro ").append(i).append("\"\n");
        }
        Files.writeString(fichier, csv.toString());
        CatalogueChansons catalogue = new CatalogueChansons();
        catalogue.charger(fichier);
        c1 = catalogue.rechercherParTitre("Chanson 1").get(0);
        c2 = catalogue.rechercherParTitre("Chanson 2").get(0);
        c3 = catalogue.rechercherParTitre("Chanson 3").get(0);
        plateforme = new Plateforme(catalogue);
        admin = plateforme.connecter("admin", "admin");
        alice = plateforme.inscrire("alice", "a", true);
        bob = plateforme.inscrire("bob", "b", false);
        carol = plateforme.inscrire("carol", "c", true);
        dave = plateforme.inscrire("dave", "d", true);
        plateforme.ajouterAmi(alice, "bob");
        plateforme.ajouterAmi(alice, "carol");
    }

    // ---------- écoutes et tris ----------

    @Test
    void classementParEcoutesGlobales() {
        plateforme.ecouter(alice, c2);
        plateforme.ecouter(bob, c2);
        plateforme.ecouter(carol, c1);
        assertEquals(2, plateforme.getNbEcoutesGlobales(c2));
        assertEquals(List.of(c2, c1), plateforme.chansonsLesPlusEcoutees());
    }

    @Test
    void triParEcoutesPersonnellesDecroissantes() {
        plateforme.ecouter(alice, c3);
        plateforme.ecouter(alice, c3);
        plateforme.ecouter(alice, c2);
        assertEquals(2, alice.getNbEcoutes(c3));
        List<Chanson> liste = new java.util.ArrayList<>(List.of(c1, c2, c3));
        liste.sort(Plateforme.parEcoutesPersonnelles(alice));
        assertEquals(List.of(c3, c2, c1), liste);
    }

    @Test
    void triParRecommandationsRecues() throws SpatifyException {
        plateforme.recommander(alice, carol, c2);
        plateforme.recommander(alice, carol, c2);
        plateforme.recommander(alice, carol, c3);
        assertEquals(2, carol.getNbRecommandations(c2));
        List<Chanson> liste = new java.util.ArrayList<>(List.of(c1, c3, c2));
        liste.sort(Plateforme.parRecommandations(carol));
        assertEquals(List.of(c2, c3, c1), liste);
    }

    // ---------- création et modification des blind tests ----------

    @Test
    void seulsNiveauPlusEtAdminCreentDesBlindTests() throws SpatifyException {
        assertThrows(ActionInterditeException.class,
            () -> plateforme.creerBlindTest(bob, "x", ModeJeu.TITRE, 0));
        assertEquals(alice, plateforme.creerBlindTest(alice, "Années 80", ModeJeu.TITRE, 0).getCreateur());
        assertEquals(admin, plateforme.creerBlindTest(admin, "Admin", ModeJeu.QCM, 4).getCreateur());
    }

    @Test
    void parametresInvalides() {
        assertThrows(SpatifyException.class, () -> plateforme.creerBlindTest(alice, " ", ModeJeu.TITRE, 0));
        assertThrows(SpatifyException.class, () -> plateforme.creerBlindTest(alice, "q", ModeJeu.QCM, 1));
        assertThrows(SpatifyException.class, () -> plateforme.creerBlindTest(alice, "q", ModeJeu.QCM, 9));
    }

    @Test
    void extraitsEtVerrouillageApresLaPremiereInvitation() throws SpatifyException {
        BlindTest bt = plateforme.creerBlindTest(alice, "Test", ModeJeu.TITRE, 0);
        assertThrows(SpatifyException.class, () -> plateforme.inviter(alice, bt, bob));   // vide
        assertTrue(plateforme.ajouterExtrait(alice, bt, c1, "paroles numéro 1"));
        assertFalse(plateforme.ajouterExtrait(alice, bt, c1, "autre extrait"));          // même chanson
        assertThrows(ActionInterditeException.class,
            () -> plateforme.ajouterExtrait(carol, bt, c2, "x"));                        // pas créatrice
        plateforme.inviter(alice, bt, bob);
        assertTrue(bt.estVerrouille());
        assertThrows(ActionInterditeException.class, () -> plateforme.ajouterExtrait(alice, bt, c2, "x"));
        assertThrows(ActionInterditeException.class,
            () -> plateforme.retirerExtrait(alice, bt, bt.getExtraits().get(0)));
    }

    @Test
    void invitationsSeulementAuxAmis() throws SpatifyException {
        BlindTest bt = plateforme.creerBlindTest(alice, "Test", ModeJeu.TITRE, 0);
        plateforme.ajouterExtrait(alice, bt, c1, "paroles");
        assertThrows(ActionInterditeException.class, () -> plateforme.inviter(alice, bt, dave));
        assertThrows(SpatifyException.class, () -> plateforme.inviter(alice, bt, alice));
        assertEquals(List.of(bob, carol), plateforme.invitablesA(alice, bt));
        plateforme.inviter(alice, bt, bob);
        assertThrows(SpatifyException.class, () -> plateforme.inviter(alice, bt, bob));
        assertEquals(List.of(carol), plateforme.invitablesA(alice, bt));
        Notification n = bob.getNotifications().get(0);
        assertTrue(n instanceof InvitationBlindTest);
        assertEquals(List.of(bt), plateforme.blindTestsInvitations(bob));
    }

    @Test
    void lAdminInviteTout() throws SpatifyException {
        BlindTest bt = plateforme.creerBlindTest(admin, "Admin", ModeJeu.TITRE, 0);
        plateforme.ajouterExtrait(admin, bt, c1, "paroles");
        plateforme.inviter(admin, bt, dave);
        assertTrue(bt.estInvite(dave));
        assertEquals(List.of(bt), plateforme.blindTestsGeres(admin));
    }

    // ---------- parties ----------

    private BlindTest blindTestPret(ModeJeu mode, int nb) throws SpatifyException {
        BlindTest bt = plateforme.creerBlindTest(alice, "Partie", mode, nb);
        plateforme.ajouterExtrait(alice, bt, c1, "paroles numéro 1");
        plateforme.ajouterExtrait(alice, bt, c2, "paroles numéro 2");
        plateforme.inviter(alice, bt, bob);
        plateforme.inviter(alice, bt, carol);
        return bt;
    }

    @Test
    void partieTitreEnIgnorantMajusculesEtPonctuation() throws SpatifyException {
        BlindTest bt = blindTestPret(ModeJeu.TITRE, 0);
        assertThrows(ActionInterditeException.class, () -> plateforme.commencerPartie(dave, bt));
        PartieBlindTest partie = plateforme.commencerPartie(bob, bt);
        assertEquals(2, partie.getNbQuestions());
        assertEquals(c1, partie.questionCourante().getChanson());
        assertTrue(partie.repondre("  chanson 1 !"));
        assertFalse(partie.repondre("Chanson 3"));
        assertTrue(partie.estTerminee());
        assertEquals(1, partie.getScore());
        plateforme.terminerPartie(partie);
        assertThrows(SpatifyException.class, () -> plateforme.commencerPartie(bob, bt));   // une seule fois
    }

    @Test
    void partieInterprete() throws SpatifyException {
        PartieBlindTest partie = plateforme.commencerPartie(bob, blindTestPret(ModeJeu.INTERPRETE, 0));
        assertTrue(partie.repondre("artiste 1"));
        assertTrue(partie.repondre("ARTISTE 2"));
        assertEquals(2, partie.getScore());
    }

    @Test
    void partieQcmAvecPropositionsDistinctes() throws SpatifyException {
        PartieBlindTest partie = plateforme.commencerPartie(bob, blindTestPret(ModeJeu.QCM, 4));
        List<String> propositions = partie.getPropositions();
        assertEquals(4, propositions.size());
        assertEquals(4, new java.util.HashSet<>(propositions).size());
        assertTrue(propositions.contains(c1.toString()));
        assertTrue(partie.repondre(c1.toString()));
        String mauvaise = partie.getPropositions().get(0).equals(c2.toString())
            ? partie.getPropositions().get(1) : partie.getPropositions().get(0);
        assertFalse(partie.repondre(mauvaise));
        assertEquals(1, partie.getScore());
    }

    @Test
    void resultatsTriesEtNotifications() throws SpatifyException {
        BlindTest bt = blindTestPret(ModeJeu.TITRE, 0);
        assertThrows(SpatifyException.class,
            () -> plateforme.terminerPartie(plateforme.commencerPartie(bob, bt)));   // pas finie
        PartieBlindTest partieBob = plateforme.commencerPartie(bob, bt);
        partieBob.repondre("Chanson 1");
        partieBob.repondre("faux");
        plateforme.terminerPartie(partieBob);
        PartieBlindTest partieCarol = plateforme.commencerPartie(carol, bt);
        partieCarol.repondre("Chanson 1");
        partieCarol.repondre("Chanson 2");
        plateforme.terminerPartie(partieCarol);

        List<Map.Entry<Utilisateur, Integer>> resultats = bt.getResultats();
        assertEquals(carol, resultats.get(0).getKey());
        assertEquals(2, (int) resultats.get(0).getValue());
        assertEquals(bob, resultats.get(1).getKey());
        // alice (créatrice) est prévenue des deux résultats, bob (déjà joué) de celui de carol
        assertEquals(2, compterResultats(alice));
        assertEquals(1, compterResultats(bob));
        assertEquals(0, compterResultats(carol));
    }

    private static int compterResultats(Utilisateur u) {
        int n = 0;
        for (Notification notif : u.getNotifications()) {
            if (notif instanceof ResultatBlindTest) {
                n++;
            }
        }
        return n;
    }

    @Test
    void desinscriptionDuCreateurSupprimeSesBlindTests() throws SpatifyException {
        BlindTest bt = blindTestPret(ModeJeu.TITRE, 0);
        plateforme.desinscrire(alice, alice);
        assertTrue(plateforme.blindTestsGeres(admin).isEmpty());
        assertFalse(plateforme.blindTestsInvitations(bob).contains(bt));
    }
}
