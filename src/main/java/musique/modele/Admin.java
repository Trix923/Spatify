package musique.modele;

/**
 * Administrateur : « peut tout faire sans limite ».
 * Il redéfinit toutes les méthodes de droits pour répondre oui,
 * sauf la suppression de son propre compte.
 */
public class Admin extends Utilisateur {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'administrateur.
     * @param pseudo     pseudo de l'administrateur
     * @param motDePasse mot de passe
     */
    public Admin(String pseudo, String motDePasse) {
        super(pseudo, motDePasse);
    }

    @Override
    public boolean peutConsulterFiche(Utilisateur autre) {
        return true;
    }

    @Override
    public boolean peutRecommander() {
        return true;
    }

    @Override
    public boolean peutRecommanderA(Utilisateur destinataire) {
        return destinataire != this;   // à tout le monde, pas d'ami requis
    }

    @Override
    public boolean peutCreerListeCollaborative() {
        return true;
    }

    @Override
    public boolean peutModifier(ListeLecture liste) {
        return true;
    }

    @Override
    public boolean peutSupprimer(ListeLecture liste) {
        return true;
    }

    @Override
    public boolean peutSAbonner(ListeLecture liste) {
        return liste.estCollaborative() && !liste.estCoProprietaire(this);
    }

    @Override
    public boolean peutGererLesComptes() {
        return true;
    }

    @Override
    public boolean estSupprimable() {
        return false;
    }

    @Override
    public boolean peutCreerBlindTest() {
        return true;
    }

    @Override
    public boolean peutGerer(BlindTest blindTest) {
        return true;
    }

    @Override
    public boolean peutInviter(Utilisateur invite) {
        return invite != this;
    }

    @Override
    public String getType() {
        return "Admin";
    }
}
