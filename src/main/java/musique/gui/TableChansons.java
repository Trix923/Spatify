package musique.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

import musique.modele.Chanson;

/**
 * Tableau de chansons réutilisé par toutes les vues.
 * <p>
 * Colonnes : rang d'ajout, titre, artiste, nombre d'écoutes personnelles, nombre de
 * recommandations reçues (et, en option, écoutes de tous les membres).
 * La liste « Trier par » propose les tris du sujet : ordre d'ajout (par défaut), titre,
 * écoutes personnelles décroissantes, recommandations d'amis décroissantes.
 * On peut aussi cliquer sur un en-tête. Double-clic ou Entrée : ouvrir la chanson.
 * </p>
 */
public class TableChansons extends JPanel {

    /** Tris proposés dans la liste déroulante. */
    private static final String[] TRIS = {
        "Ordre d'ajout", "Titre (A → Z)", "Mes écoutes (décroissant)", "Recommandations reçues (décroissant)"
    };

    private final EcranPrincipal ecran;
    private final boolean avecEcoutesGlobales;
    private final ModeleChansons modele = new ModeleChansons();
    private final JTable table = new JTable(modele);
    private final TableRowSorter<ModeleChansons> trieur = new TableRowSorter<>(modele);
    private final JComboBox<String> choixTri = new JComboBox<>(TRIS);
    private final JLabel messageVide = new JLabel("", SwingConstants.CENTER);
    private final CardLayout cartes = new CardLayout();
    private final JPanel zone = new JPanel(cartes);

    /**
     * Crée un tableau sans la colonne des écoutes globales.
     * @param ecran écran principal (ouverture des chansons, utilisateur connecté)
     */
    public TableChansons(EcranPrincipal ecran) {
        this(ecran, false);
    }

    /**
     * Crée le tableau.
     * @param ecran               écran principal
     * @param avecEcoutesGlobales vrai pour ajouter la colonne « Écoutes (tous) »
     */
    public TableChansons(EcranPrincipal ecran, boolean avecEcoutesGlobales) {
        super(new BorderLayout(0, 8));
        this.ecran = ecran;
        this.avecEcoutesGlobales = avecEcoutesGlobales;
        setOpaque(false);
        // le JTable a été créé (avec les attributs) avant que l'option soit connue :
        // on lui fait recréer ses colonnes maintenant que le modèle sait s'il en a 5 ou 6
        modele.fireTableStructureChanged();

        Theme.styliser(table);
        trieur.setComparator(1, String.CASE_INSENSITIVE_ORDER);
        trieur.setComparator(2, String.CASE_INSENSITIVE_ORDER);
        table.setRowSorter(trieur);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        DefaultTableCellRenderer gris = new DefaultTableCellRenderer();
        gris.setForeground(Theme.TEXTE_DOUX);
        gris.setHorizontalAlignment(SwingConstants.CENTER);
        for (int c = 0; c < modele.getColumnCount(); c++) {
            if (c == 0 || c >= 3) {
                table.getColumnModel().getColumn(c).setCellRenderer(gris);
            }
            if (c >= 3) {
                table.getColumnModel().getColumn(c).setMaxWidth(170);
            }
        }

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && getSelection() != null) {
                    ecran.ouvrirChanson(getSelection());
                }
            }
        });
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
             .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "ouvrir");
        table.getActionMap().put("ouvrir", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (getSelection() != null) {
                    ecran.ouvrirChanson(getSelection());
                }
            }
        });

        choixTri.setFont(Theme.PETIT);
        choixTri.addActionListener(e -> appliquerTri());
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        barre.setOpaque(false);
        barre.add(Theme.discret("Trier par"));
        barre.add(choixTri);

        messageVide.setFont(Theme.NORMAL);
        messageVide.setForeground(Theme.TEXTE_DOUX);
        zone.setOpaque(false);
        zone.add(Theme.defilement(table), "table");
        zone.add(messageVide, "vide");

        add(barre, BorderLayout.NORTH);
        add(zone, BorderLayout.CENTER);
    }

    /** Traduit le choix de la liste déroulante en tri du tableau. */
    private void appliquerTri() {
        List<RowSorter.SortKey> cles = new ArrayList<>();
        switch (choixTri.getSelectedIndex()) {
            case 1:
                cles.add(new RowSorter.SortKey(1, SortOrder.ASCENDING));
                break;
            case 2:
                cles.add(new RowSorter.SortKey(3, SortOrder.DESCENDING));
                break;
            case 3:
                cles.add(new RowSorter.SortKey(4, SortOrder.DESCENDING));
                break;
            default:
                break;   // ordre d'ajout : aucun tri
        }
        trieur.setSortKeys(cles);
    }

    /**
     * Remplace les chansons affichées.
     * @param chansons chansons, dans l'ordre d'ajout
     * @param siVide   message affiché à la place du tableau s'il n'y a aucune chanson
     */
    public void setChansons(List<Chanson> chansons, String siVide) {
        modele.setChansons(chansons);
        messageVide.setText(siVide);
        cartes.show(zone, chansons.isEmpty() ? "vide" : "table");
    }

    /**
     * Choisit le tri affiché.
     * @param index position dans la liste « Trier par » (0 = ordre d'ajout)
     */
    public void trierPar(int index) {
        choixTri.setSelectedIndex(index);
    }

    /**
     * Chanson sélectionnée.
     * @return la chanson sélectionnée, ou null
     */
    public Chanson getSelection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            return null;
        }
        return modele.chansons.get(table.convertRowIndexToModel(ligne));
    }

    /** Modèle de données du tableau : ce que JTable affiche dans chaque case. */
    private class ModeleChansons extends AbstractTableModel {

        private List<Chanson> chansons = new ArrayList<>();

        void setChansons(List<Chanson> nouvelles) {
            chansons = new ArrayList<>(nouvelles);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return chansons.size();
        }

        @Override
        public int getColumnCount() {
            return avecEcoutesGlobales ? 6 : 5;
        }

        @Override
        public String getColumnName(int colonne) {
            String[] noms = {"N°", "Titre", "Artiste", "Mes écoutes", "Recos reçues", "Écoutes (tous)"};
            return noms[colonne];
        }

        @Override
        public Class<?> getColumnClass(int colonne) {
            return (colonne == 0 || colonne >= 3) ? Integer.class : String.class;
        }

        @Override
        public Object getValueAt(int ligne, int colonne) {
            Chanson c = chansons.get(ligne);
            switch (colonne) {
                case 0:
                    return ligne + 1;
                case 1:
                    return c.getTitre();
                case 2:
                    return c.getArtiste();
                case 3:
                    return ecran.getConnecte().getNbEcoutes(c);
                case 4:
                    return ecran.getConnecte().getNbRecommandations(c);
                default:
                    return ecran.getPlateforme().getNbEcoutesGlobales(c);
            }
        }
    }
}
