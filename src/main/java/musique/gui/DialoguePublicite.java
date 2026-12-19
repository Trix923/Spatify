package musique.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

/**
 * La « publicité agaçante » imposée aux membres Réguliers avant l'écoute :
 * on ne peut ni la passer ni fermer la fenêtre avant quelques secondes.
 */
public class DialoguePublicite extends JDialog {

    /** Durée minimale d'affichage, en secondes. */
    public static final int DUREE = 3;

    private int restant = DUREE;

    /**
     * Crée la fenêtre de publicité.
     * @param parent  composant au-dessus duquel s'afficher
     * @param message texte publicitaire
     */
    public DialoguePublicite(Component parent, String message) {
        super(SwingUtilities.getWindowAncestor(parent), "Publicité", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        JPanel contenu = new JPanel(new BorderLayout(0, 18));
        contenu.setBackground(new Color(0xFFF4D6));
        contenu.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));

        JLabel bandeau = new JLabel("PUBLICITÉ", SwingConstants.CENTER);
        bandeau.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        bandeau.setForeground(new Color(0x9A6B00));

        JLabel texte = new JLabel("<html><div style='text-align:center;width:340px'>"
            + message.replace("***", "").trim() + "</div></html>", SwingConstants.CENTER);
        texte.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        texte.setForeground(new Color(0x4A3500));

        JProgressBar barre = new JProgressBar(0, DUREE);
        barre.setValue(0);

        JButton passer = Theme.bouton("Passer dans " + DUREE + " s");
        passer.setEnabled(false);
        passer.addActionListener(e -> dispose());

        JPanel bas = new JPanel(new BorderLayout(0, 10));
        bas.setOpaque(false);
        bas.add(barre, BorderLayout.NORTH);
        bas.add(passer, BorderLayout.SOUTH);

        contenu.add(bandeau, BorderLayout.NORTH);
        contenu.add(texte, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        setContentPane(contenu);

        // une fois par seconde : on avance la barre ; à la fin, on autorise à passer
        Timer minuteur = new Timer(1000, null);
        minuteur.addActionListener(e -> {
            restant--;
            barre.setValue(DUREE - restant);
            if (restant > 0) {
                passer.setText("Passer dans " + restant + " s");
            } else {
                minuteur.stop();
                passer.setText("Passer la publicité");
                passer.setEnabled(true);
                setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            }
        });
        minuteur.start();

        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    /**
     * Affiche la publicité et attend qu'elle soit passée.
     * @param parent  composant parent
     * @param message texte publicitaire
     */
    public static void afficher(Component parent, String message) {
        new DialoguePublicite(parent, message).setVisible(true);
    }
}
