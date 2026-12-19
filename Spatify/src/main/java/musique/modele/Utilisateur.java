package musique.modele;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Un membre de la plateforme.
 * <p>
 * Les droits dépendent du type de profil : chaque sous-classe
 * ({@link Admin}, {@link NiveauPlus}, {@link Regulier}) redéfinit les méthodes
 * « peut... ». La plateforme se contente de demander à l'utilisateur s'il a
 * le droit (polymorphisme) au lieu de tester son type.
 * </p>
 * Deux utilisateurs sont égaux s'il s'agit du même objet : le pseudo est
 * unique, donc il n'existe jamais deux objets pour le même membre.
 */
public abstract class Utilisateur implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String pseudo;
    private final String motDePasse;   // pas de sécurisation (simplification du sujet)
    private final Set<Utilisateur> amis = new LinkedHashSet<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final List<Chanson> lectureEnCours = new ArrayList<>();
    private int nbEcoutes = 0;
    private int ecoutesSansPublicite = 0;   // depuis la dernière publicité
    private final Map<Chanson, Integer> ecoutesParChanson = new HashMap<>();

    /**
     * Initialise un utilisateur sans ami, ni notification, ni écoute.
     * @param pseudo     pseudo unique
     * @param motDePasse mot de passe (stocké en clair)
     */
    protected Utilisateur(String pseudo, String motDePasse) {
        this.pseudo = pseudo;
        this.motDePasse = motDePasse;
    }

    // ----- droits : redéfinis par chaque type de profil -----

    /**
     * Indique si ce profil peut consulter la fiche de <code>autre</code>.
     * @param autre utilisateur dont on veut voir la fiche
     * @return vrai si ce profil peut consulter la fiche de <code>autre</code>
     */
    public abstract boolean peutConsulterFiche(Utilisateur autre);

    /**
     * Indique si ce profil peut recommander des chansons.
     * @return vrai si ce profil peut recommander des chansons
     */
    public abstract boolean peutRecommander();

    /**
     * Indique si ce profil peut créer des listes collaboratives.
     * @return vrai si ce profil peut créer des listes collaboratives
     */
    public abstract boolean peutCreerListeCollaborative();

    /**
     * Nom du type de profil, pour l'affichage.
     * @return nom du type de profil, pour l'affichage
     */
    public abstract String getType();

    /**
     * Indique si ce profil peut construire des blind tests.
     * @return vrai si ce profil peut créer des blind tests
     */
    public abstract boolean peutCreerBlindTest();

    /**
     * Par défaut, seul le créateur gère son blind test (redéfini par {@link Admin}).
     * @param blindTest blind test
     * @return vrai si ce profil peut modifier le blind test et en inviter les joueurs
     */
    public boolean peutGerer(BlindTest blindTest) {
        return blindTest.getCreateur() == this;
    }

    /**
     * Par défaut, on n'invite que ses amis (redéfini par {@link Admin}).
     * @param invite membre à inviter
     * @return vrai si ce profil peut inviter <code>invite</code> à un blind test
     */
    public boolean peutInviter(Utilisateur invite) {
        return estAmiAvec(invite);
    }

    /**
     * Indique si ce profil subit des publicités (seulement les Réguliers).
     * @return vrai si ce profil subit des publicités (seulement les Réguliers)
     */
    public boolean subitPublicite() {
        return false;
    }

    /**
     * Par défaut, on ne recommande qu'à ses amis (redéfini par {@link Admin}).
     * @param destinataire utilisateur qui recevrait la recommandation
     * @return vrai si ce profil peut recommander une chanson à <code>destinataire</code>
     */
    public boolean peutRecommanderA(Utilisateur destinataire) {
        return peutRecommander() && estAmiAvec(destinataire);
    }

    /**
     * Par défaut, il faut être propriétaire ou abonné de la liste.
     * @param liste liste de lecture
     * @return vrai si ce profil peut ajouter ou retirer des chansons de la liste
     */
    public boolean peutModifier(ListeLecture liste) {
        return liste.estCoProprietaire(this);
    }

    /**
     * Par défaut, seul le propriétaire supprime sa liste.
     * @param liste liste de lecture
     * @return vrai si ce profil peut supprimer la liste
     */
    public boolean peutSupprimer(ListeLecture liste) {
        return liste.getProprietaire() == this;
    }

    /**
     * Par défaut : liste collaborative, dont on n'est pas déjà membre,
     * et dont le propriétaire est un ami.
     * @param liste liste de lecture
     * @return vrai si ce profil peut s'abonner à la liste
     */
    public boolean peutSAbonner(ListeLecture liste) {
        return liste.estCollaborative() && !liste.estCoProprietaire(this)
            && estAmiAvec(liste.getProprietaire());
    }

    /**
     * Indique si ce profil peut supprimer les comptes des autres (seulement l'admin).
     * @return vrai si ce profil peut supprimer les comptes des autres (seulement l'admin)
     */
    public boolean peutGererLesComptes() {
        return false;
    }

    /**
     * Indique si ce profil peut supprimer le compte <code>cible</code>.
     * @param cible compte à supprimer
     * @return vrai si ce profil peut supprimer le compte <code>cible</code>
     */
    public boolean peutSupprimerCompte(Utilisateur cible) {
        return cible == this || peutGererLesComptes();
    }

    /**
     * Indique si ce compte peut être supprimé (faux pour l'admin).
     * @return vrai si ce compte peut être supprimé (faux pour l'admin)
     */
    public boolean estSupprimable() {
        return true;
    }

    // ----- accès -----

    /**
     * Le pseudo, unique sur la plateforme.
     * @return le pseudo, unique sur la plateforme
     */
    public String getPseudo() { return pseudo; }

    /**
     * Indique si le mot de passe est le bon.
     * @param motDePasse mot de passe saisi
     * @return vrai si le mot de passe est le bon
     */
    public boolean verifierMotDePasse(String motDePasse) {
        return this.motDePasse.equals(motDePasse);
    }

    /**
     * Les amis (vue non modifiable).
     * @return les amis (vue non modifiable)
     */
    public Set<Utilisateur> getAmis() {
        return Collections.unmodifiableSet(amis);
    }

    /**
     * Indique si <code>autre</code> est un ami.
     * @param autre utilisateur
     * @return vrai si <code>autre</code> est un ami
     */
    public boolean estAmiAvec(Utilisateur autre) {
        return amis.contains(autre);
    }

    /**
     * Ajoute un ami, avec effet réciproque (sans consentement : simplification).
     * @param autre nouvel ami
     */
    public void ajouterAmi(Utilisateur autre) {
        if (autre == this) {
            return;   // on n'est pas son propre ami
        }
        amis.add(autre);
        autre.amis.add(this);
    }

    /**
     * Retire un ami, avec effet réciproque.
     * @param autre ami à retirer
     */
    public void retirerAmi(Utilisateur autre) {
        amis.remove(autre);
        autre.amis.remove(this);
    }

    // ----- notifications -----

    /**
     * Ajoute une notification à la liste des notifications reçues.
     * @param notification notification à ajouter
     */
    public void recevoirNotification(Notification notification) {
        notifications.add(notification);
    }

    /**
     * Toutes les notifications reçues (vue non modifiable).
     * @return toutes les notifications reçues (vue non modifiable)
     */
    public List<Notification> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    /**
     * Le nombre de notifications pas encore lues.
     * @return le nombre de notifications pas encore lues
     */
    public int getNbNotificationsNonLues() {
        int n = 0;
        for (Notification notif : notifications) {
            if (!notif.estLue()) {
                n++;
            }
        }
        return n;
    }

    /**
     * Les recommandations reçues, parmi toutes les notifications.
     * @return les recommandations, de la plus ancienne à la plus récente
     */
    public List<Recommandation> getRecommandations() {
        List<Recommandation> resultat = new ArrayList<>();
        for (Notification n : notifications) {
            if (n instanceof Recommandation) {
                resultat.add((Recommandation) n);
            }
        }
        return resultat;
    }

    /**
     * Nombre de fois qu'une chanson a été recommandée à cet utilisateur par ses amis.
     * @param chanson chanson
     * @return le nombre de recommandations reçues pour cette chanson
     */
    public int getNbRecommandations(Chanson chanson) {
        int n = 0;
        for (Recommandation r : getRecommandations()) {
            if (r.getChanson().equals(chanson)) {
                n++;
            }
        }
        return n;
    }

    // ----- écoutes -----

    /**
     * Nombre total de chansons écoutées.
     * @return nombre total de chansons écoutées
     */
    public int getNbEcoutes() { return nbEcoutes; }

    /**
     * Nombre d'écoutes personnelles d'une chanson.
     * @param chanson chanson
     * @return combien de fois cet utilisateur l'a écoutée
     */
    public int getNbEcoutes(Chanson chanson) {
        Integer n = ecoutesParChanson.get(chanson);
        return n == null ? 0 : n;
    }

    /**
     * Nombre d'écoutes faites sans publicité depuis la dernière publicité.
     * @return ce nombre (0 juste après une publicité)
     */
    public int getEcoutesSansPublicite() { return ecoutesSansPublicite; }

    /**
     * Enregistre l'écoute d'une chanson : compteurs et lecture en cours.
     * @param chanson      chanson écoutée
     * @param avecPublicite vrai si une publicité a été diffusée avant cette écoute
     */
    public void enregistrerEcoute(Chanson chanson, boolean avecPublicite) {
        nbEcoutes++;
        lectureEnCours.add(chanson);
        ecoutesParChanson.put(chanson, getNbEcoutes(chanson) + 1);
        if (avecPublicite) {
            ecoutesSansPublicite = 0;
        } else {
            ecoutesSansPublicite++;
        }
    }

    /**
     * Les chansons écoutées pendant la session, dans l'ordre (vue non modifiable).
     * @return les chansons écoutées pendant la session, dans l'ordre (vue non modifiable)
     */
    public List<Chanson> getLectureEnCours() {
        return Collections.unmodifiableList(lectureEnCours);
    }

    /** Vide la lecture en cours (à la déconnexion). */
    public void viderLectureEnCours() {
        lectureEnCours.clear();
    }

    @Override
    public String toString() {
        return pseudo + " (" + getType() + ")";
    }
}
