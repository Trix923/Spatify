package musique.gui;

/** Les chansons écoutées depuis la connexion, dans l'ordre d'écoute. */
public class VueLectureEnCours extends Vue {

    private final TableChansons chansons;

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueLectureEnCours(EcranPrincipal ecran) {
        super(ecran, "Lecture en cours");
        chansons = new TableChansons(ecran);
        setContenu(chansons);
    }

    @Override
    public void rafraichir() {
        chansons.setChansons(connecte().getLectureEnCours(),
            "Vous n'avez encore rien écouté depuis votre connexion.");
        setSousTitre(connecte().getLectureEnCours().size() + " écoute(s) pendant cette session — "
            + connecte().getNbEcoutes() + " au total");
    }
}
