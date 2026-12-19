package musique.service;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import musique.exception.ActionInterditeException;
import musique.exception.IdentifiantsInvalidesException;
import musique.exception.PseudoDejaUtiliseException;
import musique.exception.SpatifyException;
import musique.modele.Admin;
import musique.modele.BlindTest;
import musique.modele.Chanson;
import musique.modele.Extrait;
import musique.modele.InvitationBlindTest;
import musique.modele.ListeLecture;
import musique.modele.ModeJeu;
import musique.modele.NiveauPlus;
import musique.modele.Recommandation;
import musique.modele.Regulier;
import musique.modele.ResultatBlindTest;
import musique.modele.Utilisateur;

/**
 * Logique métier de Spatify : comptes, amis, listes de lecture,
 * recommandations et écoutes. Vérifie les droits de chaque profil.
 * Aucun affichage ici : c'est le rôle de la console.
 */
public class Plateforme implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Pseudo du compte administrateur créé par défaut. */
    public static final String PSEUDO_ADMIN = "admin";
    /** Mot de passe du compte administrateur créé par défaut. */
    public static final String MOT_DE_PASSE_ADMIN = "admin";

    // transient : le catalogue n'est pas sauvegardé (il est relu depuis le CSV)
    private transient CatalogueChansons catalogue;
    // clé : pseudo en minuscules -> utilisateur (ordre d'inscription conservé)
    private final Map<String, Utilisateur> utilisateurs = new LinkedHashMap<>();
    private final List<ListeLecture> listes = new ArrayList<>();
    private final List<BlindTest> blindTests = new ArrayList<>();
    private final Map<Chanson, Integer> ecoutesGlobales = new HashMap<>();
    private final Random hasard = new Random();

    /**
     * Crée la plateforme avec son compte administrateur.
     * @param catalogue catalogue de chansons déjà chargé
     */
    public Plateforme(CatalogueChansons catalogue) {
        this.catalogue = catalogue;
        utilisateurs.put(PSEUDO_ADMIN, new Admin(PSEUDO_ADMIN, MOT_DE_PASSE_ADMIN));
    }

    /**
     * Catalogue de chansons de la plateforme.
     * @return le catalogue
     */
    public CatalogueChansons getCatalogue() { return catalogue; }

    // ===================== comptes =====================

    /**
     * Inscrit un nouveau membre.
     * @param pseudo     pseudo souhaité (unique, majuscules ignorées)
     * @param motDePasse mot de passe
     * @param niveauPlus vrai pour un profil NiveauPlus, faux pour Régulier
     * @return le nouvel utilisateur
     * @throws SpatifyException si le pseudo est vide, contient un espace ou est
     *                          déjà utilisé, ou si le mot de passe est vide
     */
    public Utilisateur inscrire(String pseudo, String motDePasse, boolean niveauPlus)
            throws SpatifyException {
        pseudo = pseudo.trim();
        if (pseudo.isEmpty() || contientUnEspace(pseudo)) {
            throw new SpatifyException("Le pseudo ne doit être ni vide ni contenir d'espace.");
        }
        if (motDePasse.isEmpty()) {
            throw new SpatifyException("Le mot de passe ne peut pas être vide.");
        }
        if (!pseudoDisponible(pseudo)) {
            throw new PseudoDejaUtiliseException(pseudo);
        }
        Utilisateur u = niveauPlus ? new NiveauPlus(pseudo, motDePasse)
                                   : new Regulier(pseudo, motDePasse);
        utilisateurs.put(pseudo.toLowerCase(), u);
        return u;
    }

    /**
     * L'utilisateur connecté.
     * @param pseudo     pseudo saisi
     * @param motDePasse mot de passe saisi
     * @return l'utilisateur connecté
     * @throws IdentifiantsInvalidesException si le pseudo ou le mot de passe est faux
     */
    public Utilisateur connecter(String pseudo, String motDePasse)
            throws IdentifiantsInvalidesException {
        Utilisateur u = utilisateurs.get(pseudo.trim().toLowerCase());
        if (u == null || !u.verifierMotDePasse(motDePasse)) {
            throw new IdentifiantsInvalidesException();
        }
        return u;
    }

    /**
     * Indique si un pseudo est libre (majuscules ignorées : « Alice » et « alice »
     * sont le même pseudo).
     * @param pseudo pseudo souhaité
     * @return vrai si aucun membre n'utilise déjà ce pseudo
     */
    public boolean pseudoDisponible(String pseudo) {
        return !utilisateurs.containsKey(pseudo.trim().toLowerCase());
    }

    /**
     * Indique si un texte contient un caractère d'espacement (espace, tabulation...).
     * @param texte texte à examiner
     * @return vrai s'il contient au moins un espace
     */
    private static boolean contientUnEspace(String texte) {
        for (int i = 0; i < texte.length(); i++) {
            if (Character.isWhitespace(texte.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Désinscrit un membre : il quitte les listes d'amis, ses listes
     * de lecture sont supprimées et il est désabonné des autres.
     * Un membre peut se désinscrire lui-même ; l'admin peut désinscrire n'importe qui.
     * @param demandeur utilisateur connecté qui demande la désinscription
     * @param u         membre à désinscrire
     * @throws ActionInterditeException si le demandeur n'en a pas le droit,
     *                                  ou pour le compte administrateur
     */
    public void desinscrire(Utilisateur demandeur, Utilisateur u) throws ActionInterditeException {
        if (!demandeur.peutSupprimerCompte(u)) {
            throw new ActionInterditeException("Vous ne pouvez supprimer que votre propre compte.");
        }
        if (!u.estSupprimable()) {
            throw new ActionInterditeException("Le compte administrateur ne peut pas être supprimé.");
        }
        for (Utilisateur ami : new ArrayList<>(u.getAmis())) {
            u.retirerAmi(ami);
        }
        // on ne retire pas d'élément d'une liste pendant qu'on la parcourt avec for :
        // on note d'abord les listes à supprimer, puis on les retire toutes ensemble
        List<ListeLecture> aSupprimer = new ArrayList<>();
        for (ListeLecture liste : listes) {
            if (liste.getProprietaire() == u) {
                aSupprimer.add(liste);
            } else {
                liste.desabonner(u);
            }
        }
        listes.removeAll(aSupprimer);
        List<BlindTest> sesBlindTests = new ArrayList<>();
        for (BlindTest bt : blindTests) {
            if (bt.getCreateur() == u) {
                sesBlindTests.add(bt);
            } else {
                bt.oublier(u);
            }
        }
        blindTests.removeAll(sesBlindTests);
        utilisateurs.remove(u.getPseudo().toLowerCase());
    }

    /**
     * L'utilisateur, ou null s'il n'existe pas.
     * @param pseudo pseudo cherché (majuscules ignorées)
     * @return l'utilisateur, ou null s'il n'existe pas
     */
    public Utilisateur trouverUtilisateur(String pseudo) {
        return utilisateurs.get(pseudo.trim().toLowerCase());
    }

    /**
     * Tous les utilisateurs, par ordre d'inscription.
     * @return tous les utilisateurs, par ordre d'inscription
     */
    public List<Utilisateur> getUtilisateurs() {
        return new ArrayList<>(utilisateurs.values());
    }

    /**
     * Liste les membres dont un utilisateur peut consulter la fiche.
     * @param u utilisateur connecté
     * @return lui-même et ses amis (NiveauPlus), lui seul (Régulier), tout le monde (Admin)
     */
    public List<Utilisateur> fichesConsultables(Utilisateur u) {
        List<Utilisateur> resultat = new ArrayList<>();
        for (Utilisateur v : utilisateurs.values()) {
            if (u.peutConsulterFiche(v)) {
                resultat.add(v);
            }
        }
        return resultat;
    }

    /**
     * Vérifie qu'un utilisateur a le droit de voir la fiche d'un autre.
     * @param demandeur utilisateur connecté
     * @param cible     utilisateur dont on veut la fiche
     * @throws ActionInterditeException si le profil du demandeur ne le permet pas
     */
    public void verifierConsultationFiche(Utilisateur demandeur, Utilisateur cible)
            throws ActionInterditeException {
        if (!demandeur.peutConsulterFiche(cible)) {
            throw new ActionInterditeException(
                "Votre profil ne vous permet pas de consulter la fiche de " + cible.getPseudo() + ".");
        }
    }

    // ===================== amis =====================

    /**
     * Ajoute un ami (effet réciproque, sans consentement).
     * @param u          utilisateur connecté
     * @param pseudoAmi  pseudo de l'ami à ajouter
     * @throws SpatifyException si le pseudo est inconnu, est le sien, ou déjà ami
     */
    public void ajouterAmi(Utilisateur u, String pseudoAmi) throws SpatifyException {
        Utilisateur ami = trouverUtilisateur(pseudoAmi);
        if (ami == null) {
            throw new SpatifyException("Utilisateur inconnu : " + pseudoAmi);
        }
        if (ami == u) {
            throw new SpatifyException("Vous ne pouvez pas vous ajouter vous-même.");
        }
        if (u.estAmiAvec(ami)) {
            throw new SpatifyException(ami.getPseudo() + " est déjà votre ami.");
        }
        u.ajouterAmi(ami);
    }

    /**
     * Retire un ami (effet réciproque). Les abonnements aux listes
     * collaboratives de l'ancien ami sont aussi retirés, dans les deux sens.
     * @param u   utilisateur connecté
     * @param ami ami à retirer
     */
    public void retirerAmi(Utilisateur u, Utilisateur ami) {
        u.retirerAmi(ami);
        for (ListeLecture liste : listes) {
            if (liste.getProprietaire() == ami) {
                liste.desabonner(u);
            } else if (liste.getProprietaire() == u) {
                liste.desabonner(ami);
            }
        }
    }

    // ===================== listes de lecture =====================

    /**
     * Crée une liste de lecture.
     * @param u             propriétaire
     * @param nom           nom de la liste
     * @param collaborative vrai pour une liste collaborative
     * @return la nouvelle liste
     * @throws SpatifyException si le nom est vide ou si le profil ne permet pas
     *                          de créer une liste collaborative
     */
    public ListeLecture creerListe(Utilisateur u, String nom, boolean collaborative)
            throws SpatifyException {
        if (nom.isBlank()) {
            throw new SpatifyException("Le nom de la liste ne peut pas être vide.");
        }
        if (collaborative && !u.peutCreerListeCollaborative()) {
            throw new ActionInterditeException(
                "Votre profil ne permet pas de créer de liste collaborative.");
        }
        ListeLecture liste = new ListeLecture(nom.trim(), u, collaborative);
        listes.add(liste);
        return liste;
    }

    /**
     * Les listes qu'il peut modifier : celles dont il est propriétaire ou abonné (toutes pour l'admin).
     * @param u utilisateur
     * @return les listes qu'il peut modifier : celles dont il est propriétaire
     *         ou abonné (toutes pour l'admin)
     */
    public List<ListeLecture> listesDe(Utilisateur u) {
        List<ListeLecture> resultat = new ArrayList<>();
        for (ListeLecture liste : listes) {
            if (u.peutModifier(liste)) {
                resultat.add(liste);
            }
        }
        return resultat;
    }

    /**
     * Les listes que u peut modifier et qui contiennent la chanson.
     * @param u       utilisateur
     * @param chanson chanson cherchée
     * @return les listes que u peut modifier et qui contiennent la chanson
     */
    public List<ListeLecture> listesContenant(Utilisateur u, Chanson chanson) {
        List<ListeLecture> resultat = new ArrayList<>();
        for (ListeLecture liste : listesDe(u)) {
            if (liste.contient(chanson)) {
                resultat.add(liste);
            }
        }
        return resultat;
    }

    /**
     * Les listes collaboratives auxquelles il peut s'abonner (celles de ses amis, ou toutes pour l'admin).
     * @param u utilisateur
     * @return les listes collaboratives auxquelles il peut s'abonner
     *         (celles de ses amis, ou toutes pour l'admin)
     */
    public List<ListeLecture> listesCollaborativesDisponibles(Utilisateur u) {
        List<ListeLecture> resultat = new ArrayList<>();
        for (ListeLecture liste : listes) {
            if (u.peutSAbonner(liste)) {
                resultat.add(liste);
            }
        }
        return resultat;
    }

    /**
     * Abonne un utilisateur à une liste collaborative.
     * @param u     utilisateur
     * @param liste liste visée
     * @throws ActionInterditeException si la liste n'est pas collaborative,
     *                                  si l'utilisateur en est déjà membre,
     *                                  ou s'il n'est pas ami du propriétaire
     */
    public void sAbonner(Utilisateur u, ListeLecture liste) throws ActionInterditeException {
        if (!liste.estCollaborative()) {
            throw new ActionInterditeException("Cette liste n'est pas collaborative.");
        }
        if (liste.estCoProprietaire(u)) {
            throw new ActionInterditeException("Vous êtes déjà membre de cette liste.");
        }
        if (!u.peutSAbonner(liste)) {
            throw new ActionInterditeException("Il faut être ami du propriétaire de la liste.");
        }
        liste.abonner(u);
    }

    /**
     * Désabonne un utilisateur d'une liste collaborative.
     * @param u     abonné
     * @param liste liste dont il se désabonne
     */
    public void seDesabonner(Utilisateur u, ListeLecture liste) {
        liste.desabonner(u);
    }

    /**
     * Supprime une liste de lecture.
     * @param u     utilisateur connecté
     * @param liste liste à supprimer
     * @throws ActionInterditeException si u n'en est ni le propriétaire ni l'admin
     */
    public void supprimerListe(Utilisateur u, ListeLecture liste) throws ActionInterditeException {
        if (!u.peutSupprimer(liste)) {
            throw new ActionInterditeException("Seul le propriétaire peut supprimer cette liste.");
        }
        listes.remove(liste);
    }

    /**
     * Ajoute une chanson à une liste.
     * @param u       utilisateur connecté
     * @param liste   liste visée
     * @param chanson chanson à ajouter
     * @return faux si la chanson y était déjà
     * @throws ActionInterditeException si u n'est pas (co-)propriétaire de la liste
     */
    public boolean ajouterALaListe(Utilisateur u, ListeLecture liste, Chanson chanson)
            throws ActionInterditeException {
        verifierModification(u, liste);
        return liste.ajouter(chanson);
    }

    /**
     * Retire une chanson d'une liste.
     * @param u       utilisateur connecté
     * @param liste   liste visée
     * @param chanson chanson à retirer
     * @return faux si la chanson n'y était pas
     * @throws ActionInterditeException si u n'est pas (co-)propriétaire de la liste
     */
    public boolean retirerDeLaListe(Utilisateur u, ListeLecture liste, Chanson chanson)
            throws ActionInterditeException {
        verifierModification(u, liste);
        return liste.retirer(chanson);
    }

    /**
     * @param u     utilisateur connecté
     * @param liste liste à modifier
     * @throws ActionInterditeException si u ne peut pas modifier la liste
     */
    private void verifierModification(Utilisateur u, ListeLecture liste)
            throws ActionInterditeException {
        if (!u.peutModifier(liste)) {
            throw new ActionInterditeException("Vous n'êtes pas (co-)propriétaire de cette liste.");
        }
    }

    // ===================== recommandations et écoute =====================

    /**
     * Ceux à qui il peut recommander : ses amis, ou tout le monde pour l'admin.
     * @param u utilisateur connecté
     * @return ceux à qui il peut recommander : ses amis, ou tout le monde pour l'admin
     */
    public List<Utilisateur> destinatairesPossibles(Utilisateur u) {
        List<Utilisateur> resultat = new ArrayList<>();
        for (Utilisateur v : utilisateurs.values()) {
            if (u.peutRecommanderA(v)) {
                resultat.add(v);
            }
        }
        return resultat;
    }

    /**
     * Recommande une chanson : le destinataire reçoit une notification.
     * @param u            expéditeur
     * @param destinataire destinataire
     * @param chanson      chanson recommandée
     * @throws ActionInterditeException si le profil ne permet pas de recommander,
     *                                  ou si le destinataire n'est pas un ami
     */
    public void recommander(Utilisateur u, Utilisateur destinataire, Chanson chanson)
            throws ActionInterditeException {
        if (!u.peutRecommander()) {
            throw new ActionInterditeException("Votre profil ne permet pas de recommander des chansons.");
        }
        if (!u.peutRecommanderA(destinataire)) {
            throw new ActionInterditeException("Vous ne pouvez recommander qu'à vos amis.");
        }
        destinataire.recevoirNotification(new Recommandation(u, chanson));
    }

    /**
     * Enregistre l'écoute d'une chanson et indique si une publicité doit d'abord être diffusée.
     * @param u       utilisateur qui écoute
     * @param chanson chanson écoutée
     * @return le message publicitaire à afficher avant les paroles, ou null s'il n'y en a pas
     */
    public String ecouter(Utilisateur u, Chanson chanson) {
        String publicite = null;
        if (u.subitPublicite()
                && Publicite.doitAfficher(u.getNbEcoutes(), u.getEcoutesSansPublicite())) {
            publicite = Publicite.messageAuHasard();
        }
        u.enregistrerEcoute(chanson, publicite != null);
        ecoutesGlobales.put(chanson, getNbEcoutesGlobales(chanson) + 1);
        return publicite;
    }

    // ===================== écoutes globales et tris (options) =====================

    /**
     * Nombre d'écoutes d'une chanson par tous les membres réunis.
     * @param chanson chanson
     * @return son nombre total d'écoutes sur la plateforme
     */
    public int getNbEcoutesGlobales(Chanson chanson) {
        Integer n = ecoutesGlobales.get(chanson);
        return n == null ? 0 : n;
    }

    /**
     * Les chansons écoutées au moins une fois, de la plus écoutée à la moins écoutée
     * (à égalité : par titre).
     * @return le classement
     */
    public List<Chanson> chansonsLesPlusEcoutees() {
        List<Chanson> classement = new ArrayList<>(ecoutesGlobales.keySet());
        classement.sort((a, b) -> {
            int difference = getNbEcoutesGlobales(b) - getNbEcoutesGlobales(a);
            return difference != 0 ? difference : Chanson.PAR_TITRE.compare(a, b);
        });
        return classement;
    }

    /**
     * Ordre « écoutes personnelles décroissantes » pour un utilisateur.
     * @param u utilisateur dont on compte les écoutes
     * @return le comparateur
     */
    public static Comparator<Chanson> parEcoutesPersonnelles(Utilisateur u) {
        return (a, b) -> u.getNbEcoutes(b) - u.getNbEcoutes(a);
    }

    /**
     * Ordre « nombre de recommandations reçues décroissant » pour un utilisateur.
     * @param u utilisateur dont on compte les recommandations reçues
     * @return le comparateur
     */
    public static Comparator<Chanson> parRecommandations(Utilisateur u) {
        return (a, b) -> u.getNbRecommandations(b) - u.getNbRecommandations(a);
    }

    // ===================== blind tests (option) =====================

    /**
     * Crée un blind test vide.
     * @param u              créateur
     * @param nom            nom du blind test
     * @param mode           mode de jeu
     * @param nbPropositions nombre de propositions par question (mode QCM, entre 2 et 8)
     * @return le blind test
     * @throws SpatifyException si le profil ne permet pas d'en créer, si le nom est vide
     *                          ou si le nombre de propositions est invalide
     */
    public BlindTest creerBlindTest(Utilisateur u, String nom, ModeJeu mode, int nbPropositions)
            throws SpatifyException {
        if (!u.peutCreerBlindTest()) {
            throw new ActionInterditeException("Votre profil ne permet pas de créer de blind test.");
        }
        if (nom.isBlank()) {
            throw new SpatifyException("Le nom du blind test ne peut pas être vide.");
        }
        if (mode == ModeJeu.QCM && (nbPropositions < 2 || nbPropositions > 8)) {
            throw new SpatifyException("Il faut entre 2 et 8 propositions par question.");
        }
        BlindTest bt = new BlindTest(nom.trim(), u, mode, nbPropositions);
        blindTests.add(bt);
        return bt;
    }

    /**
     * Ajoute un extrait de paroles à un blind test qui n'a pas encore été envoyé.
     * @param u       utilisateur connecté
     * @param bt      blind test
     * @param chanson chanson à faire deviner
     * @param texte   séquence de paroles montrée aux joueurs
     * @return faux si la chanson était déjà dans le blind test
     * @throws SpatifyException si u ne gère pas ce blind test, s'il est déjà envoyé,
     *                          ou si l'extrait est vide
     */
    public boolean ajouterExtrait(Utilisateur u, BlindTest bt, Chanson chanson, String texte)
            throws SpatifyException {
        verifierModifiable(u, bt);
        if (texte.isBlank()) {
            throw new SpatifyException("L'extrait de paroles ne peut pas être vide.");
        }
        return bt.ajouterExtrait(new Extrait(chanson, texte.strip()));
    }

    /**
     * Retire un extrait d'un blind test qui n'a pas encore été envoyé.
     * @param u       utilisateur connecté
     * @param bt      blind test
     * @param extrait extrait à retirer
     * @throws SpatifyException si u ne gère pas ce blind test ou s'il est déjà envoyé
     */
    public void retirerExtrait(Utilisateur u, BlindTest bt, Extrait extrait) throws SpatifyException {
        verifierModifiable(u, bt);
        bt.retirerExtrait(extrait);
    }

    /**
     * @param u  utilisateur connecté
     * @param bt blind test à modifier
     * @throws ActionInterditeException si u ne le gère pas, ou s'il a déjà été envoyé
     */
    private void verifierModifiable(Utilisateur u, BlindTest bt) throws ActionInterditeException {
        if (!u.peutGerer(bt)) {
            throw new ActionInterditeException("Seul le créateur peut modifier ce blind test.");
        }
        if (bt.estVerrouille()) {
            throw new ActionInterditeException(
                "Ce blind test a déjà été envoyé : il ne peut plus être modifié.");
        }
    }

    /**
     * Invite un ami à un blind test. Dès la première invitation, le blind test est verrouillé.
     * L'invité reçoit une notification.
     * @param u      utilisateur connecté (créateur)
     * @param bt     blind test
     * @param invite membre invité
     * @throws SpatifyException si u ne gère pas ce blind test, si le blind test est vide,
     *                          si l'invité n'est pas un ami, est le créateur ou est déjà invité
     */
    public void inviter(Utilisateur u, BlindTest bt, Utilisateur invite) throws SpatifyException {
        if (!u.peutGerer(bt)) {
            throw new ActionInterditeException("Seul le créateur peut inviter à ce blind test.");
        }
        if (bt.getExtraits().isEmpty()) {
            throw new SpatifyException("Ajoutez au moins un extrait avant d'inviter.");
        }
        if (invite == bt.getCreateur()) {
            throw new SpatifyException("Le créateur ne joue pas à son propre blind test.");
        }
        if (bt.estInvite(invite)) {
            throw new SpatifyException(invite.getPseudo() + " est déjà invité.");
        }
        if (!u.peutInviter(invite)) {
            throw new ActionInterditeException("Vous ne pouvez inviter que vos amis.");
        }
        bt.inviter(invite);
        invite.recevoirNotification(new InvitationBlindTest(bt.getCreateur(), bt));
    }

    /**
     * Les membres qu'un utilisateur peut encore inviter à un blind test.
     * @param u  utilisateur connecté
     * @param bt blind test
     * @return ses amis (tout le monde pour l'admin), sauf le créateur et les déjà invités
     */
    public List<Utilisateur> invitablesA(Utilisateur u, BlindTest bt) {
        List<Utilisateur> resultat = new ArrayList<>();
        for (Utilisateur v : utilisateurs.values()) {
            if (v != bt.getCreateur() && !bt.estInvite(v) && u.peutInviter(v)) {
                resultat.add(v);
            }
        }
        return resultat;
    }

    /**
     * Les blind tests qu'un utilisateur gère.
     * @param u utilisateur
     * @return ceux qu'il a créés (tous pour l'admin)
     */
    public List<BlindTest> blindTestsGeres(Utilisateur u) {
        List<BlindTest> resultat = new ArrayList<>();
        for (BlindTest bt : blindTests) {
            if (u.peutGerer(bt)) {
                resultat.add(bt);
            }
        }
        return resultat;
    }

    /**
     * Les blind tests auxquels un utilisateur est invité.
     * @param u utilisateur
     * @return les blind tests où il est invité
     */
    public List<BlindTest> blindTestsInvitations(Utilisateur u) {
        List<BlindTest> resultat = new ArrayList<>();
        for (BlindTest bt : blindTests) {
            if (bt.estInvite(u)) {
                resultat.add(bt);
            }
        }
        return resultat;
    }

    /**
     * Commence une partie : seuls les invités jouent, et une seule fois.
     * @param u  joueur
     * @param bt blind test
     * @return la partie, prête à poser la première question
     * @throws SpatifyException si u n'est pas invité ou a déjà joué
     */
    public PartieBlindTest commencerPartie(Utilisateur u, BlindTest bt) throws SpatifyException {
        if (!bt.estInvite(u)) {
            throw new ActionInterditeException("Vous n'êtes pas invité à ce blind test.");
        }
        if (bt.aJoue(u)) {
            throw new SpatifyException("Vous avez déjà joué à ce blind test.");
        }
        return new PartieBlindTest(bt, u, catalogue, hasard);
    }

    /**
     * Enregistre le score d'une partie terminée et prévient le créateur et les
     * autres participants qui ont déjà joué.
     * @param partie partie terminée
     * @throws SpatifyException si la partie n'est pas terminée ou a déjà été enregistrée
     */
    public void terminerPartie(PartieBlindTest partie) throws SpatifyException {
        BlindTest bt = partie.getBlindTest();
        Utilisateur joueur = partie.getJoueur();
        if (!partie.estTerminee()) {
            throw new SpatifyException("La partie n'est pas terminée.");
        }
        if (bt.aJoue(joueur)) {
            throw new SpatifyException("Ce score a déjà été enregistré.");
        }
        List<Utilisateur> aPrevenir = new ArrayList<>();
        aPrevenir.add(bt.getCreateur());
        for (Map.Entry<Utilisateur, Integer> resultat : bt.getResultats()) {
            aPrevenir.add(resultat.getKey());   // participants ayant déjà joué
        }
        bt.enregistrerScore(joueur, partie.getScore());
        for (Utilisateur v : aPrevenir) {
            v.recevoirNotification(new ResultatBlindTest(joueur, bt, partie.getScore()));
        }
    }

    // ===================== sauvegarde (option) =====================

    /**
     * Rattache le catalogue après un chargement depuis une sauvegarde
     * (le catalogue n'est pas sauvegardé, il est relu depuis le CSV).
     * @param catalogue catalogue chargé
     */
    void setCatalogue(CatalogueChansons catalogue) {
        this.catalogue = catalogue;
    }
}
