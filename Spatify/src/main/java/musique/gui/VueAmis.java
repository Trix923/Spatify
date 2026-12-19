package musique.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import musique.exception.SpatifyException;
import musique.modele.Utilisateur;

/** Gestion des amis : ajout par pseudo, retrait, accès à la fiche. */
public class VueAmis extends Vue {

    private final DefaultListModel<Utilisateur> modele = new DefaultListModel<>();
    private final JList<Utilisateur> amis = Theme.liste();
    private final JTextField pseudo = new JTextField(18);
    private final JLabel message = Theme.discret(" ");

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueAmis(EcranPrincipal ecran) {
        super(ecran, "Mes amis");
        amis.setModel(modele);
        amis.setCellRenderer(Theme.rendu(Utilisateur::getPseudo,
            u -> "Profil " + u.getType() + " · " + u.getAmis().size() + " ami(s)"));

        pseudo.setFont(Theme.NORMAL);
        pseudo.addActionListener(e -> ajouter());
        JButton ajouter = Theme.bouton("Ajouter");
        ajouter.addActionListener(e -> ajouter());
        JPanel ajout = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        ajout.setOpaque(false);
        ajout.add(new JLabel("Pseudo :"));
        ajout.add(pseudo);
        ajout.add(ajouter);
        ajout.add(message);

        JButton fiche = Theme.boutonSecondaire("Voir la fiche");
        fiche.addActionListener(e -> {
            if (amis.getSelectedValue() != null) {
                ecran.montrerFiche(amis.getSelectedValue());
            }
        });
        JButton retirer = Theme.boutonDanger("Retirer de mes amis");
        retirer.addActionListener(e -> retirer());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(fiche);
        actions.add(retirer);

        JPanel liste = new JPanel(new BorderLayout(0, 10));
        liste.setOpaque(false);
        liste.setMaximumSize(new Dimension(520, Integer.MAX_VALUE));
        liste.add(Theme.defilement(amis), BorderLayout.CENTER);
        liste.add(actions, BorderLayout.SOUTH);

        JPanel centre = new JPanel(new BorderLayout());
        centre.setOpaque(false);
        centre.add(liste, BorderLayout.WEST);
        liste.setPreferredSize(new Dimension(460, 0));

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setOpaque(false);
        contenu.add(ajout, BorderLayout.NORTH);
        contenu.add(centre, BorderLayout.CENTER);
        setContenu(contenu);
    }

    @Override
    public void rafraichir() {
        List<Utilisateur> liste = new ArrayList<>(connecte().getAmis());
        modele.clear();
        modele.addAll(liste);
        setSousTitre(liste.size() + " ami(s). L'amitié est réciproque : votre ami vous voit aussi dans ses amis.");
    }

    private void ajouter() {
        try {
            plateforme().ajouterAmi(connecte(), pseudo.getText());
            message.setText(pseudo.getText().trim() + " ajouté(e).");
            pseudo.setText("");
            rafraichir();
        } catch (SpatifyException e) {
            message.setText(e.getMessage());
        }
    }

    private void retirer() {
        Utilisateur ami = amis.getSelectedValue();
        if (ami == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Retirer " + ami.getPseudo() + " de vos amis ?\n"
                + "Vous serez aussi désabonnés des listes collaboratives l'un de l'autre.",
                "Retirer un ami", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            plateforme().retirerAmi(connecte(), ami);
            rafraichir();
        }
    }
}
