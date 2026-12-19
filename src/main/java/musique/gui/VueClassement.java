package musique.gui;

import java.util.List;

import musique.modele.Chanson;

/** Navigation dans les chansons par nombre d'écoutes de tous les membres (option). */
public class VueClassement extends Vue {

    private final TableChansons chansons;

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueClassement(EcranPrincipal ecran) {
        super(ecran, "Les plus écoutées sur Spatify");
        chansons = new TableChansons(ecran, true);
        setContenu(chansons);
    }

    @Override
    public void rafraichir() {
        List<Chanson> classement = plateforme().chansonsLesPlusEcoutees();
        chansons.setChansons(classement,
            "Personne n'a encore rien écouté : le classement est vide.");
        setSousTitre(classement.size() + " chanson(s) écoutée(s) au moins une fois, de la plus écoutée "
            + "à la moins écoutée (tous membres confondus)");
    }
}
