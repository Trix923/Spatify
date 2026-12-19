package musique.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import musique.modele.Chanson;

/**
 * Le catalogue de chansons, chargé depuis le fichier CSV du jeu de données
 * (colonnes : artist, song, link, text). Permet de rechercher par titre
 * et de parcourir les chansons d'un artiste.
 */
public class CatalogueChansons {

    private final List<Chanson> chansons = new ArrayList<>();
    // clé : titre en minuscules -> chansons ayant ce titre.
    // TreeMap : clés triées, ce qui permet de chercher tous les titres qui commencent par un préfixe
    private final TreeMap<String, List<Chanson>> parTitre = new TreeMap<>();
    // clé : artiste -> ses chansons ; TreeMap pour avoir les artistes triés
    private final Map<String, List<Chanson>> parArtiste =
        new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private int lignesIgnorees = 0;
    private Map<String, int[]> indexParoles = null;   // construit à la première recherche

    /** Crée un catalogue vide : il se remplit avec {@link #charger(Path)}. */
    public CatalogueChansons() {
        // rien à initialiser de plus
    }

    /**
     * Charge toutes les chansons d'un fichier CSV dont la première ligne est l'en-tête
     * <code>artist,song,link,text</code>.
     * @param fichier chemin du fichier CSV
     * @throws IOException si le fichier est introuvable ou illisible
     */
    public void charger(Path fichier) throws IOException {
        String contenu = Files.readString(fichier, StandardCharsets.UTF_8);
        List<List<String>> enregistrements = decouperCsv(contenu);
        // le premier enregistrement est l'en-tête : on commence à 1
        for (int i = 1; i < enregistrements.size(); i++) {
            List<String> champs = enregistrements.get(i);
            if (champs.size() != 4 || champs.get(1).isBlank()) {
                lignesIgnorees++;
                continue;
            }
            ajouter(new Chanson(champs.get(1).trim(), champs.get(0).trim(),
                                champs.get(3).strip(), champs.get(2).trim()));
        }
    }

    /** Ajoute une chanson au catalogue et à ses deux index. */
    private void ajouter(Chanson chanson) {
        chansons.add(chanson);
        ajouterDansIndex(parTitre, chanson.getTitre().toLowerCase(), chanson);
        ajouterDansIndex(parArtiste, chanson.getArtiste(), chanson);
    }

    /**
     * Ajoute une chanson à la liste associée à une clé, en créant cette liste
     * si c'est la première chanson pour cette clé.
     */
    private static void ajouterDansIndex(Map<String, List<Chanson>> index, String cle,
                                         Chanson chanson) {
        List<Chanson> liste = index.get(cle);
        if (liste == null) {
            liste = new ArrayList<>();
            index.put(cle, liste);
        }
        liste.add(chanson);
    }

    /**
     * Découpe un texte au format CSV en enregistrements, eux-mêmes découpés en champs.
     * Règles gérées :
     * <ul>
     *   <li>les champs sont séparés par des virgules, les enregistrements par des retours à la ligne ;</li>
     *   <li>un champ entre guillemets peut contenir des virgules et des retours à la ligne
     *       (c'est le cas des paroles) ;</li>
     *   <li>dans un champ entre guillemets, <code>""</code> représente un guillemet ;</li>
     *   <li>les caractères <code>\r</code> (fins de ligne Windows) sont ignorés.</li>
     * </ul>
     * @param texte contenu complet du fichier
     * @return la liste des enregistrements (lignes vides ignorées)
     */
    static List<List<String>> decouperCsv(String texte) {
        List<List<String>> enregistrements = new ArrayList<>();
        List<String> champs = new ArrayList<>();
        StringBuilder champ = new StringBuilder();
        boolean entreGuillemets = false;
        int i = 0;
        while (i < texte.length()) {
            char c = texte.charAt(i);
            if (entreGuillemets) {
                if (c == '"' && i + 1 < texte.length() && texte.charAt(i + 1) == '"') {
                    champ.append('"');          // "" -> un guillemet
                    i++;                        // on saute le second guillemet
                } else if (c == '"') {
                    entreGuillemets = false;    // fin du champ entre guillemets
                } else if (c != '\r') {
                    champ.append(c);
                }
            } else if (c == '"') {
                entreGuillemets = true;
            } else if (c == ',') {
                champs.add(champ.toString());
                champ.setLength(0);
            } else if (c == '\n') {
                champs.add(champ.toString());
                champ.setLength(0);
                if (!(champs.size() == 1 && champs.get(0).isEmpty())) {   // ligne vide ignorée
                    enregistrements.add(champs);
                }
                champs = new ArrayList<>();
            } else if (c != '\r' && c != '\uFEFF') {   // \uFEFF : marque d'ordre des octets
                champ.append(c);
            }
            i++;
        }
        // dernier enregistrement, si le fichier ne finit pas par un retour à la ligne
        if (champ.length() > 0 || !champs.isEmpty()) {
            champs.add(champ.toString());
            enregistrements.add(champs);
        }
        return enregistrements;
    }

    /**
     * Recherche par titre exact (sans tenir compte des majuscules).
     * @param titre titre cherché
     * @return les chansons de ce titre (plusieurs artistes possibles), liste vide sinon
     */
    public List<Chanson> rechercherParTitre(String titre) {
        List<Chanson> resultat = parTitre.get(titre.trim().toLowerCase());
        return resultat == null ? List.of() : Collections.unmodifiableList(resultat);
    }

    /**
     * Recherche les chansons dont le titre commence par un texte (majuscules ignorées).
     * @param prefixe début du titre
     * @return les chansons trouvées, par ordre alphabétique des titres
     */
    public List<Chanson> rechercherParPrefixe(String prefixe) {
        String debut = prefixe.trim().toLowerCase();
        List<Chanson> resultat = new ArrayList<>();
        if (debut.isEmpty()) {
            return resultat;
        }
        // toutes les clés comprises entre « debut » et « debut » suivi du plus grand caractère
        for (List<Chanson> memeTitre : parTitre.subMap(debut, true, debut + Character.MAX_VALUE, false).values()) {
            resultat.addAll(memeTitre);
        }
        return resultat;
    }

    /**
     * Recherche les chansons dont les paroles contiennent <b>tous</b> les mots donnés,
     * dans n'importe quel ordre (majuscules et accents ignorés).
     * @param requete mots cherchés, séparés par des espaces
     * @return les chansons trouvées, dans l'ordre du catalogue
     */
    public List<Chanson> rechercherParMots(String requete) {
        List<String> mots = mots(requete);
        List<Chanson> resultat = new ArrayList<>();
        if (mots.isEmpty()) {
            return resultat;
        }
        Map<String, int[]> index = indexParoles();
        int[] communs = null;
        for (String mot : mots) {
            int[] contenant = index.get(mot);
            if (contenant == null) {
                return resultat;   // un des mots n'apparaît nulle part
            }
            communs = (communs == null) ? contenant : intersection(communs, contenant);
        }
        for (int numero : communs) {
            resultat.add(chansons.get(numero));
        }
        return resultat;
    }

    /**
     * Recherche les chansons dont les paroles contiennent une séquence de mots,
     * dans cet ordre et sans mot intercalé (majuscules, accents et ponctuation ignorés).
     * @param extrait séquence de mots cherchée
     * @return les chansons trouvées, dans l'ordre du catalogue
     */
    public List<Chanson> rechercherParSequence(String extrait) {
        List<String> sequence = mots(extrait);
        List<Chanson> resultat = new ArrayList<>();
        // les chansons qui contiennent tous les mots sont les seules candidates
        for (Chanson c : rechercherParMots(extrait)) {
            if (contientSequence(mots(c.getParoles()), sequence)) {
                resultat.add(c);
            }
        }
        return resultat;
    }

    /** Indique si les mots de <code>sequence</code> apparaissent à la suite dans <code>texte</code>. */
    private static boolean contientSequence(List<String> texte, List<String> sequence) {
        for (int debut = 0; debut + sequence.size() <= texte.size(); debut++) {
            int k = 0;
            while (k < sequence.size() && texte.get(debut + k).equals(sequence.get(k))) {
                k++;
            }
            if (k == sequence.size()) {
                return true;
            }
        }
        return false;
    }

    /** Éléments communs à deux tableaux triés d'entiers (en un seul parcours). */
    private static int[] intersection(int[] a, int[] b) {
        int[] commun = new int[Math.min(a.length, b.length)];
        int i = 0;
        int j = 0;
        int n = 0;
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                commun[n++] = a[i];
                i++;
                j++;
            } else if (a[i] < b[j]) {
                i++;
            } else {
                j++;
            }
        }
        return Arrays.copyOf(commun, n);
    }

    /**
     * Index des paroles : pour chaque mot, les numéros (triés) des chansons qui le contiennent.
     * Il est construit à la première recherche dans les paroles (quelques secondes pour le
     * jeu complet), puis réutilisé. On stocke des tableaux d'entiers et non des listes de
     * chansons pour économiser la mémoire.
     * @return l'index
     */
    private synchronized Map<String, int[]> indexParoles() {
        if (indexParoles == null) {
            Map<String, ListeEntiers> enConstruction = new HashMap<>();
            for (int numero = 0; numero < chansons.size(); numero++) {
                for (String mot : mots(chansons.get(numero).getParoles())) {
                    ListeEntiers liste = enConstruction.get(mot);
                    if (liste == null) {
                        liste = new ListeEntiers();
                        enConstruction.put(mot, liste);
                    }
                    liste.ajouterSansDoublon(numero);
                }
            }
            indexParoles = new HashMap<>();
            for (Map.Entry<String, ListeEntiers> e : enConstruction.entrySet()) {
                indexParoles.put(e.getKey(), e.getValue().enTableau());
            }
        }
        return indexParoles;
    }

    /**
     * Prépare l'index des paroles à l'avance (pour que la première recherche soit rapide).
     * Sans effet si l'index existe déjà.
     */
    public void preparerRechercheParoles() {
        indexParoles();
    }

    /**
     * Découpe un texte en mots normalisés : minuscules, sans accents, sans ponctuation.
     * « Don't STOP, café ! » donne [don, t, stop, cafe].
     * @param texte texte à découper
     * @return les mots, dans l'ordre du texte
     */
    public static List<String> mots(String texte) {
        List<String> mots = new ArrayList<>();
        StringBuilder mot = new StringBuilder();
        String simple = normaliser(texte);
        for (int i = 0; i < simple.length(); i++) {
            char c = simple.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                mot.append(c);
            } else if (mot.length() > 0) {
                mots.add(mot.toString());
                mot.setLength(0);
            }
        }
        if (mot.length() > 0) {
            mots.add(mot.toString());
        }
        return mots;
    }

    /**
     * Met un texte en minuscules et retire les accents (« Été » devient « ete »).
     * @param texte texte à normaliser
     * @return le texte normalisé
     */
    public static String normaliser(String texte) {
        // NFD sépare chaque lettre de son accent ; on supprime ensuite les accents (\p{M})
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    /**
     * Tire une chanson au hasard (pour les mauvaises propositions d'un blind test).
     * @param hasard générateur de nombres aléatoires
     * @return une chanson du catalogue
     */
    public Chanson chansonAuHasard(Random hasard) {
        return chansons.get(hasard.nextInt(chansons.size()));
    }

    /**
     * Toutes les chansons, dans l'ordre du fichier.
     * @return les chansons (vue non modifiable)
     */
    public List<Chanson> getChansons() {
        return Collections.unmodifiableList(chansons);
    }

    /**
     * La liste triée des artistes du catalogue.
     * @return la liste triée des artistes du catalogue
     */
    public List<String> getArtistes() {
        return new ArrayList<>(parArtiste.keySet());
    }

    /**
     * Ses chansons, dans l'ordre du fichier, liste vide si inconnu.
     * @param artiste nom de l'artiste (majuscules ignorées)
     * @return ses chansons, dans l'ordre du fichier, liste vide si inconnu
     */
    public List<Chanson> chansonsDe(String artiste) {
        List<Chanson> resultat = parArtiste.get(artiste.trim());
        return resultat == null ? List.of() : Collections.unmodifiableList(resultat);
    }

    /**
     * Le nombre de chansons chargées.
     * @return le nombre de chansons chargées
     */
    public int taille() {
        return chansons.size();
    }

    /**
     * Le nombre d'enregistrements du CSV ignorés car mal formés.
     * @return le nombre d'enregistrements du CSV ignorés car mal formés
     */
    public int getLignesIgnorees() {
        return lignesIgnorees;
    }

    /** Tableau d'entiers qui s'agrandit tout seul (plus léger qu'une ArrayList d'Integer). */
    private static class ListeEntiers {

        private int[] valeurs = new int[4];
        private int taille = 0;

        /** Ajoute une valeur, sauf si c'est la même que la dernière ajoutée. */
        void ajouterSansDoublon(int valeur) {
            if (taille > 0 && valeurs[taille - 1] == valeur) {
                return;   // même chanson : le mot y apparaît plusieurs fois
            }
            if (taille == valeurs.length) {
                valeurs = Arrays.copyOf(valeurs, taille * 2);
            }
            valeurs[taille++] = valeur;
        }

        int[] enTableau() {
            return Arrays.copyOf(valeurs, taille);
        }
    }
}
