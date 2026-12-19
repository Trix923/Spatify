package musique.gui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import musique.modele.Utilisateur;
import musique.service.Plateforme;
import musique.service.Sauvegarde;

/**
 * La fenêtre de l'application. Elle passe de l'écran de connexion à l'écran
 * principal (et inversement) avec un {@link CardLayout}.
 */
public class FenetreSpatify extends JFrame {

    private final Plateforme plateforme;
    private final Path sauvegarde;
    private final CardLayout cartes = new CardLayout();
    private final JPanel racine = new JPanel(cartes);
    private final EcranConnexion connexion;
    private EcranPrincipal principal;

    /**
     * Crée la fenêtre, sur l'écran de connexion.
     * @param plateforme plateforme (catalogue déjà chargé)
     * @param sauvegarde fichier où enregistrer les données à la fermeture
     */
    public FenetreSpatify(Plateforme plateforme, Path sauvegarde) {
        super("Spatify");
        this.plateforme = plateforme;
        this.sauvegarde = sauvegarde;
        // à la fermeture : on enregistre d'abord les données (option « persistance »)
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                fermer();
            }
        });
        setMinimumSize(new Dimension(980, 640));
        setSize(1180, 740);
        connexion = new EcranConnexion(this, plateforme);
        racine.add(connexion, "connexion");
        setContentPane(racine);
        setLocationRelativeTo(null);
    }

    /**
     * Ouvre l'écran principal pour un utilisateur qui vient de se connecter.
     * @param u utilisateur connecté
     */
    public void connecter(Utilisateur u) {
        if (principal != null) {
            racine.remove(principal);
        }
        principal = new EcranPrincipal(this, plateforme, u);   // un écran neuf par session
        racine.add(principal, "principal");
        cartes.show(racine, "principal");
        principal.accueillir();
    }

    /** Enregistre les données puis quitte (en demandant confirmation si l'enregistrement échoue). */
    private void fermer() {
        try {
            Sauvegarde.enregistrer(plateforme, sauvegarde);
        } catch (IOException e) {
            int reponse = JOptionPane.showConfirmDialog(this,
                "Impossible d'enregistrer les données :\n" + e.getMessage()
                + "\n\nQuitter quand même ? Les modifications seront perdues.",
                "Spatify", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (reponse != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
        System.exit(0);
    }

    /** Revient à l'écran de connexion. */
    public void deconnecter() {
        connexion.reinitialiser();
        cartes.show(racine, "connexion");
    }

    /**
     * Écran principal de la session en cours (pour les captures d'écran).
     * @return l'écran principal, ou null si personne n'est connecté
     */
    public EcranPrincipal getPrincipal() {
        return principal;
    }
}
