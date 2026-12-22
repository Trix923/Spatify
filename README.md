# Spatify

Spatify est une plateforme d'écoute et de partage de musique écrite en Java : recherche de chansons, listes de lecture, amis, recommandations et blind tests sur les paroles.

Elle s'utilise avec une interface graphique (Swing) ou dans la console.

## Origine

Projet individuel du cours « Langages de la JVM 1 » à Polytech Paris-Saclay. Ce dépôt contient la version étendue, avec l'interface graphique et les parties optionnelles du sujet, et non la version rendue.

## Lancer le projet

Il faut Java 17 ou plus récent et Maven. Depuis la racine du projet :

```bash
mvn package
java -jar target/spatify-interface-1.0.jar data/extrait.csv
```

`data/extrait.csv` est un petit jeu de test fourni avec le projet. Pour utiliser le catalogue complet, placer `spotify_millsongdata.csv` dans `data/` et lancer la même commande sans argument.

Version console :

```bash
java -cp target/spatify-interface-1.0.jar musique.Main
```

## Tests

```bash
mvn test
```

## Organisation du code

| Paquet | Rôle |
| --- | --- |
| `musique.modele` | Utilisateurs, chansons, listes de lecture, blind tests |
| `musique.service` | Règles de la plateforme, catalogue, publicité, sauvegarde |
| `musique.gui` | Interface graphique |
| `musique.console` | Affichage et saisie dans la console |
| `musique.exception` | Erreurs propres à l'application |

## En savoir plus

- [`instructions.md`](instructions.md) : mode d'emploi et liste des options
- [`rapport/guide_comprehension.md`](rapport/guide_comprehension.md) : fonctionnement du projet
- [`rapport/guide_interface.md`](rapport/guide_interface.md) : construction de l'interface graphique

## Licence

Projet sous [licence MIT](LICENSE).
