# Spatify — comprendre l'interface graphique

L'interface est écrite avec **Swing**, la bibliothèque graphique incluse dans
le JDK : il n'y a rien à installer. Ce guide explique comment elle est
construite et quelles notions elle utilise.

---

## 1. La bonne nouvelle : les règles n'ont pas bougé

```
   console/  (Console, Pagination)        gui/  (SpatifyGui, FenetreSpatify, Vue...)
                 \                             /
                  \_____ appellent les deux ___/
                               │
                      service/ Plateforme  ← mêmes règles, même code
                               │
                      modele/  Utilisateur, Chanson, ListeLecture...
```

L'interface graphique appelle **exactement les mêmes méthodes** de `Plateforme`
que la console (`recommander`, `sAbonner`, `fichesConsultables`...). Pour
l'interface seule, aucune ligne de `modele` ou `service` n'a été modifiée : c'est
la preuve concrète que séparer les couches était utile. Les options (section 5),
elles, ajoutent de nouvelles règles, donc de nouvelles classes dans `modele` et `service`.

---

## 2. Les classes du package `gui`

| Classe | Rôle |
|---|---|
| `SpatifyGui` | Point d'entrée : charge le CSV (fenêtre d'attente), puis ouvre la fenêtre |
| `FenetreSpatify` | La fenêtre (`JFrame`) : bascule entre connexion et écran principal |
| `EcranConnexion` | Formulaires de connexion et d'inscription |
| `EcranPrincipal` | Barre latérale à gauche + vue choisie au centre |
| `Vue` (abstraite) | Modèle commun des écrans : un titre, un contenu, `rafraichir()` |
| `VueRecherche` (4 modes), `VueArtistes`, `VueListes`, `VueListesARejoindre`, `VueLectureEnCours`, `VueRecommandations`, `VueAmis`, `VueFiches`, `VueComptes` | Les écrans de base, chacun une sous-classe de `Vue` |
| `TableChansons` | Tableau de chansons réutilisé par plusieurs vues |
| `DialogueChanson` | Fenêtre d'une chanson (écouter, ajouter, retirer, recommander) |
| `DialoguePublicite` | La publicité agaçante, bloquée 3 secondes |
| `Theme` | Couleurs, polices, boutons arrondis, style des tableaux et listes |
| `VueClassement` | Les chansons les plus écoutées par tous les membres (option) |
| `VueBlindTests` | Créer et gérer ses blind tests, voir ses invitations et les résultats (option) |
| `DialoguePartie` | Jouer à un blind test, question par question (option) |

On retrouve les notions du projet console :
- **`Vue` est abstraite**, et chaque écran redéfinit `rafraichir()`.
  `EcranPrincipal.afficher(cle)` appelle `vues.get(cle).rafraichir()` sans
  savoir de quelle vue il s'agit : c'est du **polymorphisme**, comme les
  droits des utilisateurs.
- **Le menu dépend des droits** : l'entrée « Comptes » n'est ajoutée que si
  `connecte.peutGererLesComptes()`, et le bouton « Recommander… » est grisé si
  `peutRecommander()` répond faux.

---

## 3. Les notions Swing utilisées

### Composants
Une interface Swing est un **arbre de composants** : une fenêtre (`JFrame`)
contient des panneaux (`JPanel`), qui contiennent des boutons (`JButton`), des
champs (`JTextField`), des étiquettes (`JLabel`), des listes (`JList`), des
tableaux (`JTable`)...

### Gestionnaires de disposition (layouts)
On ne place pas les composants au pixel près. On choisit une règle de disposition :

| Layout | Règle | Exemple dans Spatify |
|---|---|---|
| `BorderLayout` | 5 zones : NORTH, SOUTH, EAST, WEST, CENTER | barre latérale (WEST) + vue (CENTER) |
| `CardLayout` | une seule « carte » visible à la fois | changer de vue, connexion ↔ écran principal |
| `BoxLayout` | empile verticalement ou horizontalement | titre + sous-titre d'une vue |
| `FlowLayout` | les uns après les autres, comme du texte | rangée de boutons |
| `GridLayout` | grille de cases égales | les 4 chiffres d'une fiche |
| `GridBagLayout` | grille souple (ici : centrer la carte de connexion) | `EcranConnexion` |

### Événements
Un clic, une touche ou une sélection déclenchent un **événement**. On réagit
en enregistrant un **écouteur** :
```java
bouton.addActionListener(e -> rechercher());
```
`e -> rechercher()` est une lambda : « quand on clique, appelle `rechercher()` ».
Autres écouteurs utilisés : `MouseListener` (double-clic), `ListSelectionListener`
(sélection dans une liste), `DocumentListener` (texte tapé dans un champ, pour
vérifier le pseudo en direct).

### Modèle et vue pour les tableaux
Un `JTable` n'enregistre pas les données lui-même : il les **demande** à un
modèle (`AbstractTableModel`) qui répond à `getRowCount()`, `getColumnCount()`,
`getValueAt(ligne, colonne)`. Pour changer le contenu, on change le modèle et
on appelle `fireTableDataChanged()`. Le tri par clic sur l'en-tête vient d'un
`TableRowSorter`, auquel on donne un comparateur qui ignore les majuscules.

### Le fil de l'interface (EDT)
Swing n'est pas fait pour être utilisé depuis plusieurs fils d'exécution : tout
ce qui touche l'interface doit se passer dans **un seul fil**, l'EDT.
- `SwingUtilities.invokeLater(...)` : « exécute ce code dans le fil de l'interface ».
- `SwingWorker` : exécute un travail long (lire 74 Mo de CSV) **dans un autre
  fil**, puis revient dans le fil de l'interface avec `done()`. Sans lui, la
  fenêtre resterait figée pendant le chargement.
- `javax.swing.Timer` : déclenche une action à intervalles réguliers dans le
  fil de l'interface (le compte à rebours de la publicité).

### Fenêtres modales
`DialogueChanson` et `DialoguePublicite` sont des `JDialog` **modaux** : tant
qu'ils sont ouverts, on ne peut pas utiliser la fenêtre principale, et l'appel
à `setVisible(true)` attend leur fermeture. C'est pratique : dans
`EcranPrincipal.ouvrirChanson`, la ligne qui suit `setVisible(true)` rafraîchit
la vue, parce que la chanson a pu être ajoutée à une liste entre-temps.
`JOptionPane` fournit les petites fenêtres toutes faites (message, confirmation,
choix dans une liste).

### Dessin personnalisé
Le bouton arrondi (`Theme.BoutonPlat`) redéfinit `paintComponent(Graphics g)`
pour dessiner son fond lui-même. Le rendu est ainsi identique sous Windows,
macOS et Linux.

---

## 4. Le trajet d'un clic : « Écouter » quand on est Régulier

1. `DialogueChanson` : le bouton « Écouter » a pour écouteur `e -> ecouter()`.
2. `ecouter()` appelle `plateforme.ecouter(connecte, chanson)` : la **même**
   méthode que la console. Elle renvoie un message publicitaire ou `null`.
3. Si un message est renvoyé, `DialoguePublicite.afficher(...)` ouvre la
   publicité modale. Un `Timer` fait avancer la barre chaque seconde et active
   « Passer » au bout de 3 secondes. Jusque-là, la croix de fermeture est
   désactivée (`DO_NOTHING_ON_CLOSE`).
4. Quand la publicité est fermée, `setVisible(true)` rend la main, et les
   paroles s'affichent dans le `JTextArea`.

---

## 5. Les options du sujet : ce qu'elles ajoutent et les notions utilisées

### Notifications : une hiérarchie de classes
`Notification` est devenue **abstraite**, avec trois sous-classes :
`Recommandation`, `InvitationBlindTest` et `ResultatBlindTest`. Chacune redéfinit
`getTexte()`. Le message de bienvenue les affiche toutes avec la même boucle
(polymorphisme), tandis que les vues « Recommandations » et « Blind tests » ne
gardent que celles qui les concernent (`instanceof`).

### Blind tests
- `ModeJeu` est une **énumération** (`enum`) : TITRE, INTERPRETE, QCM. Une `enum`
  est une classe dont les seules instances possibles sont listées.
- `Extrait` (une chanson et une séquence de paroles) est **immuable**, comme `Chanson`.
- `BlindTest` regroupe les extraits, les invités et les scores. `estVerrouille()`
  devient vrai dès le premier invité : la plateforme refuse alors toute
  modification (exception `ActionInterditeException`).
- `PartieBlindTest` (dans `service`) pose les questions une par une. En mode QCM,
  les mauvaises propositions sont tirées au hasard dans le catalogue, puis mélangées
  avec `Collections.shuffle`. Une réponse est juste si elle donne les mêmes mots
  que la bonne réponse, une fois normalisés (minuscules, sans accents, sans ponctuation).
- Les droits suivent toujours le même principe : `peutCreerBlindTest()`
  (abstraite), `peutGerer(bt)` et `peutInviter(u)`, redéfinies par `Admin`.

### Recherches dans le catalogue
- **Préfixe** : les titres sont rangés dans un `TreeMap` (clés triées).
  `subMap(debut, debut + Character.MAX_VALUE)` renvoie d'un coup toutes les clés
  qui commencent par `debut`, sans parcourir les 57 650 titres.
- **Mots** : un **index inversé**, comme dans un moteur de recherche : pour
  chaque mot, la liste triée des numéros des chansons qui le contiennent. Chercher
  plusieurs mots revient à faire l'intersection de ces listes. L'index se construit
  en arrière-plan juste après le lancement (environ 1 s pour le jeu complet).
- **Séquence** : on prend les chansons qui contiennent tous les mots (grâce à
  l'index), puis on vérifie que les mots se suivent dans les paroles.
- `Normalizer` (package `java.text`) sépare chaque lettre de son accent, ce qui
  permet de supprimer les accents.

### Écoutes et tris
`Plateforme` compte les écoutes de chaque chanson pour tous les membres
(`chansonsLesPlusEcoutees()`), et `Utilisateur` compte ses écoutes et les
recommandations reçues par chanson. Dans l'interface, la liste « Trier par »
trie les colonnes du tableau (`RowSorter.SortKey`, ordre décroissant pour les
compteurs).

### Persistance
`Sauvegarde` utilise la **sérialisation** de Java : `ObjectOutputStream.writeObject(plateforme)`
écrit la plateforme **et tous les objets qu'elle référence** (membres, amis, listes,
notifications, blind tests). Il suffit que leurs classes implémentent l'interface
`Serializable`. Le catalogue est marqué `transient` : il n'est pas écrit, il est
relu depuis le CSV puis rattaché après le chargement. `serialVersionUID` est un
numéro de version de la classe : s'il change, une ancienne sauvegarde est refusée.
La fenêtre enregistre les données quand on la ferme (`WindowListener`), et la console
quand on quitte.

## 6. Pour aller encore plus loin (exercices)

- Changer `Theme.ACCENT` pour une autre couleur et relancer.
- Ajouter dans `DialogueChanson` un bouton « Copier les paroles ».
  Indice : `Toolkit.getDefaultToolkit().getSystemClipboard()`.
- Ajouter une vue « Statistiques » (sous-classe de `Vue`) qui affiche le nombre
  d'écoutes de l'utilisateur, et la déclarer dans le constructeur
  d'`EcranPrincipal` avec `ajouterVue(...)`.
- Ajouter un mode de blind test « titre ou interprète » où l'une des deux
  réponses suffit (nouvelle valeur dans `ModeJeu`, et un cas de plus dans
  `PartieBlindTest.repondre`).
- Rendre la recherche par préfixe insensible aux accents (« ete » trouverait
  « Été indien ») : indice, utiliser `CatalogueChansons.normaliser` pour les clés.
