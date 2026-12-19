package musique.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Navigation parmi les chansons d'un artiste ou d'un groupe. */
public class VueArtistes extends Vue {

    private final JTextField filtre = new JTextField();
    private final DefaultListModel<String> modele = new DefaultListModel<>();
    private final JList<String> artistes = Theme.liste();
    private final JLabel nomArtiste = new JLabel(" ");
    private final TableChansons chansons;

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueArtistes(EcranPrincipal ecran) {
        super(ecran, "Artistes");
        chansons = new TableChansons(ecran);
        artistes.setModel(modele);
        artistes.setCellRenderer(Theme.rendu(a -> a,
            a -> plateforme().getCatalogue().chansonsDe(a).size() + " chanson(s)"));
        artistes.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherArtiste(artistes.getSelectedValue());
            }
        });
        filtre.setFont(Theme.NORMAL);
        filtre.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrer();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrer();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrer();
            }
        });

        JPanel gauche = new JPanel(new BorderLayout(0, 8));
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(280, 0));
        gauche.add(filtre, BorderLayout.NORTH);
        gauche.add(Theme.defilement(artistes), BorderLayout.CENTER);

        nomArtiste.setFont(Theme.SOUS_TITRE);
        nomArtiste.setForeground(Theme.ACCENT);
        JPanel droite = new JPanel(new BorderLayout(0, 8));
        droite.setOpaque(false);
        droite.add(nomArtiste, BorderLayout.NORTH);
        droite.add(chansons, BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(18, 0));
        contenu.setOpaque(false);
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(droite, BorderLayout.CENTER);
        setContenu(contenu);
        chansons.setChansons(List.of(), "Choisissez un artiste dans la liste.");
    }

    /** Garde seulement les artistes dont le nom contient le texte tapé. */
    private void filtrer() {
        String texte = filtre.getText().trim().toLowerCase();
        List<String> garde = new ArrayList<>();
        for (String a : plateforme().getCatalogue().getArtistes()) {
            if (a.toLowerCase().contains(texte)) {
                garde.add(a);
            }
        }
        modele.clear();
        modele.addAll(garde);
        setSousTitre(garde.size() + " artiste(s) — tapez pour filtrer");
    }

    private void afficherArtiste(String artiste) {
        if (artiste == null) {
            return;
        }
        nomArtiste.setText(artiste);
        chansons.setChansons(plateforme().getCatalogue().chansonsDe(artiste), "Aucune chanson.");
    }

    /**
     * Sélectionne un artiste (utile pour les démonstrations).
     * @param artiste nom exact de l'artiste
     */
    void selectionner(String artiste) {
        artistes.setSelectedValue(artiste, true);
    }

    @Override
    public void rafraichir() {
        if (modele.isEmpty()) {
            filtrer();
        }
        String selection = artistes.getSelectedValue();
        if (selection != null) {
            afficherArtiste(selection);
        }
    }
}
