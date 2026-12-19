package musique.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;

import musique.exception.SpatifyException;
import musique.modele.ListeLecture;
import musique.modele.Utilisateur;

/**
 * Consultation des fiches. La liste ne contient que les membres dont le profil
 * connecté a le droit de voir la fiche (règle portée par les classes d'utilisateurs).
 */
public class VueFiches extends Vue {

    private final DefaultListModel<Utilisateur> modele = new DefaultListModel<>();
    private final JList<Utilisateur> membres = Theme.liste();
    private final JPanel fiche = new JPanel();

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueFiches(EcranPrincipal ecran) {
        super(ecran, "Fiches des membres");
        membres.setModel(modele);
        membres.setCellRenderer(Theme.rendu(Utilisateur::getPseudo,
            u -> "Profil " + u.getType() + " · " + u.getAmis().size() + " ami(s)"));
        membres.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherFiche(membres.getSelectedValue());
            }
        });
        JPanel gauche = new JPanel(new BorderLayout());
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(280, 0));
        gauche.add(Theme.defilement(membres), BorderLayout.CENTER);

        fiche.setBackground(Theme.CARTE);
        fiche.setLayout(new BoxLayout(fiche, BoxLayout.Y_AXIS));
        fiche.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDURE),
            BorderFactory.createEmptyBorder(24, 28, 24, 28)));

        JPanel contenu = new JPanel(new BorderLayout(18, 0));
        contenu.setOpaque(false);
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(fiche, BorderLayout.CENTER);
        setContenu(contenu);
    }

    @Override
    public void rafraichir() {
        Utilisateur selection = membres.getSelectedValue();
        List<Utilisateur> visibles = plateforme().fichesConsultables(connecte());
        modele.clear();
        modele.addAll(visibles);
        setSousTitre("Profil " + connecte().getType() + " : vous pouvez consulter "
            + visibles.size() + " fiche(s)");
        membres.setSelectedValue(selection != null && visibles.contains(selection)
                                 ? selection : connecte(), true);
    }

    /**
     * Sélectionne un membre et affiche sa fiche.
     * @param u membre
     */
    void selectionner(Utilisateur u) {
        membres.setSelectedValue(u, true);
    }

    private void afficherFiche(Utilisateur u) {
        fiche.removeAll();
        if (u != null) {
            try {
                plateforme().verifierConsultationFiche(connecte(), u);   // double sécurité
                remplirFiche(u);
            } catch (SpatifyException e) {
                fiche.add(Theme.discret(e.getMessage()));
            }
        }
        fiche.revalidate();
        fiche.repaint();
    }

    private void remplirFiche(Utilisateur u) {
        JLabel pseudo = new JLabel(u.getPseudo());
        pseudo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        pseudo.setForeground(Theme.TEXTE);
        JLabel type = new JLabel("Profil " + u.getType() + (u == connecte() ? "  (vous)" : ""));
        type.setFont(Theme.SOUS_TITRE);
        type.setForeground(Theme.ACCENT);

        int creees = 0;
        int abonnements = 0;
        for (ListeLecture l : plateforme().listesDe(u)) {
            if (l.getProprietaire() == u) {
                creees++;
            } else if (l.getAbonnes().contains(u)) {
                abonnements++;
            }
        }
        JPanel chiffres = new JPanel(new GridLayout(1, 4, 12, 0));
        chiffres.setOpaque(false);
        chiffres.setAlignmentX(LEFT_ALIGNMENT);
        chiffres.setMaximumSize(new Dimension(640, 80));
        chiffres.add(chiffre(u.getNbEcoutes(), "écoutes"));
        chiffres.add(chiffre(u.getAmis().size(), "amis"));
        chiffres.add(chiffre(creees, "listes créées"));
        chiffres.add(chiffre(abonnements, "abonnements"));

        StringBuilder amis = new StringBuilder();
        for (Utilisateur a : u.getAmis()) {
            amis.append(amis.length() == 0 ? "" : ", ").append(a.getPseudo());
        }
        JLabel titreAmis = new JLabel("Amis");
        titreAmis.setFont(Theme.SOUS_TITRE);
        JLabel listeAmis = new JLabel(amis.length() == 0 ? "Aucun ami pour l'instant." : amis.toString());
        listeAmis.setFont(Theme.NORMAL);
        listeAmis.setForeground(Theme.TEXTE_DOUX);

        fiche.add(pseudo);
        fiche.add(type);
        fiche.add(javax.swing.Box.createVerticalStrut(22));
        fiche.add(chiffres);
        fiche.add(javax.swing.Box.createVerticalStrut(26));
        fiche.add(titreAmis);
        fiche.add(javax.swing.Box.createVerticalStrut(6));
        fiche.add(listeAmis);
    }

    /** Petit bloc « nombre + légende ». */
    private static JPanel chiffre(int valeur, String legende) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.FOND);
        p.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel nombre = new JLabel(String.valueOf(valeur));
        nombre.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        nombre.setForeground(Theme.TEXTE);
        p.add(nombre, BorderLayout.CENTER);
        p.add(Theme.discret(legende), BorderLayout.SOUTH);
        return p;
    }
}
