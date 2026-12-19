package musique.gui;

import java.awt.Component;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import musique.modele.Recommandation;

/**
 * Les recommandations reçues. Celles qui n'avaient pas encore été vues
 * sont signalées « Nouvelle », puis marquées comme lues.
 */
public class VueRecommandations extends Vue {

    private final Modele modele = new Modele();
    private final JTable table = new JTable(modele);

    /**
     * Crée la vue.
     * @param ecran écran principal
     */
    public VueRecommandations(EcranPrincipal ecran) {
        super(ecran, "Recommandations reçues");
        Theme.styliser(table);
        table.getColumnModel().getColumn(0).setMaxWidth(110);
        // colonne « État » : « Nouvelle » en couleur et en gras
        table.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean choisi,
                                                           boolean focus, int ligne, int colonne) {
                Component c = super.getTableCellRendererComponent(t, valeur, choisi, focus, ligne, colonne);
                c.setForeground(Theme.ACCENT);
                c.setFont(Theme.NORMAL.deriveFont(Font.BOLD));
                return c;
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int ligne = table.getSelectedRow();
                if (e.getClickCount() == 2 && ligne >= 0) {
                    ecran.ouvrirChanson(modele.notifications.get(ligne).getChanson());
                }
            }
        });
        setContenu(Theme.defilement(table));
    }

    @Override
    public void rafraichir() {
        List<Recommandation> toutes = new ArrayList<>(connecte().getRecommandations());
        // les plus récentes en premier
        java.util.Collections.reverse(toutes);
        modele.remplir(toutes);
        int nouvelles = 0;
        for (Recommandation r : toutes) {
            if (!r.estLue()) {
                nouvelles++;
            }
        }
        setSousTitre(toutes.isEmpty()
            ? "Aucune recommandation pour l'instant."
            : toutes.size() + " recommandation(s), dont " + nouvelles
              + " nouvelle(s). Double-cliquez pour ouvrir la chanson.");
        for (Recommandation r : toutes) {
            r.marquerLue();   // vues maintenant : elles ne seront plus « nouvelles »
        }
        ecran.mettreAJourMenu();
    }

    /** Modèle du tableau : état, expéditeur, titre, artiste. */
    private static class Modele extends AbstractTableModel {

        private static final String[] COLONNES = {"État", "De", "Titre", "Artiste"};
        private List<Recommandation> notifications = new ArrayList<>();
        private final List<Boolean> nouvelles = new ArrayList<>();

        void remplir(List<Recommandation> liste) {
            notifications = liste;
            nouvelles.clear();
            for (Recommandation n : liste) {
                nouvelles.add(!n.estLue());   // état mémorisé AVANT de les marquer lues
            }
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return notifications.size();
        }

        @Override
        public int getColumnCount() {
            return COLONNES.length;
        }

        @Override
        public String getColumnName(int colonne) {
            return COLONNES[colonne];
        }

        @Override
        public Object getValueAt(int ligne, int colonne) {
            Recommandation n = notifications.get(ligne);
            switch (colonne) {
                case 0:
                    return nouvelles.get(ligne) ? "Nouvelle" : "";
                case 1:
                    return n.getExpediteur().getPseudo();
                case 2:
                    return n.getChanson().getTitre();
                default:
                    return n.getChanson().getArtiste();
            }
        }
    }
}
