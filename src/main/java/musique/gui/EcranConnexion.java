package musique.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.SwingConstants;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import musique.exception.SpatifyException;
import musique.modele.Utilisateur;
import musique.service.Plateforme;

/**
 * Premier écran : connexion ou inscription.
 * La disponibilité du pseudo est vérifiée pendant la frappe.
 */
public class EcranConnexion extends JPanel {

    private final Plateforme plateforme;
    private final FenetreSpatify fenetre;
    private final CardLayout cartes = new CardLayout();
    private final JPanel formulaires = new JPanel(cartes);
    private final JLabel ongletConnexion = onglet("Connexion");
    private final JLabel ongletInscription = onglet("Inscription");

    // onglet Connexion
    private final JTextField pseudoConnexion = champ();
    private final JPasswordField mdpConnexion = new JPasswordField();
    private final JLabel erreurConnexion = message();

    // onglet Inscription
    private final JTextField pseudoInscription = champ();
    private final JPasswordField mdpInscription = new JPasswordField();
    private final JLabel etatPseudo = message();
    private final JRadioButton choixNiveauPlus = new JRadioButton("NiveauPlus", true);
    private final JRadioButton choixRegulier = new JRadioButton("Régulier");
    private final JLabel erreurInscription = message();

    /**
     * Crée l'écran.
     * @param fenetre    fenêtre principale, prévenue quand quelqu'un se connecte
     * @param plateforme plateforme
     */
    public EcranConnexion(FenetreSpatify fenetre, Plateforme plateforme) {
        super(new GridBagLayout());   // GridBagLayout sans contrainte : la carte est centrée
        this.fenetre = fenetre;
        this.plateforme = plateforme;
        setBackground(Theme.LATERAL);

        JPanel carte = new JPanel(new BorderLayout(0, 18));
        carte.setBackground(Theme.CARTE);
        carte.setBorder(BorderFactory.createEmptyBorder(30, 34, 30, 34));
        carte.setPreferredSize(new Dimension(420, 520));

        JPanel logo = new JPanel();
        logo.setOpaque(false);
        logo.setLayout(new BoxLayout(logo, BoxLayout.Y_AXIS));
        JLabel nom = new JLabel("Spatify");
        nom.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        nom.setForeground(Theme.ACCENT);
        logo.add(nom);
        logo.add(Theme.discret("Écoutez, partagez, recommandez."));

        // sélecteur maison « Connexion | Inscription » au lieu d'un JTabbedPane
        JPanel selecteur = new JPanel(new GridLayout(1, 2));
        selecteur.setOpaque(false);
        selecteur.add(ongletConnexion);
        selecteur.add(ongletInscription);
        ongletConnexion.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                montrer(true);
            }
        });
        ongletInscription.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                montrer(false);
            }
        });
        formulaires.setOpaque(false);
        formulaires.add(ongletConnexion(), "connexion");
        formulaires.add(ongletInscription(), "inscription");
        montrer(true);

        JPanel centre = new JPanel(new BorderLayout(0, 6));
        centre.setOpaque(false);
        centre.add(selecteur, BorderLayout.NORTH);
        centre.add(formulaires, BorderLayout.CENTER);

        carte.add(logo, BorderLayout.NORTH);
        carte.add(centre, BorderLayout.CENTER);
        add(carte);
    }

    private JPanel ongletConnexion() {
        JButton bouton = Theme.bouton("Se connecter");
        bouton.addActionListener(e -> connexion());
        mdpConnexion.addActionListener(e -> connexion());   // Entrée dans le mot de passe
        JPanel p = formulaire(
            etiquette("Pseudo"), pseudoConnexion,
            etiquette("Mot de passe"), mdpConnexion,
            erreurConnexion, bouton,
            Theme.discret("Compte administrateur par défaut : admin / admin"));
        return p;
    }

    private JPanel ongletInscription() {
        ButtonGroup groupe = new ButtonGroup();
        groupe.add(choixNiveauPlus);
        groupe.add(choixRegulier);
        JPanel profils = new JPanel(new GridLayout(2, 1));
        profils.setOpaque(false);
        profils.add(choixProfil(choixNiveauPlus, "Recommandations et listes collaboratives"));
        profils.add(choixProfil(choixRegulier, "Listes privées, avec publicités"));

        pseudoInscription.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                verifierPseudo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                verifierPseudo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                verifierPseudo();
            }
        });

        JButton bouton = Theme.bouton("Créer mon compte");
        bouton.addActionListener(e -> inscription());
        return formulaire(
            etiquette("Pseudo"), pseudoInscription, etatPseudo,
            etiquette("Mot de passe"), mdpInscription,
            etiquette("Profil"), profils,
            erreurInscription, bouton);
    }

    /** Indique en direct si le pseudo tapé est libre. */
    private void verifierPseudo() {
        String pseudo = pseudoInscription.getText().trim();
        if (pseudo.isEmpty()) {
            etatPseudo.setText(" ");
        } else if (pseudo.contains(" ")) {
            afficher(etatPseudo, "Pas d'espace dans le pseudo.", Theme.DANGER);
        } else if (plateforme.pseudoDisponible(pseudo)) {
            afficher(etatPseudo, "Pseudo disponible", new Color(0x2E8B57));
        } else {
            afficher(etatPseudo, "Pseudo déjà utilisé", Theme.DANGER);
        }
    }

    private void connexion() {
        try {
            Utilisateur u = plateforme.connecter(pseudoConnexion.getText(),
                                                 new String(mdpConnexion.getPassword()));
            mdpConnexion.setText("");
            erreurConnexion.setText(" ");
            fenetre.connecter(u);
        } catch (SpatifyException e) {
            afficher(erreurConnexion, e.getMessage(), Theme.DANGER);
        }
    }

    private void inscription() {
        try {
            Utilisateur u = plateforme.inscrire(pseudoInscription.getText(),
                new String(mdpInscription.getPassword()), choixNiveauPlus.isSelected());
            // inscription réussie : on bascule sur l'onglet Connexion, pseudo pré-rempli
            pseudoConnexion.setText(u.getPseudo());
            afficher(erreurConnexion, "Compte " + u + " créé : connectez-vous.", new Color(0x2E8B57));
            pseudoInscription.setText("");
            mdpInscription.setText("");
            erreurInscription.setText(" ");
            montrer(true);
            mdpConnexion.requestFocusInWindow();
        } catch (SpatifyException e) {
            afficher(erreurInscription, e.getMessage(), Theme.DANGER);
        }
    }

    /** Remet l'écran à zéro (après une déconnexion). */
    public void reinitialiser() {
        mdpConnexion.setText("");
        erreurConnexion.setText(" ");
        montrer(true);
    }

    /**
     * Affiche le formulaire de connexion ou celui d'inscription.
     * @param connexion vrai pour la connexion, faux pour l'inscription
     */
    void montrer(boolean connexion) {
        cartes.show(formulaires, connexion ? "connexion" : "inscription");
        styleOnglet(ongletConnexion, connexion);
        styleOnglet(ongletInscription, !connexion);
    }

    private static JLabel onglet(String texte) {
        JLabel l = new JLabel(texte, SwingConstants.CENTER);
        l.setFont(Theme.SOUS_TITRE.deriveFont(14f));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return l;
    }

    /** Onglet actif : texte coloré et trait épais dessous ; inactif : gris et trait fin. */
    private static void styleOnglet(JLabel l, boolean actif) {
        l.setForeground(actif ? Theme.ACCENT : Theme.TEXTE_DOUX);
        l.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, actif ? 3 : 1, 0, actif ? Theme.ACCENT : Theme.BORDURE),
            BorderFactory.createEmptyBorder(8, 0, actif ? 6 : 8, 0)));
    }

    // ----- petits utilitaires de mise en page -----

    private static JPanel formulaire(JComponent... composants) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.CARTE);
        p.setBorder(BorderFactory.createEmptyBorder(16, 4, 4, 4));
        for (JComponent c : composants) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (c instanceof JTextField) {
                c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
                c.setFont(Theme.NORMAL);
            }
            p.add(c);
            p.add(Box.createVerticalStrut(c instanceof JLabel ? 4 : 10));
        }
        return p;
    }

    private static JTextField champ() {
        return new JTextField();
    }

    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.SOUS_TITRE.deriveFont(13f));
        l.setForeground(Theme.TEXTE);
        return l;
    }

    private static JLabel message() {
        JLabel l = new JLabel(" ");
        l.setFont(Theme.PETIT);
        return l;
    }

    private static void afficher(JLabel l, String texte, Color couleur) {
        l.setForeground(couleur);
        l.setText(texte);
    }

    private static JPanel choixProfil(JRadioButton bouton, String description) {
        bouton.setOpaque(false);
        bouton.setFont(Theme.NORMAL);
        JLabel detail = Theme.discret(description);
        detail.setBorder(BorderFactory.createEmptyBorder(0, 26, 0, 0));   // aligné sous le texte du bouton
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(bouton, BorderLayout.NORTH);
        p.add(detail, BorderLayout.CENTER);
        return p;
    }
}
