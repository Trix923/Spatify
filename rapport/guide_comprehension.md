# Spatify — guide pour comprendre (et défendre) le projet

> Dans cette copie « interface + options », ce guide décrit la base commune avec le
> projet rendu. Ce qui a été ajouté (interface, notifications en plusieurs classes,
> blind tests, recherches, sauvegarde) est expliqué dans `guide_interface.md`.

Ce guide sert à comprendre chaque fichier avant de le rendre. Le prof accepte
l'aide de l'IA à condition que tu comprennes tout ce que tu rends : chaque
section se termine par ce que tu dois savoir expliquer sans regarder le code.

---

## 1. L'idée générale en 30 secondes

Spatify est rangé en **quatre couches**, chacune dans son package :

```
   ┌────────────────────────────────────────────────┐
   │ console   Console, Pagination                  │  ce que voit l'utilisateur :
   │           (menus, saisies, affichage)          │  System.out, Scanner
   └──────────────────────┬─────────────────────────┘
                          │ appelle
   ┌──────────────────────▼─────────────────────────┐
   │ service   Plateforme, CatalogueChansons,       │  les RÈGLES du sujet :
   │           Publicite                            │  qui a le droit de quoi
   └──────────────────────┬─────────────────────────┘
                          │ manipule
   ┌──────────────────────▼─────────────────────────┐
   │ modele    Chanson, Utilisateur (+ Admin,       │  les DONNÉES
   │           NiveauPlus, Regulier), ListeLecture, │
   │           Notification                         │
   └────────────────────────────────────────────────┘
   exception : les erreurs métier, utilisées par service et console
```

**La règle d'or :** une couche ne connaît que celle du dessous.
- `modele` et `service` ne font **aucun** `System.out.println`.
- `console` ne contient **aucune** règle : elle demande à `Plateforme`, qui
  répond ou lève une exception, et elle affiche le résultat.

Pourquoi ? On peut tester les règles sans clavier (c'est ce que font les tests
JUnit), et on pourrait remplacer la console par une interface graphique sans
toucher aux règles.

---

## 2. Suivre une action de bout en bout : « alice recommande une chanson à bob »

C'est le meilleur exercice pour comprendre comment les fichiers s'emboîtent.

1. **`Console.recommander(chanson)`** : alice a choisi « Recommander à un ami ».
   La console demande à `Plateforme` la liste des destinataires possibles et
   l'affiche avec `Pagination.choisir(...)`. alice choisit bob.
2. **`Plateforme.recommander(alice, bob, chanson)`** vérifie les droits :
   - `alice.peutRecommander()` ? alice est un `NiveauPlus` → `true` ;
   - `alice.peutRecommanderA(bob)` ? → `true` s'ils sont amis.
   Si une règle n'est pas respectée → `throw new ActionInterditeException(...)`.
3. Sinon, elle crée une **`Notification`** (expéditeur alice, la chanson) et la
   donne à bob : `bob.recevoirNotification(...)`.
4. De retour dans la console : si une exception a été levée, le `catch`
   affiche `"Erreur : " + e.getMessage()` ; sinon « Recommandation envoyée ».
5. À la prochaine connexion de bob, `Console.afficherNouvellesNotifications()`
   affiche les notifications pas encore lues, puis les marque comme lues.

Le point clé est à l'étape 2 : `Plateforme` ne teste **jamais** le type de
l'utilisateur (pas de `if (alice instanceof NiveauPlus)`). Elle appelle
`peutRecommander()`, et c'est **la classe réelle de l'objet** qui répond : c'est
le **polymorphisme**.

---

## 3. Fichier par fichier (dans l'ordre conseillé de lecture)

### 3.1 `Main.java` — le point d'entrée
Charge le CSV (chemin donné en argument, sinon `data/spotify_millsongdata.csv`),
crée la `Plateforme`, puis lance `Console.demarrer()`. Le constructeur est
`private` : on ne crée jamais d'objet `Main`, la classe ne sert qu'à lancer.

**À savoir expliquer :** pourquoi `main` est `static` (la JVM l'appelle avant
qu'un objet n'existe) ; ce que contient `args` (les mots tapés après le nom
du JAR).

### 3.2 `modele/Chanson.java` — une chanson
Quatre attributs `private final` : titre, artiste, paroles, lien.
- **Immuable** : tout est `final` et il n'y a pas de setter, comme `Complexe`
  au TP3. Une chanson du catalogue ne change jamais.
- **`equals` / `hashCode` sur le lien** : plusieurs chansons ont le même titre
  (57 650 liens pour 44 824 titres), donc le titre ne peut pas servir
  d'identifiant. `hashCode` est redéfini avec `equals`, sinon `contains` et
  les `HashMap` ne fonctionneraient pas correctement.
- **`PAR_TITRE`** : un `Comparator<Chanson>` (`static final`, partagé) qui trie
  par titre puis par artiste, en ignorant les majuscules. C'est la seule
  **lambda** du projet : `(a, b) -> { ... }` est une petite fonction qui reçoit
  deux chansons et renvoie un nombre négatif si `a` vient avant `b`, 0 en cas
  d'égalité, un nombre positif sinon. `compareToIgnoreCase` fait la même
  chose pour deux `String`.

**À savoir expliquer :** pourquoi l'identifiant est le lien et pas le titre ;
pourquoi on redéfinit `hashCode` quand on redéfinit `equals`.

### 3.3 `modele/Utilisateur.java` et ses 3 sous-classes — le cœur POO du projet
`Utilisateur` est **abstraite** : on ne peut pas créer « un utilisateur » tout
court, seulement un `Admin`, un `NiveauPlus` ou un `Regulier`.

Elle contient :
- **les données communes** : pseudo, mot de passe, amis (`Set` : pas de
  doublon), notifications, lecture en cours, compteurs d'écoutes ;
- **4 méthodes abstraites** que chaque profil **doit** définir :
  `peutConsulterFiche`, `peutRecommander`, `peutCreerListeCollaborative`, `getType` ;
- **des méthodes de droits avec un comportement par défaut**, que l'`Admin`
  **redéfinit** (`@Override`) : `peutRecommanderA`, `peutModifier`,
  `peutSupprimer`, `peutSAbonner`, `peutGererLesComptes`, `estSupprimable`.

| Droit                          | Regulier | NiveauPlus | Admin |
|--------------------------------|----------|------------|-------|
| Voir une fiche                 | la sienne | la sienne + amis | toutes |
| Recommander                    | non      | à ses amis | à tous |
| Créer une liste collaborative  | non      | oui        | oui   |
| Modifier une liste             | s'il est (co-)propriétaire | idem | toutes |
| Supprimer une liste            | s'il est propriétaire | idem | toutes |
| Supprimer un compte            | le sien  | le sien    | tous sauf le sien |
| Publicités                     | oui      | non        | non   |

**L'amitié est réciproque** directement dans `ajouterAmi` :
`amis.add(autre); autre.amis.add(this);`. Une méthode d'une classe peut lire les
attributs `private` d'un **autre objet de la même classe** : c'est pour ça que
`autre.amis` est autorisé.

**Les getters renvoient des vues non modifiables**
(`Collections.unmodifiableSet(amis)`) : de l'extérieur, on peut lire la liste des
amis mais pas la modifier sans passer par `ajouterAmi` et `retirerAmi`. C'est de
l'**encapsulation**.

**À savoir expliquer :** classe abstraite et méthode abstraite ; différence
entre une méthode abstraite (définie dans chaque sous-classe) et une méthode
redéfinie (comportement par défaut, changé seulement dans `Admin`) ; pourquoi
on ne teste jamais `instanceof Admin`.

### 3.4 `modele/ListeLecture.java` et `modele/Notification.java`
`ListeLecture` : un nom, un propriétaire, un booléen `collaborative`, des
abonnés (`Set`) et des chansons (`List` : l'**ordre d'ajout** est conservé,
c'est le tri par défaut demandé). `ajouter` refuse les doublons et renvoie
`false` ; `getChansons()` renvoie **une copie**, pour que l'appelant puisse
trier sans abîmer la liste.

`Notification` : qui recommande quoi, et si c'est déjà lu.

**À savoir expliquer :** pourquoi `List` pour les chansons et `Set` pour les
abonnés ; pourquoi `getChansons` renvoie une copie.

### 3.5 `exception/` — les erreurs métier
```
Exception (Java)
 └── SpatifyException                  erreur générale (pseudo vide, ami inconnu…)
      ├── PseudoDejaUtiliseException
      ├── IdentifiantsInvalidesException
      └── ActionInterditeException      le profil n'a pas le droit
```
Ce sont des exceptions **vérifiées** (elles héritent de `Exception`, pas de
`RuntimeException`) : le compilateur oblige l'appelant à les traiter (`try/catch`)
ou à les déclarer (`throws`). Grâce à la hiérarchie, **un seul**
`catch (SpatifyException e)` dans la console attrape les trois sous-types.

À distinguer des erreurs de saisie (« abc » au lieu d'un nombre) : la console
les gère directement (`NumberFormatException` attrapée dans `lireChoix`), le
programme ne plante jamais.

**À savoir expliquer :** exception vérifiée ou non vérifiée ; pourquoi une
hiérarchie ; où les exceptions sont levées (`service`) et où elles sont
attrapées (`console`).

### 3.6 `service/CatalogueChansons.java` — lire le CSV et chercher
- `charger` lit tout le fichier (`Files.readString`), puis `decouperCsv`
  parcourt le texte caractère par caractère avec un booléen
  `entreGuillemets`. Entre guillemets, les virgules et les retours à la ligne
  font partie des paroles ; `""` représente un guillemet. Un simple
  `split(",")` ne marcherait pas : les paroles contiennent des virgules et
  tiennent sur plusieurs lignes.
- Deux **index** sont construits pendant le chargement : `parTitre`
  (`HashMap` : titre en minuscules → chansons) et `parArtiste` (`TreeMap` :
  artistes triés). Une recherche est alors immédiate, sans parcourir 57 650
  chansons à chaque fois.
- `ajouterDansIndex` : on cherche la liste associée à la clé avec `get` ;
  si elle n'existe pas encore (`null`), on la crée et on l'enregistre avec
  `put`, puis on y ajoute la chanson.

**À savoir expliquer :** pourquoi pas `split(",")` ; à quoi servent les index ;
différence entre `HashMap` (rapide, pas d'ordre) et `TreeMap` (clés triées).

### 3.7 `service/Publicite.java` — la règle des publicités
Classe utilitaire : que des méthodes `static`, constructeur `private`.
Règle : il faut `nbEcoutes / 5` écoutes **sans** publicité avant la suivante.
```
écoutes : 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 …
pub     : P P P P P . P . P .  .  P  .  .  P  .  …
```
Plus on écoute, plus l'écart grandit : « la fréquence diminue avec l'usage ».
`Utilisateur` compte les écoutes faites sans publicité depuis la dernière
(`ecoutesSansPublicite`).

**À savoir expliquer :** la règle sur un exemple ; pourquoi `static`
(la règle ne dépend d'aucun objet `Publicite`).

### 3.8 `service/Plateforme.java` — toutes les règles du sujet
C'est la classe la plus longue, mais elle répète toujours le même schéma :
```java
public void action(Utilisateur u, ...) throws ActionInterditeException {
    if (!u.peutFaireCa(...)) {
        throw new ActionInterditeException("message pour l'utilisateur");
    }
    ... on fait l'action ...
}
```
Elle garde les utilisateurs dans une `LinkedHashMap` (clé : pseudo **en
minuscules**, donc « Alice » et « alice » sont le même pseudo ; ordre
d'inscription conservé) et toutes les listes de lecture dans une `List`.
L'admin (`admin` / `admin`) est créé dans le constructeur : « le profil Admin
existe par défaut ».

`desinscrire` nettoie tout : retire le membre des listes d'amis, supprime ses
listes, le désabonne des autres, puis l'efface. Pour supprimer ses listes, on
les note d'abord dans `aSupprimer`, puis on appelle `listes.removeAll(aSupprimer)` :
retirer un élément d'une liste **pendant** qu'on la parcourt avec `for` provoque
une `ConcurrentModificationException`.

Deux méthodes servent directement la console :
- `pseudoDisponible` : la console vérifie le pseudo **dès qu'il est tapé**,
  avant de demander le mot de passe (« vérification disponibilité pseudo »).
- `fichesConsultables` : la liste des membres dont on peut voir la fiche.
  Un Régulier n'y trouve que lui-même, un NiveauPlus lui-même et ses amis,
  l'admin tout le monde. C'est une démonstration très visible du
  polymorphisme : la même boucle appelle `u.peutConsulterFiche(v)`, et chaque
  profil répond à sa façon.

**À savoir expliquer :** le schéma « vérifier puis agir » ; pourquoi la clé est
en minuscules ; ce que fait la désinscription ; pourquoi `aSupprimer`.

### 3.9 `console/Pagination.java` et `console/Console.java` — l'interface
`Pagination.choisir` est une **méthode générique** (`<T>`) : la même méthode
affiche page par page des chansons, des listes, des utilisateurs… Elle est
**surchargée** : une version sans tri, une avec un `Comparator` (commande `t`).

`Console` : une boucle `while` qui affiche le menu d'accueil (non connecté) ou
le menu principal (connecté), avec `switch` en syntaxe flèche
(`case 1 -> ...`). Chaque action appelle `Plateforme` dans un `try/catch`.

**À savoir expliquer :** méthode générique ; surcharge (même nom, paramètres
différents) contre redéfinition (même signature, dans une sous-classe) ;
pourquoi la console n'a pas de règle.

### 3.10 `src/test/` — les tests JUnit 5
30 tests, lancés automatiquement par `mvn package`. Chaque test prépare une
situation, agit, puis vérifie avec `assertEquals`, `assertTrue` ou
`assertThrows`. `@BeforeEach` recrée une plateforme neuve avant **chaque**
test, pour que les tests ne dépendent pas les uns des autres.
C'est la réponse à la question 1.4.6 du TP1 : des vérifications automatiques
et reproductibles, au lieu de lire un affichage dans `main`.

---

## 4. Les notions du cours et où les montrer

| Notion | Où dans le code |
|---|---|
| Encapsulation (`private` + getters) | tous les attributs ; vues non modifiables dans `Utilisateur`, `ListeLecture` |
| Immuabilité (`final`, sans setter) | `Chanson` |
| Héritage (`extends`, `super(...)`) | `Admin`, `NiveauPlus`, `Regulier` ; les 3 exceptions filles |
| Classe et méthode abstraites | `Utilisateur` |
| Redéfinition (`@Override`) | les méthodes `peut...` ; `toString`, `equals`, `hashCode` |
| Polymorphisme | `Plateforme` appelle `u.peutModifier(liste)` sans connaître le type de `u` |
| Surcharge | `Pagination.choisir` (2 versions), `Console.consulterFiche` (2 versions) |
| `static` / `final` / constantes | `Publicite`, `Chanson.PAR_TITRE`, `Pagination.TAILLE_PAGE`, `Plateforme.PSEUDO_ADMIN` |
| Exceptions vérifiées, hiérarchie, `throws` / `try-catch` | package `exception`, `Plateforme`, `Console` |
| Collections `List`, `Set`, `Map` | `ArrayList`, `LinkedHashSet`, `HashMap`, `TreeMap`, `LinkedHashMap` |
| Tri avec `Comparator` | `Chanson.PAR_TITRE`, commande `t` de la pagination |
| Généricité (`<T>`) | `Pagination.choisir` |
| Lambda (une seule) | `Chanson.PAR_TITRE` |
| `equals` / `hashCode` | `Chanson` (sur le lien) |
| Packages et visibilité | 4 packages + `package-info.java` |
| Javadoc | toutes les classes et méthodes publiques, `@param`, `@return`, `@throws` |
| Tests unitaires | `src/test` (JUnit 5) |

---

## 5. Questions probables à la correction, et réponses courtes

1. **Pourquoi `Utilisateur` est-elle abstraite ?** Un membre est toujours
   Admin, NiveauPlus ou Régulier. La classe mère regroupe le code commun et
   oblige chaque profil à définir ses droits.
2. **Comment ajouterais-tu un nouveau profil, par exemple « Premium » ?** En
   créant une sous-classe qui définit les méthodes abstraites, et en ajoutant
   un choix à l'inscription. `Plateforme` ne change pas : c'est l'intérêt du
   polymorphisme.
3. **Pourquoi ne pas tester `instanceof Admin` ?** Chaque nouveau profil
   obligerait à modifier tous ces `if`. Avec les méthodes `peut...`, chaque
   classe décide de ses propres droits.
4. **Pourquoi des exceptions plutôt que renvoyer `false` ?** L'exception porte
   un message qui explique le refus, et le compilateur oblige à la traiter.
   Pour une opération sans erreur possible mais qui peut « ne rien faire »
   (ajouter un doublon), on renvoie `false`.
5. **Pourquoi deux chansons sont-elles égales quand elles ont le même lien ?**
   Le titre n'est pas unique, le lien l'est.
6. **Que se passe-t-il si on tape des lettres dans un menu ?** `lireChoix`
   attrape la `NumberFormatException` et renvoie -1, puis la console affiche
   « Choix invalide ». Le programme ne s'arrête pas.
7. **Que se passe-t-il quand on retire un ami ?** L'amitié est retirée des
   deux côtés, et chacun est désabonné des listes collaboratives de l'autre
   (il n'est plus ami du propriétaire).
8. **Où sont les données à la fermeture ?** Nulle part : le sujet impose
   « pas de sauvegarde ». Seul le catalogue est rechargé depuis le CSV.
9. **Pourquoi `HashMap` pour la recherche par titre ?** L'accès par clé est
   immédiat, alors qu'une boucle sur 57 650 chansons serait lente à chaque
   recherche.
10. **Pourquoi `getChansons()` renvoie-t-elle une copie ?** Pour que trier ou
    modifier la liste renvoyée ne change pas la vraie liste de lecture.
11. **Différence surcharge / redéfinition ?** Surcharge : même nom, paramètres
    différents, dans la même classe (`choisir`). Redéfinition : même
    signature, dans une sous-classe (`peutModifier` dans `Admin`).
12. **Comment as-tu testé ?** Avec 30 tests JUnit (règles, CSV, publicités),
    des parcours manuels dans la console, et un CSV de test de la taille du
    vrai (moins de 2 s de chargement).

---

## 6. Limites connues (à assumer dans le compte-rendu)

- Recherche par **titre exact** : majuscules ignorées, mais pas les accents
  (« cafe » ne trouve pas « café »). La recherche par préfixe est une option
  non traitée.
- **« Lecture en cours »** interprétée comme les chansons écoutées depuis la
  connexion. C'est un choix : le sujet ne précise pas.
- Mots de passe en clair et aucune sauvegarde : conforme aux simplifications
  du sujet.
- Les options (blind tests, recherche dans les paroles, tri par écoutes,
  persistance) ne sont pas traitées.

---

## 7. Plan possible pour le compte-rendu

Écris-le **avec tes mots**, à partir de ce guide et de `instructions.md`, dans
le document fourni sur eCampus.

1. Présentation : ce que fait Spatify, ce qui est traité (partie imposée).
2. Organisation : les 4 packages et la règle « une couche ne connaît que
   celle du dessous » (schéma de la section 1).
3. Modèle : les classes, l'héritage des utilisateurs, le tableau des droits.
4. Choix de conception : identifiant des chansons, droits polymorphes,
   exceptions, règle des publicités, lecture du CSV.
5. Utilisation : compiler, lancer, compte admin, captures de quelques écrans.
6. Tests : les tests JUnit et ce qu'ils vérifient.
7. Limites et améliorations possibles (section 6).
8. Bilan personnel : ce que tu as appris, les difficultés.

---

## 8. Pour vérifier que tu as compris (petits exercices)

- Passe `Pagination.TAILLE_PAGE` à 3 et lance avec `data/extrait.csv` :
  observe la pagination.
- Change `Publicite.ECOUTES_PAR_PALIER` et prévois, avant de lancer
  `PubliciteTest`, quel test va échouer et pourquoi.
- Ajoute une chanson à `data/extrait.csv` avec une virgule dans le titre
  (titre entre guillemets) et vérifie qu'elle est trouvée.
- Sans regarder ce guide, explique à voix haute le trajet de « bob s'abonne
  à la liste collaborative d'alice » : de la console jusqu'aux données.
