package musique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import musique.exception.SpatifyException;
import musique.modele.BlindTest;
import musique.modele.Chanson;
import musique.modele.ListeLecture;
import musique.modele.ModeJeu;
import musique.modele.Utilisateur;

/** Test de la persistance : tout ce qui est enregistré doit revenir à l'identique. */
class SauvegardeTest {

    @Test
    void enregistrerPuisRecharger() throws IOException, SpatifyException {
        Path csv = Files.createTempFile("spatify", ".csv");
        Files.writeString(csv, "artist,song,link,text\nA,Un,/l1,\"la la\"\nB,Deux,/l2,\"lo lo\"\n");
        CatalogueChansons catalogue = new CatalogueChansons();
        catalogue.charger(csv);
        Chanson un = catalogue.rechercherParTitre("Un").get(0);

        Plateforme avant = new Plateforme(catalogue);
        Utilisateur alice = avant.inscrire("alice", "a", true);
        avant.inscrire("bob", "b", false);
        avant.ajouterAmi(alice, "bob");
        ListeLecture liste = avant.creerListe(alice, "Favoris", true);
        avant.ajouterALaListe(alice, liste, un);
        avant.recommander(alice, avant.trouverUtilisateur("bob"), un);
        avant.ecouter(alice, un);
        BlindTest bt = avant.creerBlindTest(alice, "Quiz", ModeJeu.TITRE, 0);
        avant.ajouterExtrait(alice, bt, un, "la la");
        avant.inviter(alice, bt, avant.trouverUtilisateur("bob"));

        Path fichier = Files.createTempFile("spatify", ".sav");
        Sauvegarde.enregistrer(avant, fichier);
        Plateforme apres = Sauvegarde.charger(fichier, catalogue);

        Utilisateur alice2 = apres.connecter("alice", "a");
        Utilisateur bob2 = apres.trouverUtilisateur("bob");
        assertTrue(alice2.estAmiAvec(bob2));
        assertEquals(1, apres.listesDe(alice2).size());
        assertTrue(apres.listesDe(alice2).get(0).contient(un));   // égalité par le lien
        assertEquals(1, bob2.getRecommandations().size());
        assertEquals(1, apres.getNbEcoutesGlobales(un));
        assertEquals(1, alice2.getNbEcoutes(un));
        assertEquals(1, apres.blindTestsInvitations(bob2).size());
        assertSame(catalogue, apres.getCatalogue());              // catalogue rattaché
        assertEquals(1, apres.getCatalogue().rechercherParTitre("deux").size());
        apres.connecter("admin", "admin");                         // l'admin est toujours là
    }

    @Test
    void fichierQuiNEstPasUneSauvegarde() throws IOException {
        Path faux = Files.createTempFile("spatify", ".sav");
        Files.writeString(faux, "ceci n'est pas une sauvegarde");
        assertThrows(IOException.class, () -> Sauvegarde.charger(faux, new CatalogueChansons()));
    }

    @Test
    void sansSauvegardeOnRepartDeZero() throws IOException {
        Path absent = Files.createTempDirectory("spatify").resolve(Sauvegarde.NOM_FICHIER);
        Plateforme p = Sauvegarde.chargerOuCreer(absent, new CatalogueChansons());
        assertEquals(1, p.getUtilisateurs().size());   // seulement l'admin
    }
}
