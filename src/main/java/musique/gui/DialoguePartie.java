package musique.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import musique.exception.SpatifyException;
import musique.modele.ModeJeu;
import musique.modele.Utilisateur;
import musique.service.PartieBlindTest;
import musique.service.Plateforme;

/**
 * Fenêtre de jeu d'un blind test : une question à la fois, réponse tapée
 * (modes titre et interprète) ou choisie (mode QCM), correction immédiate,
 * puis score final. Quitter en cours de partie compte les questions restantes
 * comme fausses : on ne peut pas voir les réponses puis rejouer.
 */
public class DialoguePartie extends JDialog {

    private final Plateforme plateforme;
    private final PartieBlindTest partie;

    private final JLabel numero = new JLabel(" ");
    private final JLabel score = new JLabel(" ");
    private final JLabel extrait = new JLabel(" ", SwingConstants.CENTER);
    private final CardLayout cartesReponse = new CardLayout();
    private final JPanel zoneReponse = new JPanel(cartesReponse);
    private final JTextField saisie = new JTextField();
    private final JPanel propositions = new JPanel(new GridLayout(0, 1, 0, 4));
    private final ButtonGroup groupe = new ButtonGroup();
    private final JLabel correction = new JLabel(" ", SwingConstants.CENTER);
    private final JButton valider = Theme.bouton("Valider");
    private final JButton suivant = Theme.bouton("Question suivante");
    private final CardLayout cartes = new CardLayout();
    private final JPanel racine = new JPanel(cartes);
    private final JPanel fin = new JPanel(new BorderLayout(0, 16));
    private boolean enregistree = false;

    /**
     * Crée la fenêtre et affiche la première question.
     * @param parent     composant au-dessus duquel s'afficher
     * @param plateforme plateforme (pour enregistrer le score)
     * @param partie     partie commencée
     */
    public DialoguePartie(Component parent, Plateforme plateforme, PartieBlindTest partie) {
        super(SwingUtilities.getWindowAncestor(parent), "Blind test : " + partie.getBlindTest().getNom(),
              ModalityType.APPLICATION_MODAL);
        this.plateforme = plateforme;
        this.partie = partie;

        // ----- écran d'une question -----
        numero.setFont(Theme.SOUS_TITRE);
        numero.setForeground(Theme.ACCENT);
        score.setFont(Theme.SOUS_TITRE);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(numero, BorderLayout.WEST);
        haut.add(score, BorderLayout.EAST);
        JLabel consigne = Theme.discret(consigne(partie.getBlindTest().getMode()));
        JPanel entete = new JPanel(new BorderLayout(0, 4));
        entete.setOpaque(false);
        entete.add(haut, BorderLayout.NORTH);
        entete.add(consigne, BorderLayout.SOUTH);

        extrait.setFont(new Font(Font.SERIF, Font.ITALIC, 22));
        extrait.setForeground(Theme.TEXTE);
        extrait.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, Theme.ACCENT),
            BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        extrait.setOpaque(true);
        extrait.setBackground(Theme.FOND);

        saisie.setFont(Theme.NORMAL.deriveFont(16f));
        saisie.addActionListener(e -> valider());
        JPanel zoneSaisie = new JPanel(new BorderLayout());
        zoneSaisie.setOpaque(false);
        zoneSaisie.add(saisie, BorderLayout.NORTH);
        propositions.setOpaque(false);
        zoneReponse.setOpaque(false);
        zoneReponse.add(zoneSaisie, "saisie");
        zoneReponse.add(propositions, "qcm");

        correction.setFont(Theme.SOUS_TITRE);
        valider.addActionListener(e -> valider());
        suivant.addActionListener(e -> suivant());
        JPanel boutons = new JPanel(new GridLayout(1, 2, 10, 0));
        boutons.setOpaque(false);
        boutons.add(valider);
        boutons.add(suivant);

        JPanel bas = new JPanel(new BorderLayout(0, 10));
        bas.setOpaque(false);
        bas.add(zoneReponse, BorderLayout.CENTER);
        bas.add(correction, BorderLayout.SOUTH);

        JPanel question = new JPanel(new BorderLayout(0, 18));
        question.setBackground(Theme.CARTE);
        question.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        question.add(entete, BorderLayout.NORTH);
        JPanel milieu = new JPanel(new BorderLayout(0, 18));
        milieu.setOpaque(false);
        milieu.add(extrait, BorderLayout.NORTH);
        milieu.add(bas, BorderLayout.CENTER);
        question.add(milieu, BorderLayout.CENTER);
        question.add(boutons, BorderLayout.SOUTH);

        fin.setBackground(Theme.CARTE);
        fin.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        racine.add(question, "question");
        racine.add(fin, "fin");
        setContentPane(racine);

        // fermer la fenêtre en cours de partie = abandonner (questions restantes fausses)
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quitter();
            }
        });

        afficherQuestion();
        setSize(new Dimension(640, 560));
        setLocationRelativeTo(parent);
    }

    private static String consigne(ModeJeu mode) {
        switch (mode) {
            case TITRE:
                return "Tapez le titre de la chanson (majuscules, accents et ponctuation ignorés).";
            case INTERPRETE:
                return "Tapez le nom de l'interprète (majuscules, accents et ponctuation ignorés).";
            default:
                return "Choisissez le bon titre et le bon interprète.";
        }
    }

    private void afficherQuestion() {
        numero.setText("Question " + partie.getNumero() + " / " + partie.getNbQuestions());
        score.setText("Score : " + partie.getScore());
        extrait.setText("<html><div style='text-align:center;width:460px'>« "
            + partie.questionCourante().getTexte() + " »</div></html>");
        correction.setText(" ");
        valider.setEnabled(true);
        suivant.setEnabled(false);
        if (partie.getBlindTest().getMode() == ModeJeu.QCM) {
            propositions.removeAll();
            for (javax.swing.AbstractButton b : java.util.Collections.list(groupe.getElements())) {
                groupe.remove(b);
            }
            for (String p : partie.getPropositions()) {
                JRadioButton choix = new JRadioButton(p);
                choix.setFont(Theme.NORMAL);
                choix.setOpaque(false);
                choix.setActionCommand(p);
                groupe.add(choix);
                propositions.add(choix);
            }
            cartesReponse.show(zoneReponse, "qcm");
        } else {
            saisie.setText("");
            saisie.setEnabled(true);
            cartesReponse.show(zoneReponse, "saisie");
            saisie.requestFocusInWindow();
        }
        propositions.revalidate();
    }

    private void valider() {
        if (!valider.isEnabled()) {
            return;
        }
        String reponse;
        if (partie.getBlindTest().getMode() == ModeJeu.QCM) {
            if (groupe.getSelection() == null) {
                correction.setForeground(Theme.TEXTE_DOUX);
                correction.setText("Choisissez une proposition.");
                return;
            }
            reponse = groupe.getSelection().getActionCommand();
        } else {
            reponse = saisie.getText();
            if (reponse.isBlank()) {
                return;
            }
        }
        String attendue = partie.bonneReponse();   // à lire AVANT repondre(), qui passe à la suite
        boolean juste = partie.repondre(reponse);
        correction.setForeground(juste ? new Color(0x2E8B57) : Theme.DANGER);
        correction.setText(juste ? "Bonne réponse !" : "Raté : c'était « " + attendue + " »");
        score.setText("Score : " + partie.getScore());
        valider.setEnabled(false);
        saisie.setEnabled(false);
        for (Component c : propositions.getComponents()) {
            c.setEnabled(false);
        }
        suivant.setText(partie.estTerminee() ? "Voir le résultat" : "Question suivante");
        suivant.setEnabled(true);
        suivant.requestFocusInWindow();
    }

    private void suivant() {
        if (partie.estTerminee()) {
            terminer();
        } else {
            afficherQuestion();
        }
    }

    /** Enregistre le score et affiche l'écran de fin avec le classement actuel. */
    private void terminer() {
        try {
            if (!enregistree) {
                plateforme.terminerPartie(partie);
                enregistree = true;
            }
        } catch (SpatifyException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Blind test", JOptionPane.ERROR_MESSAGE);
        }
        fin.removeAll();
        JLabel titre = Theme.titre("Partie terminée");
        JLabel resultat = new JLabel(partie.getScore() + " / " + partie.getNbQuestions());
        resultat.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 52));
        resultat.setForeground(Theme.ACCENT);
        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        haut.add(titre);
        haut.add(resultat);
        haut.add(Theme.discret("bonne(s) réponse(s). Classement actuel :"));

        JPanel classement = new JPanel(new GridLayout(0, 1, 0, 4));
        classement.setOpaque(false);
        int rang = 1;
        for (Map.Entry<Utilisateur, Integer> r : partie.getBlindTest().getResultats()) {
            JLabel ligne = new JLabel(rang++ + ".  " + r.getKey().getPseudo() + "  —  " + r.getValue()
                + " / " + partie.getNbQuestions()
                + (r.getKey() == partie.getJoueur() ? "   (vous)" : ""));
            ligne.setFont(r.getKey() == partie.getJoueur() ? Theme.SOUS_TITRE : Theme.NORMAL);
            classement.add(ligne);
        }
        JButton fermer = Theme.bouton("Fermer");
        fermer.addActionListener(e -> dispose());
        fin.add(haut, BorderLayout.NORTH);
        JPanel enHaut = new JPanel(new BorderLayout());   // garde les lignes serrées en haut
        enHaut.setOpaque(false);
        enHaut.add(classement, BorderLayout.NORTH);
        fin.add(enHaut, BorderLayout.CENTER);
        fin.add(fermer, BorderLayout.SOUTH);
        cartes.show(racine, "fin");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    }

    /** Fermeture en cours de partie : les questions restantes comptent comme fausses. */
    private void quitter() {
        if (enregistree) {
            dispose();
            return;
        }
        int reponse = JOptionPane.showConfirmDialog(this,
            "Abandonner la partie ? Les questions restantes compteront comme fausses\n"
            + "et vous ne pourrez pas rejouer.", "Abandonner", JOptionPane.YES_NO_OPTION);
        if (reponse != JOptionPane.YES_OPTION) {
            return;
        }
        while (!partie.estTerminee()) {
            partie.repondre("");
        }
        terminer();
        dispose();
    }

    /**
     * Joue une partie : ouvre la fenêtre et attend qu'elle soit fermée.
     * @param parent     composant parent
     * @param plateforme plateforme
     * @param partie     partie commencée
     */
    public static void jouer(Component parent, Plateforme plateforme, PartieBlindTest partie) {
        new DialoguePartie(parent, plateforme, partie).setVisible(true);
    }
}
