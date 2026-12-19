package musique.modele;

/** Les trois façons de jouer à un blind test. */
public enum ModeJeu {

    /** Taper le titre exact de la chanson. */
    TITRE("Trouver le titre"),
    /** Taper le nom de l'interprète. */
    INTERPRETE("Trouver l'interprète"),
    /** Choisir le bon couple (titre, interprète) parmi plusieurs propositions. */
    QCM("Choisir parmi des propositions");

    private final String libelle;

    ModeJeu(String libelle) {
        this.libelle = libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
