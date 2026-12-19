package musique.gui;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import musique.modele.Utilisateur;
import musique.service.Plateforme;

/**
 * Un écran affiché au centre de la fenêtre principale (recherche, listes, amis...).
 * <p>
 * Chaque vue concrète construit son contenu et redéfinit {@link #rafraichir()},
 * appelée à chaque fois qu'on l'affiche : les données ont pu changer entre-temps
 * (une liste supprimée, un nouvel ami...).
 * </p>
 */
public abstract class Vue extends JPanel {

    /** L'écran principal, qui donne accès à la plateforme et à l'utilisateur connecté. */
    protected final EcranPrincipal ecran;
    private final JLabel sousTitre = Theme.discret(" ");

    /**
     * Construit le cadre commun : un titre, un sous-titre, puis le contenu.
     * @param ecran écran principal
     * @param titre titre affiché en haut de la vue
     */
    protected Vue(EcranPrincipal ecran, String titre) {
        super(new BorderLayout(0, 16));
        this.ecran = ecran;
        setBackground(Theme.FOND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.add(Theme.titre(titre));
        entete.add(sousTitre);
        add(entete, BorderLayout.NORTH);
    }

    /**
     * Place le contenu principal de la vue.
     * @param contenu composant à afficher sous le titre
     */
    protected void setContenu(JComponent contenu) {
        add(contenu, BorderLayout.CENTER);
    }

    /**
     * Change le texte gris affiché sous le titre.
     * @param texte nouveau sous-titre
     */
    protected void setSousTitre(String texte) {
        sousTitre.setText(texte);
    }

    /**
     * Raccourci vers la plateforme.
     * @return la plateforme
     */
    protected Plateforme plateforme() {
        return ecran.getPlateforme();
    }

    /**
     * Raccourci vers l'utilisateur connecté.
     * @return l'utilisateur connecté
     */
    protected Utilisateur connecte() {
        return ecran.getConnecte();
    }

    /** Met à jour l'affichage avec les données actuelles. */
    public abstract void rafraichir();
}
