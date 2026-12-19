package musique.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import musique.exception.SpatifyException;
import musique.modele.Chanson;
import musique.modele.Notification;
import musique.modele.Recommandation;
import musique.modele.Utilisateur;
import musique.service.Plateforme;

/**
 * Écran affiché une fois connecté : barre latérale de navigation à gauche,
 * vue choisie au centre.
 */
public class EcranPrincipal extends JPanel {

    private final FenetreSpatify fenetre;
    private final Plateforme plateforme;
    private final Utilisateur connecte;

    private final CardLayout cartes = new CardLayout();
    private final JPanel centre = new JPanel(cartes);
    private final Map<String, Vue> vues = new LinkedHashMap<>();
    private final Map<String, ElementMenu> menu = new LinkedHashMap<>();
    private String vueCourante;

    /**
     * Crée l'écran principal.
     * @param fenetre    fenêtre de l'application
     * @param plateforme plateforme
     * @param connecte   utilisateur connecté
     */
    public EcranPrincipal(FenetreSpatify fenetre, Plateforme plateforme, Utilisateur connecte) {
        super(new BorderLayout());
        this.fenetre = fenetre;
        this.plateforme = plateforme;
        this.connecte = connecte;

        ajouterVue("recherche", "Rechercher", new VueRecherche(this));
        ajouterVue("artistes", "Artistes", new VueArtistes(this));
        ajouterVue("classement", "Les plus écoutées", new VueClassement(this));
        ajouterVue("listes", "Mes listes", new VueListes(this));
        ajouterVue("rejoindre", "Listes à rejoindre", new VueListesARejoindre(this));
        ajouterVue("lecture", "Lecture en cours", new VueLectureEnCours(this));
        ajouterVue("recommandations", "Recommandations", new VueRecommandations(this));
        ajouterVue("blindtests", "Blind tests", new VueBlindTests(this));
        ajouterVue("amis", "Amis", new VueAmis(this));
        ajouterVue("fiches", "Fiches", new VueFiches(this));
        if (connecte.peutGererLesComptes()) {
            ajouterVue("comptes", "Comptes", new VueComptes(this));
        }

        centre.setBackground(Theme.FOND);
        add(barreLaterale(), BorderLayout.WEST);
        add(centre, BorderLayout.CENTER);
    }

    private void ajouterVue(String cle, String libelle, Vue vue) {
        vues.put(cle, vue);
        centre.add(vue, cle);
        menu.put(cle, new ElementMenu(cle, libelle));
    }

    private JPanel barreLaterale() {
        JPanel barre = new JPanel(new BorderLayout());
        barre.setBackground(Theme.LATERAL);
        barre.setPreferredSize(new Dimension(230, 0));

        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        haut.setBorder(BorderFactory.createEmptyBorder(22, 14, 10, 14));
        JLabel logo = new JLabel("Spatify");
        logo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        logo.setForeground(Color.WHITE);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 10, 18, 0));
        haut.add(logo);
        for (ElementMenu element : menu.values()) {
            haut.add(element);
            haut.add(Box.createVerticalStrut(2));
        }

        // carte de l'utilisateur, en bas
        JPanel bas = new JPanel();
        bas.setOpaque(false);
        bas.setLayout(new BoxLayout(bas, BoxLayout.Y_AXIS));
        bas.setBorder(BorderFactory.createEmptyBorder(10, 24, 20, 24));
        JLabel pseudo = new JLabel(connecte.getPseudo());
        pseudo.setFont(Theme.SOUS_TITRE);
        pseudo.setForeground(Color.WHITE);
        JLabel type = new JLabel("Profil " + connecte.getType());
        type.setFont(Theme.PETIT);
        type.setForeground(new Color(0xA9A4C8));
        JButton deconnexion = Theme.boutonSecondaire("Se déconnecter");
        deconnexion.addActionListener(e -> deconnecter());
        JButton desinscription = new JButton("Me désinscrire");
        desinscription.setFont(Theme.PETIT);
        desinscription.setForeground(new Color(0xA9A4C8));
        desinscription.setContentAreaFilled(false);
        desinscription.setBorderPainted(false);
        desinscription.setFocusPainted(false);
        desinscription.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        desinscription.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        desinscription.addActionListener(e -> desinscrire());
        bas.add(pseudo);
        bas.add(type);
        bas.add(Box.createVerticalStrut(10));
        bas.add(deconnexion);
        bas.add(desinscription);
        JLabel sauvegarde = new JLabel("<html>Données enregistrées<br>à la fermeture</html>");
        sauvegarde.setFont(Theme.PETIT.deriveFont(10f));
        sauvegarde.setForeground(new Color(0x77729A));
        sauvegarde.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        bas.add(sauvegarde);

        barre.add(haut, BorderLayout.NORTH);
        barre.add(bas, BorderLayout.SOUTH);
        return barre;
    }

    /** Premier affichage après la connexion : notifications puis vue Rechercher. */
    void accueillir() {
        afficher("recherche");
        List<Notification> nouvelles = new ArrayList<>();
        for (Notification n : connecte.getNotifications()) {
            if (!n.estLue()) {
                nouvelles.add(n);
            }
        }
        if (!nouvelles.isEmpty()) {
            StringBuilder texte = new StringBuilder("Vous avez " + nouvelles.size()
                + " nouvelle(s) notification(s) :\n\n");
            for (Notification n : nouvelles) {
                texte.append("•  ").append(n).append('\n');
            }
            texte.append("\nRetrouvez-les dans « Recommandations » et « Blind tests ».");
            // invokeLater : le message s'affiche une fois la fenêtre dessinée
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, texte.toString(),
                "Bienvenue " + connecte.getPseudo(), JOptionPane.INFORMATION_MESSAGE));
        }
    }

    /**
     * Affiche une vue et met à jour ses données.
     * @param cle identifiant de la vue (« recherche », « listes »...)
     */
    public void afficher(String cle) {
        vueCourante = cle;
        vues.get(cle).rafraichir();
        cartes.show(centre, cle);
        mettreAJourMenu();
    }

    /**
     * Ouvre la fenêtre d'une chanson ; à sa fermeture, la vue courante est rafraîchie
     * (la chanson a pu être ajoutée à une liste, retirée...).
     * @param chanson chanson à ouvrir
     */
    public void ouvrirChanson(Chanson chanson) {
        new DialogueChanson(this, plateforme, connecte, chanson).setVisible(true);
        afficher(vueCourante);
    }

    /**
     * Affiche la fiche d'un membre dans la vue Fiches.
     * @param u membre dont on veut la fiche
     */
    public void montrerFiche(Utilisateur u) {
        afficher("fiches");
        ((VueFiches) vues.get("fiches")).selectionner(u);
    }

    /**
     * Affiche une erreur dans une petite fenêtre.
     * @param e exception dont le message explique l'erreur
     */
    public void erreur(SpatifyException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Action impossible",
            JOptionPane.ERROR_MESSAGE);
    }

    /** Met à jour la sélection et le compteur de notifications dans le menu. */
    void mettreAJourMenu() {
        for (ElementMenu element : menu.values()) {
            element.repaint();
        }
        int recos = 0;
        int blindTests = 0;
        for (Notification n : connecte.getNotifications()) {
            if (!n.estLue()) {
                if (n instanceof Recommandation) {
                    recos++;
                } else {
                    blindTests++;   // invitation ou nouveau résultat
                }
            }
        }
        menu.get("recommandations").setText(recos > 0 ? "Recommandations  (" + recos + ")" : "Recommandations");
        menu.get("blindtests").setText(blindTests > 0 ? "Blind tests  (" + blindTests + ")" : "Blind tests");
    }

    private void deconnecter() {
        connecte.viderLectureEnCours();
        fenetre.deconnecter();
    }

    private void desinscrire() {
        int reponse = JOptionPane.showConfirmDialog(this,
            "Supprimer définitivement le compte « " + connecte.getPseudo() + " » ?",
            "Désinscription", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (reponse != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            plateforme.desinscrire(connecte, connecte);
            fenetre.deconnecter();
        } catch (SpatifyException e) {
            erreur(e);
        }
    }

    /**
     * Plateforme de l'application.
     * @return la plateforme
     */
    public Plateforme getPlateforme() {
        return plateforme;
    }

    /**
     * Utilisateur de la session.
     * @return l'utilisateur connecté
     */
    public Utilisateur getConnecte() {
        return connecte;
    }

    /** Un élément cliquable de la barre latérale, surligné quand sa vue est affichée. */
    private class ElementMenu extends JLabel {

        private final String cle;
        private boolean survol = false;

        ElementMenu(String cle, String libelle) {
            super(libelle);
            this.cle = cle;
            setFont(Theme.NORMAL.deriveFont(Font.BOLD));
            setForeground(Theme.TEXTE_CLAIR);
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    afficher(ElementMenu.this.cle);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    survol = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    survol = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            boolean actif = cle.equals(vueCourante);
            setBackground(actif ? Theme.LATERAL_SELECTION
                                : survol ? new Color(0x29253F) : Theme.LATERAL);
            setForeground(actif ? Color.WHITE : Theme.TEXTE_CLAIR);
            super.paintComponent(g);
        }
    }
}
