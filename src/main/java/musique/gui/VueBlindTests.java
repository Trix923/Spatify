package musique.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import musique.exception.SpatifyException;
import musique.modele.BlindTest;
import musique.modele.Extrait;
import musique.modele.InvitationBlindTest;
import musique.modele.ModeJeu;
import musique.modele.Notification;
import musique.modele.ResultatBlindTest;
import musique.modele.Utilisateur;

/**
 * Blind tests (option) : à gauche, ceux qu'on a créés et ceux auxquels on est invité ;
 * à droite, la gestion (extraits, invitations, résultats) ou l'invitation (jouer, résultats).
 */
public class VueBlindTests extends Vue {

    private final DefaultListModel<BlindTest> modeleCrees = new DefaultListModel<>();
    private final JList<BlindTest> crees = Theme.liste();
    private final DefaultListModel<BlindTest> modeleInvitations = new DefaultListModel<>();
    private final JList<BlindTest> invitations = Theme.liste();

    private final CardLayout cartes = new CardLayout();
    private final JPanel droite = new JPanel(cartes);

    // panneau « gestion » (blind test créé)
    private final JLabel nomGestion = new JLabel(" ");
    private final JLabel detailsGestion = Theme.discret(" ");
    private final JButton inviter = Theme.bouton("Inviter un ami…");
    private final JButton retirerExtrait = Theme.boutonDanger("Retirer l'extrait");
    private final DefaultTableModel modeleExtraits = tableModele("Extrait", "Titre", "Artiste");
    private final JTable tableExtraits = new JTable(modeleExtraits);
    private final DefaultTableModel modeleJoueurs = tableModele("Invité", "Score");

    // panneau « invitation » (blind test reçu)
    private final JLabel nomInvitation = new JLabel(" ");
    private final JLabel detailsInvitation = Theme.discret(" ");
    private final JLabel etatInvitation = new JLabel(" ");
    private final JButton jouer = Theme.bouton("Jouer");
    private final DefaultTableModel modeleClassement = tableModele("Rang", "Joueur", "Score");

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueBlindTests(EcranPrincipal ecran) {
        super(ecran, "Blind tests");
        crees.setModel(modeleCrees);
        invitations.setModel(modeleInvitations);
        crees.setCellRenderer(Theme.rendu(BlindTest::getNom,
            bt -> bt.getExtraits().size() + " extrait(s) · " + (bt.estVerrouille() ? "envoyé" : "brouillon")));
        invitations.setCellRenderer(Theme.rendu(BlindTest::getNom,
            bt -> "de " + bt.getCreateur().getPseudo() + " · "
                  + (bt.aJoue(connecte()) ? "joué" : "à jouer")));
        crees.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && crees.getSelectedValue() != null) {
                invitations.clearSelection();
                afficherGestion(crees.getSelectedValue());
            }
        });
        invitations.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && invitations.getSelectedValue() != null) {
                crees.clearSelection();
                afficherInvitation(invitations.getSelectedValue());
            }
        });

        // ----- colonne de gauche -----
        JButton nouveau = Theme.bouton("Nouveau blind test");
        nouveau.addActionListener(e -> creer());
        JPanel blocCrees = bloc("Créés par moi", crees);
        if (connecte().peutCreerBlindTest()) {
            blocCrees.add(nouveau, BorderLayout.SOUTH);
        } else {
            blocCrees.add(Theme.discret("Votre profil ne permet pas d'en créer."), BorderLayout.SOUTH);
        }
        JPanel gauche = new JPanel(new GridLayout(2, 1, 0, 16));
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(290, 0));
        gauche.add(blocCrees);
        gauche.add(bloc("Invitations reçues", invitations));

        // ----- panneaux de droite -----
        droite.setOpaque(false);
        JLabel vide = Theme.discret("Choisissez un blind test à gauche.");
        vide.setHorizontalAlignment(JLabel.CENTER);
        droite.add(vide, "vide");
        droite.add(panneauGestion(), "gestion");
        droite.add(panneauInvitation(), "invitation");

        JPanel contenu = new JPanel(new BorderLayout(18, 0));
        contenu.setOpaque(false);
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(droite, BorderLayout.CENTER);
        setContenu(contenu);
    }

    private JPanel panneauGestion() {
        nomGestion.setFont(Theme.SOUS_TITRE);
        nomGestion.setForeground(Theme.ACCENT);
        inviter.addActionListener(e -> inviter());
        retirerExtrait.addActionListener(e -> retirerExtrait());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(retirerExtrait);
        boutons.add(inviter);
        JPanel entete = entete(nomGestion, detailsGestion, boutons);

        Theme.styliser(tableExtraits);
        tableExtraits.getColumnModel().getColumn(0).setPreferredWidth(340);
        JTable joueurs = new JTable(modeleJoueurs);
        Theme.styliser(joueurs);
        JPanel bas = new JPanel(new BorderLayout(0, 6));
        bas.setOpaque(false);
        bas.add(Theme.discret("Invités et scores (du meilleur au moins bon) :"), BorderLayout.NORTH);
        bas.add(Theme.defilement(joueurs), BorderLayout.CENTER);
        bas.setPreferredSize(new Dimension(0, 190));

        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(entete, BorderLayout.NORTH);
        p.add(Theme.defilement(tableExtraits), BorderLayout.CENTER);
        p.add(bas, BorderLayout.SOUTH);
        return p;
    }

    private JPanel panneauInvitation() {
        nomInvitation.setFont(Theme.SOUS_TITRE);
        nomInvitation.setForeground(Theme.ACCENT);
        etatInvitation.setFont(Theme.SOUS_TITRE);
        jouer.addActionListener(e -> jouer());
        JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        action.setOpaque(false);
        action.add(etatInvitation);
        action.add(jouer);
        JTable classement = new JTable(modeleClassement);
        Theme.styliser(classement);
        classement.getColumnModel().getColumn(0).setMaxWidth(70);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(entete(nomInvitation, detailsInvitation, action), BorderLayout.NORTH);
        JPanel centre = new JPanel(new BorderLayout(0, 6));
        centre.setOpaque(false);
        centre.add(Theme.discret("Résultats actuels :"), BorderLayout.NORTH);
        centre.add(Theme.defilement(classement), BorderLayout.CENTER);
        p.add(centre, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void rafraichir() {
        BlindTest selCree = crees.getSelectedValue();
        BlindTest selInvit = invitations.getSelectedValue();
        List<BlindTest> mesBlindTests = plateforme().blindTestsGeres(connecte());
        List<BlindTest> mesInvitations = plateforme().blindTestsInvitations(connecte());
        modeleCrees.clear();
        modeleCrees.addAll(mesBlindTests);
        modeleInvitations.clear();
        modeleInvitations.addAll(mesInvitations);

        int nouvelles = 0;
        for (Notification n : connecte().getNotifications()) {
            if (!n.estLue() && (n instanceof InvitationBlindTest || n instanceof ResultatBlindTest)) {
                nouvelles++;
                n.marquerLue();   // vues maintenant
            }
        }
        setSousTitre(mesBlindTests.size() + " créé(s), " + mesInvitations.size() + " invitation(s)"
            + (nouvelles > 0 ? " — " + nouvelles + " nouveauté(s) depuis votre dernière visite" : "")
            + ". Pour ajouter un extrait : ouvrez une chanson, puis « Ajouter à un blind test ».");
        ecran.mettreAJourMenu();

        if (selCree != null && mesBlindTests.contains(selCree)) {
            crees.setSelectedValue(selCree, true);
            afficherGestion(selCree);
        } else if (selInvit != null && mesInvitations.contains(selInvit)) {
            invitations.setSelectedValue(selInvit, true);
            afficherInvitation(selInvit);
        } else if (!mesBlindTests.isEmpty()) {
            crees.setSelectedIndex(0);
        } else if (!mesInvitations.isEmpty()) {
            invitations.setSelectedIndex(0);
        } else {
            cartes.show(droite, "vide");
        }
    }

    private void afficherGestion(BlindTest bt) {
        nomGestion.setText(bt.getNom());
        detailsGestion.setText(bt.getMode()
            + (bt.getMode() == ModeJeu.QCM ? " (" + bt.getNbPropositions() + " propositions)" : "")
            + " · " + bt.getExtraits().size() + " extrait(s) · "
            + (bt.estVerrouille() ? "envoyé (non modifiable)"
                                  : "brouillon (modifiable jusqu'à la 1re invitation)"));
        retirerExtrait.setVisible(!bt.estVerrouille());
        modeleExtraits.setRowCount(0);
        for (Extrait e : bt.getExtraits()) {
            modeleExtraits.addRow(new Object[] {e.toString(), e.getChanson().getTitre(),
                                                e.getChanson().getArtiste()});
        }
        modeleJoueurs.setRowCount(0);
        for (Map.Entry<Utilisateur, Integer> r : bt.getResultats()) {
            modeleJoueurs.addRow(new Object[] {r.getKey().getPseudo(),
                                               r.getValue() + " / " + bt.getExtraits().size()});
        }
        for (Utilisateur u : bt.getInvites()) {
            if (!bt.aJoue(u)) {
                modeleJoueurs.addRow(new Object[] {u.getPseudo(), "pas encore joué"});
            }
        }
        cartes.show(droite, "gestion");
    }

    private void afficherInvitation(BlindTest bt) {
        nomInvitation.setText(bt.getNom());
        detailsInvitation.setText("Créé par " + bt.getCreateur().getPseudo() + " · " + bt.getMode()
            + " · " + bt.getExtraits().size() + " question(s)");
        boolean dejaJoue = bt.aJoue(connecte());
        jouer.setVisible(!dejaJoue);
        etatInvitation.setText(dejaJoue ? "Déjà joué" : "");
        modeleClassement.setRowCount(0);
        int rang = 1;
        for (Map.Entry<Utilisateur, Integer> r : bt.getResultats()) {
            modeleClassement.addRow(new Object[] {rang++,
                r.getKey().getPseudo() + (r.getKey() == connecte() ? " (vous)" : ""),
                r.getValue() + " / " + bt.getExtraits().size()});
        }
        cartes.show(droite, "invitation");
    }

    private void creer() {
        JTextField nom = new JTextField(20);
        JComboBox<ModeJeu> mode = new JComboBox<>(ModeJeu.values());
        JSpinner nb = new JSpinner(new SpinnerNumberModel(4, 2, 8, 1));
        nb.setEnabled(false);
        mode.addActionListener(e -> nb.setEnabled(mode.getSelectedItem() == ModeJeu.QCM));
        JPanel formulaire = new JPanel(new GridLayout(0, 1, 0, 6));
        formulaire.add(new JLabel("Nom du blind test :"));
        formulaire.add(nom);
        formulaire.add(new JLabel("Mode de jeu :"));
        formulaire.add(mode);
        formulaire.add(new JLabel("Nombre de propositions (mode QCM) :"));
        formulaire.add(nb);
        if (JOptionPane.showConfirmDialog(this, formulaire, "Nouveau blind test",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            BlindTest bt = plateforme().creerBlindTest(connecte(), nom.getText(),
                (ModeJeu) mode.getSelectedItem(), (Integer) nb.getValue());
            rafraichir();
            crees.setSelectedValue(bt, true);
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }

    private void inviter() {
        BlindTest bt = crees.getSelectedValue();
        if (bt == null) {
            return;
        }
        List<Utilisateur> possibles = plateforme().invitablesA(connecte(), bt);
        if (possibles.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucun ami à inviter (ils le sont peut-être déjà tous).");
            return;
        }
        Object[] choix = possibles.toArray();
        Object invite = JOptionPane.showInputDialog(this,
            bt.estVerrouille() ? "Inviter qui ?"
                               : "Inviter qui ? Attention : après la première invitation,\n"
                                 + "le blind test ne pourra plus être modifié.",
            "Inviter", JOptionPane.QUESTION_MESSAGE, null, choix, choix[0]);
        if (invite == null) {
            return;
        }
        try {
            plateforme().inviter(connecte(), bt, (Utilisateur) invite);
            rafraichir();
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }

    private void retirerExtrait() {
        BlindTest bt = crees.getSelectedValue();
        int ligne = tableExtraits.getSelectedRow();
        if (bt == null || ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord un extrait dans le tableau.");
            return;
        }
        try {
            plateforme().retirerExtrait(connecte(), bt, bt.getExtraits().get(ligne));
            rafraichir();
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }

    private void jouer() {
        BlindTest bt = invitations.getSelectedValue();
        if (bt == null) {
            return;
        }
        try {
            DialoguePartie.jouer(this, plateforme(), plateforme().commencerPartie(connecte(), bt));
            rafraichir();
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }

    /**
     * Sélectionne une invitation (utile pour les démonstrations).
     * @param bt blind test reçu
     */
    void selectionnerInvitation(BlindTest bt) {
        invitations.setSelectedValue(bt, true);
    }

    // ----- petits utilitaires de mise en page -----

    private static JPanel bloc(String titre, JList<?> liste) {
        JLabel l = new JLabel(titre);
        l.setFont(Theme.SOUS_TITRE);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(l, BorderLayout.NORTH);
        p.add(Theme.defilement(liste), BorderLayout.CENTER);
        return p;
    }

    private static JPanel entete(JLabel nom, JLabel details, JPanel droite) {
        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(nom);
        textes.add(details);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(textes, BorderLayout.CENTER);
        p.add(droite, BorderLayout.EAST);
        return p;
    }

    /** Modèle de tableau en lecture seule. */
    private static DefaultTableModel tableModele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int ligne, int colonne) {
                return false;
            }
        };
    }
}
