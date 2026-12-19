package musique.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;

import musique.exception.SpatifyException;
import musique.modele.ListeLecture;

/** Les listes collaboratives auxquelles l'utilisateur peut s'abonner (celles de ses amis). */
public class VueListesARejoindre extends Vue {

    private final DefaultListModel<ListeLecture> modele = new DefaultListModel<>();
    private final JList<ListeLecture> listes = Theme.liste();
    private final JLabel nom = new JLabel(" ");
    private final JButton abonner = Theme.bouton("M'abonner à cette liste");
    private final TableChansons apercu;

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueListesARejoindre(EcranPrincipal ecran) {
        super(ecran, "Listes collaboratives à rejoindre");
        apercu = new TableChansons(ecran);
        listes.setModel(modele);
        listes.setCellRenderer(Theme.rendu(ListeLecture::getNom,
            l -> (l.estCollaborative() ? "Collaborative" : "Privée") + " · "
                 + l.getProprietaire().getPseudo() + " · " + l.taille() + " chanson(s)"));
        listes.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherApercu();
            }
        });
        abonner.addActionListener(e -> abonner());

        JPanel gauche = new JPanel(new BorderLayout());
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(320, 0));
        gauche.add(Theme.defilement(listes), BorderLayout.CENTER);

        nom.setFont(Theme.SOUS_TITRE);
        nom.setForeground(Theme.ACCENT);
        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(nom);
        textes.add(Theme.discret("Une fois abonné, vous pourrez y ajouter et en retirer des chansons."));
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(textes, BorderLayout.CENTER);
        entete.add(abonner, BorderLayout.EAST);

        JPanel droite = new JPanel(new BorderLayout(0, 10));
        droite.setOpaque(false);
        droite.add(entete, BorderLayout.NORTH);
        droite.add(apercu, BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(18, 0));
        contenu.setOpaque(false);
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(droite, BorderLayout.CENTER);
        setContenu(contenu);
    }

    @Override
    public void rafraichir() {
        List<ListeLecture> disponibles = plateforme().listesCollaborativesDisponibles(connecte());
        modele.clear();
        modele.addAll(disponibles);
        setSousTitre(disponibles.isEmpty()
            ? "Aucune pour l'instant : il faut être ami du propriétaire d'une liste collaborative."
            : disponibles.size() + " liste(s) de vos amis");
        if (!disponibles.isEmpty()) {
            listes.setSelectedIndex(0);
        }
        afficherApercu();
    }

    private void afficherApercu() {
        ListeLecture liste = listes.getSelectedValue();
        abonner.setVisible(liste != null);
        if (liste == null) {
            nom.setText(" ");
            apercu.setChansons(List.of(), "");
            return;
        }
        nom.setText(liste.getNom() + " — de " + liste.getProprietaire().getPseudo());
        apercu.setChansons(liste.getChansons(), "Cette liste est encore vide.");
    }

    private void abonner() {
        ListeLecture liste = listes.getSelectedValue();
        if (liste == null) {
            return;
        }
        try {
            plateforme().sAbonner(connecte(), liste);
            rafraichir();
            setSousTitre("Abonné à « " + liste.getNom() + " » : elle est maintenant dans « Mes listes ».");
        } catch (SpatifyException e) {
            ecran.erreur(e);
        }
    }
}
