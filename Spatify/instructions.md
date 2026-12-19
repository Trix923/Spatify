# Spatify — version avec interface graphique et toutes les options

Copie du projet Spatify à laquelle on a ajouté une interface graphique (Swing)
et **toutes les parties optionnelles** du sujet.
**Ce n'est pas la version à rendre** : c'est une extension pour aller plus loin.
Les options ont demandé de compléter `modele` et `service` (nouvelles classes,
nouvelles méthodes) ; tout ce qui existait dans le projet rendu fonctionne de la
même façon. La console fonctionne toujours (sans les blind tests, qui se jouent
dans l'interface).

## Lancer
Placer `spotify_millsongdata.csv` dans `data/`, puis depuis la racine du projet :

    mvn package
    java -jar target/spatify-interface-1.0.jar                    interface graphique
    java -jar target/spatify-interface-1.0.jar data/extrait.csv   interface, petit jeu de test
    java -cp target/spatify-interface-1.0.jar musique.Main        version console

Dans VS Code : ouvrir `src/main/java/musique/gui/SpatifyGui.java` et cliquer sur
« Run » au-dessus de `main`.

Si le fichier CSV est introuvable, l'interface propose de le choisir.
Compte administrateur : `admin` / `admin`.

## Ce que propose l'interface
- Connexion / inscription, avec vérification du pseudo pendant la frappe.
- Barre latérale : Rechercher, Artistes (avec filtre), Mes listes, Listes à
  rejoindre, Lecture en cours, Recommandations (avec le nombre de nouvelles),
  Amis, Fiches, et Comptes pour l'admin.
- Tableaux de chansons : clic sur l'en-tête « Titre » pour trier par titre,
  clic sur « N° » pour revenir à l'ordre d'ajout, double-clic pour ouvrir.
- Fenêtre d'une chanson : Écouter (paroles), Ajouter à une liste, Retirer
  d'une liste, Recommander (grisé si le profil ne le permet pas).
- Publicité des Réguliers : fenêtre impossible à fermer pendant 3 secondes.

## Les options du sujet (toutes traitées)
| Option | Où |
|---|---|
| Blind tests : création (NiveauPlus, Admin), extraits de paroles, 3 modes de jeu, invitations aux amis, verrouillage dès le premier envoi, résultats par score décroissant | menu « Blind tests », et « Ajouter à un blind test… » dans une chanson |
| Notifications : invitation à un blind test, nouveaux résultats (créateur et participants) | message à la connexion, compteur du menu « Blind tests » |
| Recherche des titres par préfixe | Rechercher → « Début du titre » |
| Recherche par mots dans les paroles (tous les mots, dans n'importe quel ordre) | Rechercher → « Mots dans les paroles » |
| Recherche par séquence de mots (extrait de paroles) | Rechercher → « Extrait des paroles » |
| Navigation par nombre d'écoutes globales | menu « Les plus écoutées » |
| Tri par écoutes personnelles et par recommandations d'amis | liste « Trier par » au-dessus de chaque tableau |
| Interface humain-machine complexe | toute l'interface graphique |
| Persistance des données | fichier `spatify.sav`, à côté du CSV : enregistré à la fermeture, rechargé au lancement (interface et console) |

Majuscules, accents et ponctuation sont ignorés dans les recherches dans les
paroles et dans les réponses des blind tests (« la ville dort » = « La Ville Dort ! »).
Pour repartir de zéro, il suffit de supprimer `spatify.sav`.

## Tests
`mvn test` lance 50 tests JUnit, dont 20 pour les options
(`RecherchesTest`, `OptionsPlateformeTest`, `SauvegardeTest`).

Voir `rapport/guide_interface.md` pour comprendre comment c'est construit.
