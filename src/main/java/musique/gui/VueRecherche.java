package musique.gui;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import musique.modele.Chanson;
import musique.service.CatalogueChansons;

/**
 * Recherche de chansons, de quatre façons : titre exact, début du titre (option),
 * mots des paroles (option) et extrait exact des paroles (option).
 */
public class VueRecherche extends Vue {

    /** Les modes de recherche proposés. */
    private static final String[] MODES = {
        "Titre exact", "Début du titre", "Mots dans les paroles", "Extrait des paroles (mots dans l'ordre)"
    };

    private final JComboBox<String> mode = new JComboBox<>(MODES);
    private final JTextField champ = new JTextField();
    private final JButton bouton = Theme.bouton("Rechercher");
    private final TableChansons resultats;

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueRecherche(EcranPrincipal ecran) {
        super(ecran, "Rechercher une chanson");
        resultats = new TableChansons(ecran);
        champ.setFont(Theme.NORMAL);
        mode.setFont(Theme.NORMAL);
        champ.addActionListener(e -> rechercher());   // Entrée lance la recherche
        bouton.addActionListener(e -> rechercher());

        JPanel barre = new JPanel(new BorderLayout(10, 0));
        barre.setOpaque(false);
        barre.add(mode, BorderLayout.WEST);
        barre.add(champ, BorderLayout.CENTER);
        barre.add(bouton, BorderLayout.EAST);

        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);
        contenu.add(barre, BorderLayout.NORTH);
        contenu.add(resultats, BorderLayout.CENTER);
        setContenu(contenu);
        resultats.setChansons(List.of(), "Choisissez un mode, tapez votre recherche puis Entrée. "
            + "Double-cliquez sur un résultat pour l'ouvrir.");
    }

    private void rechercher() {
        String texte = champ.getText().trim();
        if (texte.isEmpty()) {
            return;
        }
        int choix = mode.getSelectedIndex();
        CatalogueChansons catalogue = plateforme().getCatalogue();
        if (choix <= 1) {   // recherches par titre : immédiates
            afficher(choix == 0 ? catalogue.rechercherParTitre(texte)
                                : catalogue.rechercherParPrefixe(texte), texte);
            return;
        }
        // recherches dans les paroles : peuvent prendre un moment la première fois (index)
        setSousTitre("Recherche dans les paroles…");
        bouton.setEnabled(false);
        new SwingWorker<List<Chanson>, Void>() {
            @Override
            protected List<Chanson> doInBackground() {
                return choix == 2 ? catalogue.rechercherParMots(texte)
                                  : catalogue.rechercherParSequence(texte);
            }

            @Override
            protected void done() {
                bouton.setEnabled(true);
                try {
                    afficher(get(), texte);
                } catch (Exception e) {
                    setSousTitre("La recherche a échoué : " + e.getCause());
                }
            }
        }.execute();
    }

    private void afficher(List<Chanson> trouvees, String texte) {
        resultats.setChansons(trouvees, "Aucune chanson trouvée pour « " + texte + " ».");
        setSousTitre(trouvees.size() + " résultat(s) pour « " + texte + " » ("
            + MODES[mode.getSelectedIndex()].toLowerCase() + ")");
    }

    /**
     * Lance une recherche comme si on l'avait tapée (utile pour les démonstrations).
     * @param indexMode mode de recherche (0 à 3, dans l'ordre de la liste)
     * @param texte     texte cherché
     */
    void rechercher(int indexMode, String texte) {
        mode.setSelectedIndex(indexMode);
        champ.setText(texte);
        rechercher();
    }

    @Override
    public void rafraichir() {
        if (champ.getText().isBlank()) {
            setSousTitre(plateforme().getCatalogue().taille() + " chansons au catalogue");
        } else {
            resultats.repaint();   // les compteurs d'écoutes ont pu changer
        }
        champ.requestFocusInWindow();
    }
}
