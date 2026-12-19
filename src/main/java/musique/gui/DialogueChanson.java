package musique.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Random;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import musique.exception.SpatifyException;
import musique.modele.BlindTest;
import musique.modele.Chanson;
import musique.modele.ListeLecture;
import musique.modele.Utilisateur;
import musique.service.Plateforme;

/**
 * Fenêtre d'une chanson : écouter (paroles), ajouter à une liste,
 * retirer d'une liste, recommander à un ami.
 * Toutes les règles sont vérifiées par {@link Plateforme} : ici on ne fait qu'afficher.
 */
public class DialogueChanson extends JDialog {

    private final Plateforme plateforme;
    private final Utilisateur connecte;
    private final Chanson chanson;
    private final JTextArea paroles = new JTextArea();
    private final JLabel compteurs = Theme.discret(" ");

    /**
     * Crée la fenêtre.
     * @param parent     composant au-dessus duquel s'afficher
     * @param plateforme plateforme
     * @param connecte   utilisateur connecté
     * @param chanson    chanson ouverte
     */
    public DialogueChanson(Component parent, Plateforme plateforme, Utilisateur connecte,
                           Chanson chanson) {
        super(SwingUtilities.getWindowAncestor(parent), chanson.getTitre(),
              ModalityType.APPLICATION_MODAL);
        this.plateforme = plateforme;
        this.connecte = connecte;
        this.chanson = chanson;

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setBackground(Theme.CARTE);
        contenu.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        // en-tête : titre et artiste
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        JLabel titre = Theme.titre(chanson.getTitre());
        JLabel artiste = new JLabel(chanson.getArtiste());
        artiste.setFont(Theme.SOUS_TITRE);
        artiste.setForeground(Theme.ACCENT);
        entete.add(titre);
        entete.add(artiste);
        entete.add(compteurs);
        majCompteurs();

        // boutons d'action
        JButton ecouter = Theme.bouton("Écouter");
        JButton ajouter = Theme.boutonSecondaire("Ajouter à une liste…");
        JButton retirer = Theme.boutonSecondaire("Retirer d'une liste…");
        JButton recommander = Theme.boutonSecondaire("Recommander…");
        JButton blindTest = Theme.boutonSecondaire("Ajouter à un blind test…");
        if (!connecte.peutCreerBlindTest()) {
            blindTest.setEnabled(false);
            blindTest.setToolTipText("Votre profil ne permet pas de créer de blind test.");
        }
        blindTest.addActionListener(e -> ajouterAUnBlindTest());
        if (!connecte.peutRecommander()) {
            recommander.setEnabled(false);
            recommander.setToolTipText("Votre profil ne permet pas de recommander des chansons.");
        }
        ecouter.addActionListener(e -> ecouter());
        ajouter.addActionListener(e -> ajouterAUneListe());
        retirer.addActionListener(e -> retirerDUneListe());
        recommander.addActionListener(e -> recommander());

        JPanel actions = new JPanel(new GridLayout(2, 3, 8, 8));
        actions.setOpaque(false);
        actions.add(ecouter);
        actions.add(ajouter);
        actions.add(retirer);
        actions.add(recommander);
        actions.add(blindTest);

        JPanel haut = new JPanel(new BorderLayout(0, 14));
        haut.setOpaque(false);
        haut.add(entete, BorderLayout.NORTH);
        haut.add(actions, BorderLayout.SOUTH);

        // paroles, affichées seulement après « Écouter »
        paroles.setEditable(false);
        paroles.setLineWrap(true);
        paroles.setWrapStyleWord(true);
        paroles.setFont(new Font(Font.SERIF, Font.PLAIN, 16));
        paroles.setForeground(Theme.TEXTE_DOUX);
        paroles.setText("Cliquez sur « Écouter » pour afficher les paroles.");
        paroles.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(Theme.defilement(paroles), BorderLayout.CENTER);
        setContentPane(contenu);
        setSize(new Dimension(720, 600));
        setLocationRelativeTo(parent);
    }

    /** Écoute : publicité éventuelle (Régulier), puis affichage des paroles. */
    private void ecouter() {
        String publicite = plateforme.ecouter(connecte, chanson);
        if (publicite != null) {
            DialoguePublicite.afficher(this, publicite);
        }
        paroles.setForeground(Theme.TEXTE);
        paroles.setText(chanson.getParoles());
        paroles.setCaretPosition(0);
        majCompteurs();
    }

    private void majCompteurs() {
        compteurs.setText("Écoutée " + connecte.getNbEcoutes(chanson) + " fois par vous · "
            + plateforme.getNbEcoutesGlobales(chanson) + " fois sur Spatify · recommandée "
            + connecte.getNbRecommandations(chanson) + " fois par vos amis");
    }

    /**
     * Ajoute un extrait de cette chanson à un blind test pas encore envoyé (option).
     * On choisit le blind test, puis la ligne de paroles qui servira d'extrait.
     */
    private void ajouterAUnBlindTest() {
        List<BlindTest> modifiables = new ArrayList<>();
        for (BlindTest bt : plateforme.blindTestsGeres(connecte)) {
            if (!bt.estVerrouille()) {
                modifiables.add(bt);
            }
        }
        BlindTest bt = choisir("Ajouter « " + chanson.getTitre() + " » à quel blind test ?", modifiables,
            "Aucun blind test modifiable : créez-en un dans « Blind tests » "
            + "(un blind test déjà envoyé ne peut plus être modifié).");
        if (bt == null) {
            return;
        }
        List<String> lignes = chanson.getLignes();
        JComboBox<String> choixExtrait = new JComboBox<>(lignes.toArray(new String[0]));
        choixExtrait.setEditable(true);   // on peut aussi modifier ou raccourcir l'extrait
        if (!lignes.isEmpty()) {
            choixExtrait.setSelectedIndex(new Random().nextInt(lignes.size()));
        }
        JPanel formulaire = new JPanel(new GridLayout(0, 1, 0, 6));
        formulaire.add(new JLabel("Extrait de paroles montré aux joueurs (modifiable) :"));
        formulaire.add(choixExtrait);
        if (JOptionPane.showConfirmDialog(this, formulaire, "Extrait pour « " + bt.getNom() + " »",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String texte = String.valueOf(choixExtrait.getSelectedItem());
            if (plateforme.ajouterExtrait(connecte, bt, chanson, texte)) {
                info("Extrait ajouté au blind test « " + bt.getNom() + " ».");
            } else {
                info("Cette chanson est déjà dans le blind test « " + bt.getNom() + " ».");
            }
        } catch (SpatifyException e) {
            erreur(e);
        }
    }

    private void ajouterAUneListe() {
        ListeLecture liste = choisir("Ajouter « " + chanson.getTitre() + " » à quelle liste ?",
            plateforme.listesDe(connecte),
            "Vous n'avez encore aucune liste : créez-en une dans « Mes listes ».");
        if (liste == null) {
            return;
        }
        try {
            if (plateforme.ajouterALaListe(connecte, liste, chanson)) {
                info("Ajoutée à « " + liste.getNom() + " ».");
            } else {
                info("Cette chanson est déjà dans « " + liste.getNom() + " ».");
            }
        } catch (SpatifyException e) {
            erreur(e);
        }
    }

    private void retirerDUneListe() {
        ListeLecture liste = choisir("Retirer « " + chanson.getTitre() + " » de quelle liste ?",
            plateforme.listesContenant(connecte, chanson),
            "Cette chanson n'est dans aucune de vos listes.");
        if (liste == null) {
            return;
        }
        try {
            plateforme.retirerDeLaListe(connecte, liste, chanson);
            info("Retirée de « " + liste.getNom() + " ».");
        } catch (SpatifyException e) {
            erreur(e);
        }
    }

    private void recommander() {
        Utilisateur ami = choisir("Recommander « " + chanson.getTitre() + " » à :",
            plateforme.destinatairesPossibles(connecte),
            "Vous n'avez aucun ami à qui recommander cette chanson.");
        if (ami == null) {
            return;
        }
        try {
            plateforme.recommander(connecte, ami, chanson);
            info("Recommandation envoyée à " + ami.getPseudo() + ".");
        } catch (SpatifyException e) {
            erreur(e);
        }
    }

    /**
     * Fait choisir un élément dans une liste déroulante.
     * @param <T>      type des éléments
     * @param question question posée
     * @param choix    éléments proposés
     * @param siVide   message affiché si la liste est vide
     * @return l'élément choisi, ou null (annulation ou liste vide)
     */
    @SuppressWarnings("unchecked")
    private <T> T choisir(String question, List<T> choix, String siVide) {
        if (choix.isEmpty()) {
            info(siVide);
            return null;
        }
        Object[] tableau = choix.toArray();
        return (T) JOptionPane.showInputDialog(this, question, getTitle(),
            JOptionPane.QUESTION_MESSAGE, null, tableau, tableau[0]);
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.INFORMATION_MESSAGE);
    }

    private void erreur(SpatifyException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Action impossible",
            JOptionPane.ERROR_MESSAGE);
    }
}
