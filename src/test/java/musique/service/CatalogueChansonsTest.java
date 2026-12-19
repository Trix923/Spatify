package musique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import musique.modele.Chanson;

/** Tests de la lecture du CSV et des recherches dans le catalogue. */
class CatalogueChansonsTest {

    /** Écrit un contenu dans un fichier temporaire et le charge dans un catalogue. */
    private static CatalogueChansons charger(String contenu) throws IOException {
        Path fichier = Files.createTempFile("spatify", ".csv");
        Files.writeString(fichier, contenu);
        CatalogueChansons catalogue = new CatalogueChansons();
        catalogue.charger(fichier);
        return catalogue;
    }

    @Test
    void champsSimplesEtEntreGuillemets() throws IOException {
        CatalogueChansons c = charger("artist,song,link,text\n"
            + "ABBA,Mamma Mia,/a/abba/mamma.html,\"I've been cheated, by you\nsince I don't know when\"\n");
        assertEquals(1, c.taille());
        Chanson ch = c.rechercherParTitre("Mamma Mia").get(0);
        assertEquals("ABBA", ch.getArtiste());
        assertEquals("/a/abba/mamma.html", ch.getLien());
        assertEquals("I've been cheated, by you\nsince I don't know when", ch.getParoles());
    }

    @Test
    void guillemetsDoubles() throws IOException {
        CatalogueChansons c = charger("artist,song,link,text\nA,T,/l,\"il a dit \"\"bonjour\"\"\"\n");
        assertEquals("il a dit \"bonjour\"", c.rechercherParTitre("T").get(0).getParoles());
    }

    @Test
    void finsDeLigneWindowsEtMarqueBom() throws IOException {
        CatalogueChansons c = charger("\uFEFFartist,song,link,text\r\nA,T,/l,\"ligne 1\r\nligne 2\"\r\n");
        assertEquals(1, c.taille());
        assertFalse(c.rechercherParTitre("T").get(0).getParoles().contains("\r"));
    }

    @Test
    void lignesMalFormeesIgnorees() throws IOException {
        CatalogueChansons c = charger("artist,song,link,text\nA,,/l1,\"sans titre\"\n"
            + "B,T2,/l2\n\nC,T3,/l3,\"ok\"");   // la dernière ligne n'a pas de retour à la ligne
        assertEquals(1, c.taille());
        assertEquals(2, c.getLignesIgnorees());
    }

    @Test
    void rechercheParTitreSansTenirCompteDesMajuscules() throws IOException {
        CatalogueChansons c = charger("artist,song,link,text\nA,Hello,/l1,\"x\"\nB,hello,/l2,\"y\"\n");
        assertEquals(2, c.rechercherParTitre("  HELLO ").size());
        assertTrue(c.rechercherParTitre("Hell").isEmpty());
    }

    @Test
    void artistesTriesEtChansonsDUnArtiste() throws IOException {
        CatalogueChansons c = charger("artist,song,link,text\nZaz,T1,/l1,\"x\"\nAdele,T2,/l2,\"y\"\nZaz,T3,/l3,\"z\"\n");
        assertEquals(List.of("Adele", "Zaz"), c.getArtistes());
        assertEquals(2, c.chansonsDe("zaz").size());
        assertTrue(c.chansonsDe("Inconnu").isEmpty());
    }

    @Test
    void fichierVide() throws IOException {
        assertEquals(0, charger("").taille());
        assertEquals(0, charger("artist,song,link,text\n").taille());
    }
}
