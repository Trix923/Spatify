package musique.console;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import musique.exception.SpatifyException;
import musique.modele.Chanson;
import musique.modele.ListeLecture;
import musique.modele.Notification;
import musique.modele.Recommandation;
import musique.modele.Utilisateur;
import musique.service.Plateforme;

/**
 * Interface en mode console : menus, saisies et affichages.
 * Toute la logique (droits, règles) est déléguée à {@link Plateforme}.
 */
public class Console {

    private final Plateforme plateforme;
    private final Scanner scanner = new Scanner(System.in);
    private final Pagination pagination = new Pagination(scanner);
    private Utilisateur connecte = null;

    /**
     * Crée la console.
     * @param plateforme la plateforme à piloter
     */
    public Console(Plateforme plateforme) {
        this.plateforme = plateforme;
    }

    /** Lance la boucle principale, jusqu'à ce que l'utilisateur quitte. */
    public void demarrer() {
        System.out.println("=== Bienvenue sur Spatify ===");
        boolean continuer = true;
        while (continuer) {
            if (connecte == null) {
                continuer = menuAccueil();
            } else {
                menuPrincipal();
            }
        }
        System.out.println("À bientôt !");
    }

    // ===================== saisies =====================

    private String lire(String question) {
        System.out.print(question);
        if (!scanner.hasNextLine()) {
            System.exit(0);   // entrée fermée : on quitte proprement
        }
        return scanner.nextLine().trim();
    }

    private int lireChoix(String question) {
        String saisie = lire(question);
        try {
            return Integer.parseInt(saisie);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ===================== accueil (non connecté) =====================

    /**
     * Faux si l'utilisateur veut quitter l'application.
     * @return faux si l'utilisateur veut quitter l'application
     */
    private boolean menuAccueil() {
        System.out.println("\n1. S'inscrire\n2. Se connecter\n0. Quitter");
        switch (lireChoix("Votre choix : ")) {
            case 1 -> inscription();
            case 2 -> connexion();
            case 0 -> { return false; }
            default -> System.out.println("Choix invalide.");
        }
        return true;
    }

    private void inscription() {
        String pseudo = lire("Pseudo : ");
        if (!plateforme.pseudoDisponible(pseudo)) {
            System.out.println("Le pseudo « " + pseudo + " » est déjà utilisé, choisissez-en un autre.");
            return;
        }
        String motDePasse = lire("Mot de passe : ");
        int type = lireChoix("Profil (1 = NiveauPlus, 2 = Régulier) : ");
        if (type != 1 && type != 2) {
            System.out.println("Profil invalide, inscription annulée.");
            return;
        }
        try {
            Utilisateur u = plateforme.inscrire(pseudo, motDePasse, type == 1);
            System.out.println("Inscription réussie : " + u);
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void connexion() {
        String pseudo = lire("Pseudo : ");
        String motDePasse = lire("Mot de passe : ");
        try {
            connecte = plateforme.connecter(pseudo, motDePasse);
            System.out.println("Bonjour " + connecte + " !");
            afficherNouvellesNotifications();
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    /** Affiche les recommandations pas encore lues, puis les marque comme lues. */
    private void afficherNouvellesNotifications() {
        int nouvelles = connecte.getNbNotificationsNonLues();
        if (nouvelles == 0) {
            return;
        }
        System.out.println("Vous avez " + nouvelles + " nouvelle(s) notification(s) :");
        for (Notification n : connecte.getNotifications()) {
            if (!n.estLue()) {
                System.out.println("  - " + n);
                n.marquerLue();
            }
        }
        System.out.println("(Les blind tests se jouent dans la version graphique.)");
    }

    // ===================== menu principal (connecté) =====================

    private void menuPrincipal() {
        System.out.println("\n=== Menu de " + connecte.getPseudo() + " ===");
        System.out.println("1. Consulter une fiche");
        System.out.println("2. Gérer mes amis");
        System.out.println("3. Rechercher une chanson par titre");
        System.out.println("4. Parcourir les chansons d'un artiste");
        System.out.println("5. Mes listes de lecture");
        System.out.println("6. Listes collaboratives disponibles");
        System.out.println("7. Lecture en cours");
        System.out.println("8. Mes recommandations reçues");
        System.out.println("9. Me désinscrire");
        if (connecte.peutGererLesComptes()) {
            System.out.println("10. Supprimer un compte (admin)");
        }
        System.out.println("0. Se déconnecter");
        switch (lireChoix("Votre choix : ")) {
            case 1 -> consulterFiche();
            case 2 -> menuAmis();
            case 3 -> rechercherParTitre();
            case 4 -> parcourirArtiste();
            case 5 -> menuListes();
            case 6 -> listesCollaboratives();
            case 7 -> parcourirChansons("Lecture en cours", connecte.getLectureEnCours());
            case 8 -> recommandationsRecues();
            case 9 -> desinscription();
            case 10 -> {
                if (connecte.peutGererLesComptes()) {
                    supprimerCompte();
                } else {
                    System.out.println("Choix invalide.");
                }
            }
            case 0 -> deconnexion();
            default -> System.out.println("Choix invalide.");
        }
    }

    private void deconnexion() {
        connecte.viderLectureEnCours();
        System.out.println("Au revoir " + connecte.getPseudo() + ".");
        connecte = null;
    }

    private void desinscription() {
        if (!lire("Confirmer la désinscription (o/n) : ").equalsIgnoreCase("o")) {
            return;
        }
        try {
            plateforme.desinscrire(connecte, connecte);
            System.out.println("Compte supprimé.");
            connecte = null;
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void supprimerCompte() {
        Utilisateur cible = plateforme.trouverUtilisateur(lire("Pseudo du compte à supprimer : "));
        if (cible == null) {
            System.out.println("Utilisateur inconnu.");
            return;
        }
        try {
            plateforme.desinscrire(connecte, cible);
            System.out.println("Compte " + cible.getPseudo() + " supprimé.");
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    // ===================== fiches =====================

    /** Propose les fiches que le profil connecté a le droit de voir, puis affiche celle choisie. */
    private void consulterFiche() {
        Utilisateur cible = pagination.choisir("Fiches que vous pouvez consulter",
            plateforme.fichesConsultables(connecte));
        if (cible != null) {
            consulterFiche(cible);
        }
    }

    /** Affiche la fiche de cible si le profil connecté en a le droit. */
    private void consulterFiche(Utilisateur cible) {
        try {
            plateforme.verifierConsultationFiche(connecte, cible);
            afficherFiche(cible);
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void afficherFiche(Utilisateur u) {
        System.out.println("\n--- Fiche de " + u.getPseudo() + " ---");
        System.out.println("Profil : " + u.getType());
        System.out.println("Écoutes : " + u.getNbEcoutes());
        StringBuilder amis = new StringBuilder();
        for (Utilisateur ami : u.getAmis()) {
            if (amis.length() > 0) {
                amis.append(", ");
            }
            amis.append(ami.getPseudo());
        }
        System.out.println("Amis (" + u.getAmis().size() + ") : " + amis);
        int possedees = 0;
        int abonnements = 0;
        for (ListeLecture liste : plateforme.listesDe(u)) {
            if (liste.getProprietaire() == u) {
                possedees++;
            } else if (liste.getAbonnes().contains(u)) {
                abonnements++;
            }
        }
        System.out.println("Listes de lecture : " + possedees + " créée(s), "
            + abonnements + " abonnement(s)");
    }

    // ===================== amis =====================

    private void menuAmis() {
        System.out.println("\n1. Voir mes amis\n2. Ajouter un ami\n3. Retirer un ami\n0. Retour");
        switch (lireChoix("Votre choix : ")) {
            case 1 -> {
                Utilisateur ami = pagination.choisir("Mes amis (choisir = voir sa fiche)",
                    new ArrayList<>(connecte.getAmis()));
                if (ami != null) {
                    consulterFiche(ami);
                }
            }
            case 2 -> {
                try {
                    plateforme.ajouterAmi(connecte, lire("Pseudo de l'ami : "));
                    System.out.println("Ami ajouté.");
                } catch (SpatifyException e) {
                    System.out.println("Erreur : " + e.getMessage());
                }
            }
            case 3 -> {
                Utilisateur ami = pagination.choisir("Ami à retirer",
                    new ArrayList<>(connecte.getAmis()));
                if (ami != null) {
                    plateforme.retirerAmi(connecte, ami);
                    System.out.println(ami.getPseudo() + " n'est plus votre ami.");
                }
            }
            case 0 -> { }
            default -> System.out.println("Choix invalide.");
        }
    }

    // ===================== recherche de chansons =====================

    private void rechercherParTitre() {
        String titre = lire("Titre exact : ");
        List<Chanson> resultats = plateforme.getCatalogue().rechercherParTitre(titre);
        if (resultats.isEmpty()) {
            System.out.println("Aucune chanson ne porte ce titre.");
            return;
        }
        parcourirChansons("Résultats pour « " + titre + " »", resultats);
    }

    private void parcourirArtiste() {
        String nom = lire("Nom de l'artiste (vide = liste des artistes) : ");
        if (nom.isEmpty()) {
            nom = pagination.choisir("Artistes", plateforme.getCatalogue().getArtistes());
            if (nom == null) {
                return;
            }
        }
        List<Chanson> chansons = plateforme.getCatalogue().chansonsDe(nom);
        if (chansons.isEmpty()) {
            System.out.println("Artiste inconnu.");
            return;
        }
        parcourirChansons("Chansons de " + nom, chansons);
    }

    /**
     * Parcourt une liste de chansons (ordre d'ajout, ou par titre avec la commande t) ;
     * la chanson choisie ouvre le menu d'actions.
     */
    private void parcourirChansons(String titre, List<Chanson> chansons) {
        Chanson chanson = pagination.choisir(titre, chansons, Chanson.PAR_TITRE, "titre");
        if (chanson != null) {
            actionsChanson(chanson);
        }
    }

    // ===================== actions sur une chanson =====================

    private void actionsChanson(Chanson chanson) {
        while (true) {
            System.out.println("\n>>> " + chanson);
            System.out.println("1. Écouter (afficher les paroles)");
            System.out.println("2. Ajouter à une de mes listes");
            System.out.println("3. Retirer d'une de mes listes");
            System.out.println("4. Recommander à un ami");
            System.out.println("0. Retour");
            try {
                switch (lireChoix("Votre choix : ")) {
                    case 1 -> ecouter(chanson);
                    case 2 -> ajouterAUneListe(chanson);
                    case 3 -> retirerDUneListe(chanson);
                    case 4 -> recommander(chanson);
                    case 0 -> { return; }
                    default -> System.out.println("Choix invalide.");
                }
            } catch (SpatifyException e) {
                System.out.println("Erreur : " + e.getMessage());
            }
        }
    }

    private void ecouter(Chanson chanson) {
        String publicite = plateforme.ecouter(connecte, chanson);
        if (publicite != null) {
            System.out.println("\n[PUBLICITÉ] " + publicite);
            lire("(Appuyez sur Entrée pour passer la publicité...)");
        }
        System.out.println("\n♪ " + chanson + " ♪\n");
        System.out.println(chanson.getParoles());
    }

    private void ajouterAUneListe(Chanson chanson) throws SpatifyException {
        ListeLecture liste = pagination.choisir("Ajouter à quelle liste ?", plateforme.listesDe(connecte));
        if (liste == null) {
            return;
        }
        if (plateforme.ajouterALaListe(connecte, liste, chanson)) {
            System.out.println("Ajoutée à « " + liste.getNom() + " ».");
        } else {
            System.out.println("Cette chanson est déjà dans la liste.");
        }
    }

    private void retirerDUneListe(Chanson chanson) throws SpatifyException {
        ListeLecture liste = pagination.choisir("Retirer de quelle liste ?",
            plateforme.listesContenant(connecte, chanson));
        if (liste != null && plateforme.retirerDeLaListe(connecte, liste, chanson)) {
            System.out.println("Retirée de « " + liste.getNom() + " ».");
        }
    }

    private void recommander(Chanson chanson) throws SpatifyException {
        if (!connecte.peutRecommander()) {
            System.out.println("Votre profil ne permet pas de recommander des chansons.");
            return;
        }
        Utilisateur ami = pagination.choisir("Recommander à", plateforme.destinatairesPossibles(connecte));
        if (ami != null) {
            plateforme.recommander(connecte, ami, chanson);
            System.out.println("Recommandation envoyée à " + ami.getPseudo() + ".");
        }
    }

    // ===================== listes de lecture =====================

    private void menuListes() {
        System.out.println("\n1. Ouvrir une de mes listes\n2. Créer une liste\n0. Retour");
        switch (lireChoix("Votre choix : ")) {
            case 1 -> {
                ListeLecture liste = pagination.choisir("Mes listes", plateforme.listesDe(connecte));
                if (liste != null) {
                    ouvrirListe(liste);
                }
            }
            case 2 -> creerListe();
            case 0 -> { }
            default -> System.out.println("Choix invalide.");
        }
    }

    private void creerListe() {
        String nom = lire("Nom de la liste : ");
        boolean collaborative = false;
        if (connecte.peutCreerListeCollaborative()) {
            collaborative = lire("Collaborative (o/n) : ").equalsIgnoreCase("o");
        }
        try {
            ListeLecture liste = plateforme.creerListe(connecte, nom, collaborative);
            System.out.println("Liste créée : " + liste);
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void ouvrirListe(ListeLecture liste) {
        while (true) {
            System.out.println("\n=== " + liste + " ===");
            boolean peutSupprimer = connecte.peutSupprimer(liste);
            boolean abonne = liste.getAbonnes().contains(connecte);
            System.out.println("1. Parcourir les chansons");
            if (peutSupprimer) {
                System.out.println("2. Supprimer la liste");
            } else if (abonne) {
                System.out.println("2. Me désabonner");
            }
            System.out.println("0. Retour");
            switch (lireChoix("Votre choix : ")) {
                case 1 -> parcourirChansons(liste.getNom(), liste.getChansons());
                case 2 -> {
                    if ((peutSupprimer || abonne) && supprimerOuQuitter(liste, peutSupprimer)) {
                        return;
                    }
                }
                case 0 -> { return; }
                default -> System.out.println("Choix invalide.");
            }
        }
    }

    /**
     * Supprime la liste, ou s'en désabonne.
     * @param supprimer vrai pour supprimer, faux pour se désabonner
     * @return vrai si l'opération a réussi (on quitte alors le menu de la liste)
     */
    private boolean supprimerOuQuitter(ListeLecture liste, boolean supprimer) {
        try {
            if (supprimer) {
                plateforme.supprimerListe(connecte, liste);
                System.out.println("Liste supprimée.");
            } else {
                plateforme.seDesabonner(connecte, liste);
                System.out.println("Désabonné de la liste.");
            }
            return true;
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
            return false;
        }
    }

    private void listesCollaboratives() {
        ListeLecture liste = pagination.choisir("Listes collaboratives disponibles (choisir = s'abonner)",
            plateforme.listesCollaborativesDisponibles(connecte));
        if (liste == null) {
            return;
        }
        try {
            plateforme.sAbonner(connecte, liste);
            System.out.println("Vous êtes abonné à « " + liste.getNom() + " ».");
        } catch (SpatifyException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    // ===================== notifications =====================

    private void recommandationsRecues() {
        List<Recommandation> toutes = connecte.getRecommandations();
        Recommandation choisie = pagination.choisir("Mes recommandations reçues", toutes);
        for (Recommandation n : toutes) {
            n.marquerLue();
        }
        if (choisie != null) {
            actionsChanson(choisie.getChanson());
        }
    }
}
