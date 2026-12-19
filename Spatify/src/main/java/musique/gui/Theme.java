package musique.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListCellRenderer;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.ListSelectionModel;

/**
 * Couleurs, polices et petits composants partagés par toute l'interface.
 * Classe utilitaire : que des membres de classe.
 */
public final class Theme {

    /** Fond de la zone de contenu. */
    public static final Color FOND = new Color(0xF6F5FB);
    /** Fond des cartes et panneaux blancs. */
    public static final Color CARTE = Color.WHITE;
    /** Fond de la barre latérale. */
    public static final Color LATERAL = new Color(0x1E1B2E);
    /** Élément sélectionné dans la barre latérale. */
    public static final Color LATERAL_SELECTION = new Color(0x34305A);
    /** Couleur principale (boutons, accents). */
    public static final Color ACCENT = new Color(0x5B4BDB);
    /** Couleur principale survolée. */
    public static final Color ACCENT_FONCE = new Color(0x4535C4);
    /** Texte principal. */
    public static final Color TEXTE = new Color(0x1E1B2E);
    /** Texte secondaire. */
    public static final Color TEXTE_DOUX = new Color(0x6E6A85);
    /** Texte sur fond sombre. */
    public static final Color TEXTE_CLAIR = new Color(0xECEAF7);
    /** Bordures discrètes. */
    public static final Color BORDURE = new Color(0xE2E0EE);
    /** Actions destructrices (supprimer). */
    public static final Color DANGER = new Color(0xC0392B);

    /** Grand titre d'une vue. */
    public static final Font TITRE = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    /** Sous-titre. */
    public static final Font SOUS_TITRE = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    /** Texte courant. */
    public static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    /** Petit texte. */
    public static final Font PETIT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    private Theme() {
        // pas d'instance
    }

    /**
     * Crée un grand titre de vue.
     * @param texte texte du titre
     * @return l'étiquette
     */
    public static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(TITRE);
        l.setForeground(TEXTE);
        return l;
    }

    /**
     * Crée un texte secondaire (gris).
     * @param texte texte affiché
     * @return l'étiquette
     */
    public static JLabel discret(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(PETIT);
        l.setForeground(TEXTE_DOUX);
        return l;
    }

    /**
     * Crée un bouton plein de la couleur principale.
     * @param texte texte du bouton
     * @return le bouton
     */
    public static JButton bouton(String texte) {
        return new BoutonPlat(texte, ACCENT, ACCENT_FONCE, Color.WHITE);
    }

    /**
     * Crée un bouton discret (contour clair).
     * @param texte texte du bouton
     * @return le bouton
     */
    public static JButton boutonSecondaire(String texte) {
        return new BoutonPlat(texte, new Color(0xE9E6FA), new Color(0xDAD5F7), ACCENT_FONCE);
    }

    /**
     * Crée un bouton rouge pour les actions destructrices.
     * @param texte texte du bouton
     * @return le bouton
     */
    public static JButton boutonDanger(String texte) {
        return new BoutonPlat(texte, new Color(0xFBE9E7), new Color(0xF6D3CF), DANGER);
    }

    /**
     * Crée une liste (JList) au style de l'application.
     * @param <T> type des éléments (affichés avec leur toString)
     * @return la liste, vide
     */
    public static <T> JList<T> liste() {
        JList<T> l = new JList<>();
        l.setFont(NORMAL);
        l.setFixedCellHeight(-1);
        l.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        l.setSelectionBackground(new Color(0xE4E0FB));
        l.setSelectionForeground(TEXTE);
        l.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        return l;
    }

    /**
     * Donne à un tableau le style de l'application (lignes hautes, en-tête plat).
     * @param table tableau à styliser
     */
    public static void styliser(JTable table) {
        table.setRowHeight(30);
        table.setFont(NORMAL);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDURE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xE4E0FB));
        table.setSelectionForeground(TEXTE);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean choisi,
                                                           boolean focus, int ligne, int colonne) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, valeur, false, false,
                                                                         ligne, colonne);
                // petite flèche si la colonne est triée
                String fleche = "";
                if (t.getRowSorter() != null && !t.getRowSorter().getSortKeys().isEmpty()) {
                    RowSorter.SortKey cle = t.getRowSorter().getSortKeys().get(0);
                    if (cle.getColumn() == t.convertColumnIndexToModel(colonne)) {
                        fleche = cle.getSortOrder() == SortOrder.ASCENDING ? "  ↑" : "  ↓";
                    }
                }
                l.setText(valeur + fleche);
                l.setFont(SOUS_TITRE.deriveFont(13f));
                l.setForeground(TEXTE_DOUX);
                l.setBackground(CARTE);
                l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDURE),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
                return l;
            }
        });
    }

    /**
     * Rendu des éléments d'une liste sur deux lignes : un titre en gras et un détail en gris.
     * @param <T>    type des éléments
     * @param titre  calcule le titre d'un élément
     * @param detail calcule le détail d'un élément
     * @return le rendu, à passer à <code>setCellRenderer</code>
     */
    public static <T> ListCellRenderer<T> rendu(Function<T, String> titre, Function<T, String> detail) {
        return new ListCellRenderer<T>() {
            private final DefaultListCellRenderer base = new DefaultListCellRenderer();

            @Override
            public Component getListCellRendererComponent(JList<? extends T> liste, T valeur,
                                                          int index, boolean choisi, boolean focus) {
                String html = "<html><b>" + echapper(titre.apply(valeur)) + "</b><br>"
                    + "<span style='color:#6E6A85;font-size:10px'>" + echapper(detail.apply(valeur))
                    + "</span></html>";
                JLabel l = (JLabel) base.getListCellRendererComponent(liste, html, index, choisi, false);
                l.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                l.setBackground(choisi ? new Color(0xE4E0FB) : CARTE);
                l.setForeground(TEXTE);
                return l;
            }
        };
    }

    /** Protège les caractères spéciaux du HTML (un pseudo « a<b » ne doit pas casser l'affichage). */
    private static String echapper(String texte) {
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Ajoute des marges intérieures à un composant.
     * @param c     composant
     * @param marge marge en pixels sur les quatre côtés
     * @param <T>   type du composant
     * @return le même composant, pour enchaîner
     */
    public static <T extends JComponent> T marges(T c, int marge) {
        c.setBorder(BorderFactory.createEmptyBorder(marge, marge, marge, marge));
        return c;
    }

    /**
     * Enveloppe un composant dans une zone de défilement à bordure fine.
     * @param c composant à faire défiler
     * @return la zone de défilement
     */
    public static JScrollPane defilement(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(BORDURE));
        sp.getViewport().setBackground(CARTE);
        return sp;
    }

    /**
     * Bouton plat aux coins arrondis, qui change de couleur au survol.
     * Dessiné à la main (paintComponent) pour avoir le même rendu sur tous les systèmes.
     */
    static class BoutonPlat extends JButton {

        private final Color fond;
        private final Color fondSurvol;
        private boolean survol = false;

        BoutonPlat(String texte, Color fond, Color fondSurvol, Color couleurTexte) {
            super(texte);
            this.fond = fond;
            this.fondSurvol = fondSurvol;
            setForeground(couleurTexte);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    survol = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    survol = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = survol && isEnabled() ? fondSurvol : fond;
            if (!isEnabled()) {
                c = new Color(0xE4E3EA);
            }
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, Math.max(d.height, 34));
        }
    }
}
