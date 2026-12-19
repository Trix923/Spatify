package musique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import musique.exception.ActionInterditeException;
import musique.exception.IdentifiantsInvalidesException;
import musique.exception.PseudoDejaUtiliseException;
import musique.exception.SpatifyException;
import musique.modele.Chanson;
import musique.modele.ListeLecture;
import musique.modele.Utilisateur;

/**
 * Tests des règles du cahier des charges.
 * Avant chaque test : alice (NiveauPlus) et bob (Régulier) sont amis,
 * carol (NiveauPlus) n'est l'amie de personne.
 */
class PlateformeTest {

    private Plateforme plateforme;
    private Utilisateur admin;
    private Utilisateur alice;
    private Utilisateur bob;
    private Utilisateur carol;
    private Chanson chanson1;
    private Chanson chanson2;

    @BeforeEach
    void preparer() throws IOException, SpatifyException {
        Path fichier = Files.createTempFile("spatify", ".csv");
        Files.writeString(fichier, "artist,song,link,text\n"
            + "Zoé,Bonjour,/z/bonjour.html,\"paroles 1\"\n"
            + "Adam,Au revoir,/a/aurevoir.html,\"paroles 2\"\n");
        CatalogueChansons catalogue = new CatalogueChansons();
        catalogue.charger(fichier);
        chanson1 = catalogue.rechercherParTitre("Bonjour").get(0);
        chanson2 = catalogue.rechercherParTitre("Au revoir").get(0);

        plateforme = new Plateforme(catalogue);
        admin = plateforme.connecter(Plateforme.PSEUDO_ADMIN, Plateforme.MOT_DE_PASSE_ADMIN);
        alice = plateforme.inscrire("alice", "a", true);
        bob = plateforme.inscrire("bob", "b", false);
        carol = plateforme.inscrire("carol", "c", true);
        plateforme.ajouterAmi(alice, "bob");
    }

    // ---------- comptes ----------

    @Test
    void pseudoDejaUtiliseMemeAvecDesMajuscules() {
        assertThrows(PseudoDejaUtiliseException.class, () -> plateforme.inscrire("ALICE", "x", true));
    }

    @Test
    void pseudoOuMotDePasseInvalides() {
        assertThrows(SpatifyException.class, () -> plateforme.inscrire("  ", "x", true));
        assertThrows(SpatifyException.class, () -> plateforme.inscrire("jean paul", "x", true));
        assertThrows(SpatifyException.class, () -> plateforme.inscrire("dave", "", true));
    }

    @Test
    void connexion() throws SpatifyException {
        assertSame(alice, plateforme.connecter(" Alice ", "a"));
        assertThrows(IdentifiantsInvalidesException.class, () -> plateforme.connecter("alice", "faux"));
        assertThrows(IdentifiantsInvalidesException.class, () -> plateforme.connecter("personne", "a"));
    }

    @Test
    void disponibiliteDuPseudo() {
        assertFalse(plateforme.pseudoDisponible("Alice"));
        assertFalse(plateforme.pseudoDisponible("admin"));
        assertTrue(plateforme.pseudoDisponible("dave"));
    }

    // ---------- amis et fiches ----------

    @Test
    void amitieReciproque() throws SpatifyException {
        assertTrue(bob.estAmiAvec(alice));
        assertThrows(SpatifyException.class, () -> plateforme.ajouterAmi(alice, "bob"));
        assertThrows(SpatifyException.class, () -> plateforme.ajouterAmi(alice, "alice"));
        plateforme.retirerAmi(bob, alice);
        assertFalse(alice.estAmiAvec(bob));
    }

    @Test
    void consultationDesFichesSelonLeProfil() {
        assertTrue(admin.peutConsulterFiche(carol));
        assertTrue(alice.peutConsulterFiche(alice));
        assertTrue(alice.peutConsulterFiche(bob));
        assertFalse(alice.peutConsulterFiche(carol));
        assertTrue(bob.peutConsulterFiche(bob));
        assertFalse(bob.peutConsulterFiche(alice));
        assertThrows(ActionInterditeException.class, () -> plateforme.verifierConsultationFiche(bob, alice));
    }

    @Test
    void fichesConsultablesSelonLeProfil() {
        assertEquals(List.of(alice, bob), plateforme.fichesConsultables(alice));
        assertEquals(List.of(bob), plateforme.fichesConsultables(bob));
        assertEquals(List.of(admin, alice, bob, carol), plateforme.fichesConsultables(admin));
    }

    // ---------- recommandations ----------

    @Test
    void recommandationAUnAmi() throws SpatifyException {
        plateforme.recommander(alice, bob, chanson1);
        assertEquals(1, bob.getNbNotificationsNonLues());
        assertSame(chanson1, bob.getRecommandations().get(0).getChanson());
    }

    @Test
    void recommandationsInterdites() {
        assertThrows(ActionInterditeException.class, () -> plateforme.recommander(alice, carol, chanson1));
        assertThrows(ActionInterditeException.class, () -> plateforme.recommander(bob, alice, chanson1));
    }

    @Test
    void destinatairesPossibles() {
        assertEquals(List.of(bob), plateforme.destinatairesPossibles(alice));
        assertTrue(plateforme.destinatairesPossibles(bob).isEmpty());
        assertEquals(List.of(alice, bob, carol), plateforme.destinatairesPossibles(admin));
    }

    // ---------- listes de lecture ----------

    @Test
    void regulierNeCreePasDeListeCollaborative() throws SpatifyException {
        assertThrows(ActionInterditeException.class, () -> plateforme.creerListe(bob, "x", true));
        assertSame(bob, plateforme.creerListe(bob, "privée", false).getProprietaire());
    }

    @Test
    void leProprietaireNEstPasUnAbonne() throws SpatifyException {
        ListeLecture collab = plateforme.creerListe(alice, "Soirée", true);
        collab.abonner(alice);
        assertTrue(collab.getAbonnes().isEmpty());
        alice.ajouterAmi(alice);
        assertFalse(alice.estAmiAvec(alice));
    }

    @Test
    void abonnementSeulementSiAmiDuProprietaire() throws SpatifyException {
        ListeLecture collab = plateforme.creerListe(alice, "Soirée", true);
        ListeLecture privee = plateforme.creerListe(alice, "Perso", false);
        assertEquals(List.of(collab), plateforme.listesCollaborativesDisponibles(bob));
        assertThrows(ActionInterditeException.class, () -> plateforme.sAbonner(carol, collab));
        assertThrows(ActionInterditeException.class, () -> plateforme.sAbonner(bob, privee));
        plateforme.sAbonner(bob, collab);
        assertTrue(collab.estCoProprietaire(bob));
        assertThrows(ActionInterditeException.class, () -> plateforme.sAbonner(bob, collab));
    }

    @Test
    void ajoutEtRetraitParLesCoProprietaires() throws SpatifyException {
        ListeLecture collab = plateforme.creerListe(alice, "Soirée", true);
        plateforme.sAbonner(bob, collab);
        assertTrue(plateforme.ajouterALaListe(bob, collab, chanson1));
        assertFalse(plateforme.ajouterALaListe(alice, collab, chanson1));   // doublon
        assertThrows(ActionInterditeException.class, () -> plateforme.ajouterALaListe(carol, collab, chanson2));
        assertTrue(plateforme.retirerDeLaListe(alice, collab, chanson1));
        assertFalse(collab.contient(chanson1));
    }

    @Test
    void ordreDAjoutEtTriParTitre() throws SpatifyException {
        ListeLecture liste = plateforme.creerListe(alice, "Perso", false);
        plateforme.ajouterALaListe(alice, liste, chanson1);   // Bonjour
        plateforme.ajouterALaListe(alice, liste, chanson2);   // Au revoir
        assertEquals(List.of(chanson1, chanson2), liste.getChansons());
        List<Chanson> triee = liste.getChansons();
        triee.sort(Chanson.PAR_TITRE);
        assertEquals(List.of(chanson2, chanson1), triee);
    }

    @Test
    void seulLeProprietaireSupprimeSaListe() throws SpatifyException {
        ListeLecture collab = plateforme.creerListe(alice, "Soirée", true);
        plateforme.sAbonner(bob, collab);
        assertThrows(ActionInterditeException.class, () -> plateforme.supprimerListe(bob, collab));
        plateforme.supprimerListe(alice, collab);
        assertTrue(plateforme.listesDe(bob).isEmpty());
    }

    @Test
    void retirerUnAmiDesabonneDeSesListes() throws SpatifyException {
        ListeLecture collab = plateforme.creerListe(alice, "Soirée", true);
        plateforme.sAbonner(bob, collab);
        plateforme.retirerAmi(alice, bob);
        assertFalse(collab.estCoProprietaire(bob));
    }

    @Test
    void adminSansLimite() throws SpatifyException {
        ListeLecture privee = plateforme.creerListe(bob, "Bob", false);
        assertTrue(plateforme.ajouterALaListe(admin, privee, chanson1));
        assertEquals(List.of(privee), plateforme.listesDe(admin));
        plateforme.supprimerListe(admin, privee);
        assertTrue(plateforme.listesDe(bob).isEmpty());
    }

    // ---------- écoutes et publicités ----------

    @Test
    void seulsLesReguliersSubissentLaPublicite() {
        assertTrue(plateforme.ecouter(bob, chanson1) != null);    // première écoute : publicité
        assertNull(plateforme.ecouter(alice, chanson1));
        assertNull(plateforme.ecouter(admin, chanson1));
        assertEquals(1, bob.getNbEcoutes());
        assertEquals(List.of(chanson1), bob.getLectureEnCours());
    }

    // ---------- désinscription ----------

    @Test
    void desinscription() throws SpatifyException {
        ListeLecture liste = plateforme.creerListe(alice, "Perso", false);
        plateforme.desinscrire(alice, alice);
        assertNull(plateforme.trouverUtilisateur("alice"));
        assertFalse(bob.estAmiAvec(alice));
        assertFalse(plateforme.listesDe(admin).contains(liste));
        assertThrows(IdentifiantsInvalidesException.class, () -> plateforme.connecter("alice", "a"));
    }

    @Test
    void droitsDeSuppressionDesComptes() throws SpatifyException {
        assertThrows(ActionInterditeException.class, () -> plateforme.desinscrire(alice, bob));
        assertThrows(ActionInterditeException.class, () -> plateforme.desinscrire(admin, admin));
        plateforme.desinscrire(admin, bob);
        assertNull(plateforme.trouverUtilisateur("bob"));
    }
}
