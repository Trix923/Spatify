package musique.modele;

/**
 * Membre Régulier : ne consulte que sa propre fiche, ne recommande pas,
 * ne crée pas de liste collaborative, et subit des publicités.
 */
public class Regulier extends Utilisateur {

    private static final long serialVersionUID = 1L;

    /**
     * Crée un membre Régulier.
     * @param pseudo     pseudo du membre Régulier
     * @param motDePasse mot de passe
     */
    public Regulier(String pseudo, String motDePasse) {
        super(pseudo, motDePasse);
    }

    @Override
    public boolean peutConsulterFiche(Utilisateur autre) {
        return autre == this;
    }

    @Override
    public boolean peutRecommander() {
        return false;
    }

    @Override
    public boolean peutCreerListeCollaborative() {
        return false;
    }

    @Override
    public boolean subitPublicite() {
        return true;
    }

    @Override
    public boolean peutCreerBlindTest() {
        return false;
    }

    @Override
    public String getType() {
        return "Régulier";
    }
}
