package musique.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import musique.exception.SpatifyException;
import musique.modele.Utilisateur;

/** Gestion des comptes, réservée aux profils qui en ont le droit (l'admin). */
public class VueComptes extends Vue {

    private final DefaultListModel<Utilisateur> modele = new DefaultListModel<>();
    private final JList<Utilisateur> comptes = Theme.liste();

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueComptes(EcranPrincipal ecran) {
        super(ecran, "Comptes des membres");
        comptes.setModel(modele);
        comptes.setCellRenderer(Theme.rendu(Utilisateur::getPseudo,
            u -> "Profil " + u.getType() + " · " + u.getAmis().size() + " ami(s)"));
        JButton fiche = Theme.boutonSecondaire("Voir la fiche");
        fiche.addActionListener(e -> {
            if (comptes.getSelectedValue() != null) {
                ecran.montrerFiche(comptes.getSelectedValue());
            }
        });
        JButton supprimer = Theme.boutonDanger("Supprimer le compte");
        supprimer.addActionListener(e -> supprimer());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(fiche);
        actions.add(supprimer);

        JPanel liste = new JPanel(new BorderLayout(0, 10));
        liste.setOpaque(false);
        liste.setPreferredSize(new Dimension(460, 0));
        liste.add(Theme.defilement(comptes), BorderLayout.CENTER);
        liste.add(actions, BorderLayout.SOUTH);
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setOpaque(false);
        contenu.add(liste, BorderLayout.WEST);
        setContenu(contenu);
    }

    @Override
    public void rafraichir() {
        List<Utilisateur> tous = plateforme().getUtilisateurs();
        modele.clear();
        modele.addAll(tous);
        setSousTitre(tous.size() + " compte(s), par ordre d'inscription");
    }

    private void supprimer() {
        Utilisateur cible = comptes.getSelectedValue();
        if (cible == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Supprimer définitivement le compte de "
                + cible.getPseudo() + " ?", "Supprimer un compte",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            plateforme().desinscrire(connecte(), cible);
            rafraichir();
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }
}
