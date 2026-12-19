package musique.modele;

import java.io.Serializable;

/**
 * Une question de blind test : une séquence de paroles et la chanson dont elle vient.
 * Objet immuable.
 */
public class Extrait implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Chanson chanson;
    private final String texte;

    /**
     * Crée un extrait.
     * @param chanson chanson à deviner
     * @param texte   séquence de paroles montrée au joueur
     */
    public Extrait(Chanson chanson, String texte) {
        this.chanson = chanson;
        this.texte = texte;
    }

    /**
     * Chanson à deviner.
     * @return la chanson
     */
    public Chanson getChanson() { return chanson; }

    /**
     * Paroles montrées au joueur.
     * @return le texte de l'extrait
     */
    public String getTexte() { return texte; }

    @Override
    public String toString() {
        return "« " + texte + " »";
    }
}
