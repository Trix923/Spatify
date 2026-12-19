package musique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import musique.modele.Chanson;

/** Tests des recherches optionnelles : préfixe du titre, mots et séquences dans les paroles. */
class RecherchesTest {

    private CatalogueChansons catalogue;
    private Chanson ete;
    private Chanson nuit;
    private Chanson pluie;

    @BeforeEach
    void preparer() throws IOException {
        Path fichier = Files.createTempFile("spatify", ".csv");
        Files.writeString(fichier, "artist,song,link,text\n"
            + "A,Été indien,/l1,\"Tu te souviens de l'été\nOn marchait sous le soleil\"\n"
            + "B,Étoile de nuit,/l2,\"La nuit tombe sur la ville\nLe soleil dort encore\"\n"
            + "C,Pluie,/l3,\"Sous la pluie on marchait\nSans parapluie, sans soleil\"\n");
        catalogue = new CatalogueChansons();
        catalogue.charger(fichier);
        ete = catalogue.rechercherParTitre("Été indien").get(0);
        nuit = catalogue.rechercherParTitre("Étoile de nuit").get(0);
        pluie = catalogue.rechercherParTitre("Pluie").get(0);
    }

    @Test
    void decoupageEnMots() {
        assertEquals(List.of("don", "t", "stop", "cafe"), CatalogueChansons.mots("Don't STOP, café !"));
    }

    @Test
    void rechercheParPrefixe() {
        assertEquals(List.of(ete), catalogue.rechercherParPrefixe("été"));
        assertEquals(List.of(nuit), catalogue.rechercherParPrefixe("ÉTO"));
        assertEquals(2, catalogue.rechercherParPrefixe("é").size());
        assertTrue(catalogue.rechercherParPrefixe("zz").isEmpty());
        assertTrue(catalogue.rechercherParPrefixe("  ").isEmpty());
    }

    @Test
    void rechercheParMotsDansNImporteQuelOrdre() {
        assertEquals(List.of(ete, nuit, pluie), catalogue.rechercherParMots("soleil"));
        assertEquals(List.of(ete, pluie), catalogue.rechercherParMots("SOLEIL marchait"));
        assertEquals(List.of(ete), catalogue.rechercherParMots("ete"));   // accents ignorés
        assertTrue(catalogue.rechercherParMots("soleil dinosaure").isEmpty());
    }

    @Test
    void rechercheParSequenceRespecteLOrdre() {
        assertEquals(List.of(ete), catalogue.rechercherParSequence("on marchait sous"));
        assertEquals(List.of(pluie), catalogue.rechercherParSequence("Sous la pluie, on"));
        assertTrue(catalogue.rechercherParSequence("marchait on").isEmpty());
        // la séquence peut passer d'une ligne à l'autre
        assertEquals(List.of(nuit), catalogue.rechercherParSequence("ville le soleil"));
    }
}
