package musique.modele;

/**
 * Membre NiveauPlus : consulte sa fiche et celles de ses amis,
 * recommande des chansons à ses amis, crée des listes collaboratives.
 */
public class NiveauPlus extends Utilisateur {

    private static final long serialVersionUID = 1L;

    /**
     * Crée un membre NiveauPlus.
     * @param pseudo     pseudo du membre NiveauPlus
     * @param motDePasse mot de passe
     */
    public NiveauPlus(String pseudo, String motDePasse) {
        super(pseudo, motDePasse);
    }

    @Override
    public boolean peutConsulterFiche(Utilisateur autre) {
        return autre == this || estAmiAvec(autre);
    }

    @Override
    public boolean peutRecommander() {
        return true;
    }

    @Override
    public boolean peutCreerListeCollaborative() {
        return true;
    }

    @Override
    public boolean peutCreerBlindTest() {
        return true;
    }

    @Override
    public String getType() {
        return "NiveauPlus";
    }
}
