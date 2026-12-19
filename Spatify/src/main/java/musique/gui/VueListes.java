package musique.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import musique.exception.SpatifyException;
import musique.modele.ListeLecture;
import musique.modele.Utilisateur;

/** Les listes de lecture de l'utilisateur (créées ou rejointes) et leur contenu. */
public class VueListes extends Vue {

    private final DefaultListModel<ListeLecture> modele = new DefaultListModel<>();
    private final JList<ListeLecture> listes = Theme.liste();
    private final JLabel nom = new JLabel(" ");
    private final JLabel details = Theme.discret(" ");
    private final JButton supprimer = Theme.boutonDanger("Supprimer la liste");
    private final JButton desabonner = Theme.boutonSecondaire("Me désabonner");
    private final TableChansons chansons;

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueListes(EcranPrincipal ecran) {
        super(ecran, "Mes listes de lecture");
        chansons = new TableChansons(ecran);
        listes.setModel(modele);
        listes.setCellRenderer(Theme.rendu(ListeLecture::getNom,
            l -> (l.estCollaborative() ? "Collaborative" : "Privée") + " · "
                 + l.getProprietaire().getPseudo() + " · " + l.taille() + " chanson(s)"));
        listes.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherListe();
            }
        });

        JButton nouvelle = Theme.bouton("Nouvelle liste");
        nouvelle.addActionListener(e -> creerListe());
        supprimer.addActionListener(e -> supprimerOuQuitter(true));
        desabonner.addActionListener(e -> supprimerOuQuitter(false));

        JPanel gauche = new JPanel(new BorderLayout(0, 8));
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(300, 0));
        gauche.add(Theme.defilement(listes), BorderLayout.CENTER);
        gauche.add(nouvelle, BorderLayout.SOUTH);

        nom.setFont(Theme.SOUS_TITRE);
        nom.setForeground(Theme.ACCENT);
        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(nom);
        textes.add(details);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(desabonner);
        boutons.add(supprimer);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(textes, BorderLayout.CENTER);
        entete.add(boutons, BorderLayout.EAST);

        JPanel droite = new JPanel(new BorderLayout(0, 10));
        droite.setOpaque(false);
        droite.add(entete, BorderLayout.NORTH);
        droite.add(chansons, BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(18, 0));
        contenu.setOpaque(false);
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(droite, BorderLayout.CENTER);
        setContenu(contenu);
    }

    @Override
    public void rafraichir() {
        ListeLecture selection = listes.getSelectedValue();
        List<ListeLecture> toutes = plateforme().listesDe(connecte());
        modele.clear();
        modele.addAll(toutes);
        setSousTitre(toutes.size() + " liste(s). Pour ajouter une chanson : ouvrez-la, puis « Ajouter à une liste ».");
        if (selection != null && toutes.contains(selection)) {
            listes.setSelectedValue(selection, true);
        } else if (!toutes.isEmpty()) {
            listes.setSelectedIndex(0);
        }
        afficherListe();
    }

    private void afficherListe() {
        ListeLecture liste = listes.getSelectedValue();
        if (liste == null) {
            nom.setText("Aucune liste");
            details.setText("Créez votre première liste avec « Nouvelle liste ».");
            supprimer.setVisible(false);
            desabonner.setVisible(false);
            chansons.setChansons(List.of(), "");
            return;
        }
        nom.setText(liste.getNom());
        StringBuilder abonnes = new StringBuilder();
        for (Utilisateur u : liste.getAbonnes()) {
            abonnes.append(abonnes.length() == 0 ? "" : ", ").append(u.getPseudo());
        }
        details.setText((liste.estCollaborative() ? "Collaborative" : "Privée")
            + " · propriétaire : " + liste.getProprietaire().getPseudo()
            + (liste.estCollaborative()
               ? " · abonnés : " + (abonnes.length() == 0 ? "aucun" : abonnes) : "")
            + " · " + liste.taille() + " chanson(s)");
        supprimer.setVisible(connecte().peutSupprimer(liste));
        desabonner.setVisible(liste.getAbonnes().contains(connecte()));
        chansons.setChansons(liste.getChansons(),
            "Liste vide. Ouvrez une chanson (Rechercher, Artistes...) puis « Ajouter à une liste ».");
    }

    private void creerListe() {
        JTextField champNom = new JTextField(22);
        JCheckBox collaborative = new JCheckBox("Liste collaborative (vos amis pourront la rejoindre)");
        JPanel formulaire = new JPanel(new GridLayout(0, 1, 0, 6));
        formulaire.add(new JLabel("Nom de la liste :"));
        formulaire.add(champNom);
        if (connecte().peutCreerListeCollaborative()) {
            formulaire.add(collaborative);
        } else {
            formulaire.add(Theme.discret("Votre profil permet seulement les listes privées."));
        }
        int reponse = JOptionPane.showConfirmDialog(this, formulaire, "Nouvelle liste",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (reponse != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            ListeLecture liste = plateforme().creerListe(connecte(), champNom.getText(),
                collaborative.isSelected());
            rafraichir();
            listes.setSelectedValue(liste, true);
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }

    /**
     * Supprime la liste sélectionnée, ou s'en désabonne.
     * @param suppression vrai pour supprimer, faux pour se désabonner
     */
    private void supprimerOuQuitter(boolean suppression) {
        ListeLecture liste = listes.getSelectedValue();
        if (liste == null) {
            return;
        }
        String question = suppression ? "Supprimer la liste « " + liste.getNom() + " » ?"
                                      : "Vous désabonner de « " + liste.getNom() + " » ?";
        if (JOptionPane.showConfirmDialog(this, question, "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (suppression) {
                plateforme().supprimerListe(connecte(), liste);
            } else {
                plateforme().seDesabonner(connecte(), liste);
            }
            listes.clearSelection();
            rafraichir();
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }
}
