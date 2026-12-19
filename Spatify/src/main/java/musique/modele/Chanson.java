package musique.modele;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Une chanson du catalogue : titre, interprète, paroles.
 * Objet immuable. Le lien du jeu de données sert d'identifiant unique,
 * car plusieurs chansons peuvent avoir le même titre.
 */
public class Chanson implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Ordre lexicographique des titres (majuscules ignorées) ; à titre égal, ordre des artistes.
     * Un comparateur renvoie un nombre négatif si <code>a</code> vient avant <code>b</code>,
     * 0 s'ils sont à égalité, un nombre positif sinon.
     */
    public static final Comparator<Chanson> PAR_TITRE = (a, b) -> {
        int resultat = a.getTitre().compareToIgnoreCase(b.getTitre());
        if (resultat == 0) {
            resultat = a.getArtiste().compareToIgnoreCase(b.getArtiste());
        }
        return resultat;
    };

    private final String titre;
    private final String artiste;
    private final String paroles;
    private final String lien;

    /**
     * Crée une chanson.
     * @param titre   titre de la chanson
     * @param artiste interprète (artiste ou groupe)
     * @param paroles paroles complètes
     * @param lien    lien unique fourni par le jeu de données
     */
    public Chanson(String titre, String artiste, String paroles, String lien) {
        this.titre = titre;
        this.artiste = artiste;
        this.paroles = paroles;
        this.lien = lien;
    }

    /**
     * Titre de la chanson.
     * @return le titre
     */
    public String getTitre() { return titre; }

    /**
     * Interprète de la chanson.
     * @return l'artiste ou le groupe
     */
    public String getArtiste() { return artiste; }

    /**
     * Paroles de la chanson.
     * @return les paroles, sur plusieurs lignes
     */
    public String getParoles() { return paroles; }

    /**
     * Lien du jeu de données, qui identifie la chanson.
     * @return le lien unique
     */
    public String getLien() { return lien; }

    /**
     * Les lignes non vides des paroles, pour choisir un extrait de blind test.
     * @return les lignes, sans espaces au début ni à la fin
     */
    public List<String> getLignes() {
        List<String> lignes = new ArrayList<>();
        for (String ligne : paroles.split("\n")) {
            if (!ligne.isBlank()) {
                lignes.add(ligne.strip());
            }
        }
        return lignes;
    }

    @Override
    public boolean equals(Object autre) {
        if (this == autre) {
            return true;
        }
        if (autre == null || getClass() != autre.getClass()) {
            return false;
        }
        return lien.equals(((Chanson) autre).lien);
    }

    @Override
    public int hashCode() {
        return lien.hashCode();
    }

    @Override
    public String toString() {
        return titre + " — " + artiste;
    }
}
