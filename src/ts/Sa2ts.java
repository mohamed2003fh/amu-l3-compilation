package ts;
import sa.*;
import util.Type;

import java.util.HashMap;
import java.util.Map;

public class Sa2ts extends SaDepthFirstVisitor<Void> {
    enum Context {
        LOCAL,
        GLOBAL,
        PARAM
    }

    private Ts tableGlobale;
    private Ts tableLocaleCourante;
    private Context context;

    private Map<SaVar, TsItemVar> varToTsItem = new HashMap<>();

    public Ts getTableGlobale() {
        return this.tableGlobale;
    }

    public Sa2ts() {
        tableGlobale = new Ts();
        tableLocaleCourante = null;
        context = Context.GLOBAL;
    }

    public void defaultIn(SaNode node) {
         System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    public void defaultOut(SaNode node) {
         System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    /// 1. Déclaration d'une variable simple
    @Override
    public Void visit(SaDecVar node) throws Exception {
        defaultIn(node); // Appel de la méthode d'entrée par défaut
        String nom = node.getNom(); // Récupérer le nom de la variable
        Type type = node.getType(); // Récupérer le type de la variable
        Ts tableCourante = (context == Context.GLOBAL) ? tableGlobale : tableLocaleCourante; // Choisir la table courante

        // Vérifier si la variable est déjà déclarée dans la portée courante
        if (tableCourante.getVar(nom) != null) {
            throw new Exception("Erreur sémantique : Variable '" + nom + "' déjà déclarée dans cette portée.");
        }

        TsItemVar item; // Entrée de la table des symboles pour la variable
        if (context == Context.PARAM) {
            // Ajouter la variable comme paramètre
            item = tableCourante.addParam(nom, type);
        } else {
            // Ajouter la variable comme variable simple
            item = tableCourante.addVar(nom, type);
        }

        // Associer l’entrée de la table des symboles à la variable
        node.setTsItem(item);

        defaultOut(node); // Appel de la méthode de sortie par défaut
        return null; // Retourner null car le type de retour est Void
    }

    // 2. Déclaration d'un tableau
    @Override
    public Void visit(SaDecTab node) throws Exception {
        defaultIn(node); // Appel de la méthode d'entrée par défaut

        // Récupérer les informations du tableau
        String nom = node.getNom();    // Nom du tableau
        Type type = node.getType();    // Type des éléments du tableau
        int taille = node.getTaille(); // Taille du tableau

        // Vérifier que la déclaration est dans un contexte global
        if (context != Context.GLOBAL) {
            throw new Exception("Erreur sémantique : Les tableaux doivent être déclarés globalement.");
        }

        // Vérifier l'absence de doublon dans la table globale
        if (tableGlobale.getVar(nom) != null) {
            throw new Exception("Erreur sémantique : Tableau '" + nom + "' déjà déclaré.");
        }

        // Ajouter le tableau à la table globale des symboles
        TsItemVar item = tableGlobale.addTab(nom, type, taille);
        node.setTsItem(item); // Associer l'entrée au nœud

        defaultOut(node); // Appel de la méthode de sortie par défaut
        return null;      // Retourner null (type Void)
    }

    // 3. Déclaration d'une fonction
    @Override
    public Void visit(SaDecFonc node) throws Exception {
        defaultIn(node); // Appel de la méthode d'entrée par défaut

        // Récupérer les informations de la fonction
        String nom = node.getNom();              // Nom de la fonction
        Type typeRetour = node.getTypeRetour();  // Type de retour
        SaLDecVar parametres = node.getParametres(); // Liste des paramètres
        SaLDecVar variables = node.getVariable();    // Liste des variables locales
        SaInst corps = node.getCorps();          // Corps de la fonction

        // Vérifier l'absence de doublons dans la table globale
        if (tableGlobale.getFct(nom) != null) {
            throw new Exception("Erreur sémantique : Fonction '" + nom + "' déjà déclarée.");
        }

        // Créer une table des symboles locale pour la fonction
        Ts tableLocale = new Ts();

        // Ajouter la fonction à la table globale
        TsItemFct item = tableGlobale.addFct(nom, typeRetour,
                parametres != null ? parametres.length() : 0,
                tableLocale, node);
        node.tsItem = item; // Associer l'entrée au nœud

        // Sauvegarder le contexte actuel et passer au contexte local
        Context ancienContext = context;
        context = Context.LOCAL;
        tableLocaleCourante = tableLocale;

        // Visiter les paramètres (dans le contexte paramètre)
        if (parametres != null) {
            context = Context.PARAM;
            parametres.accept(this);
            context = Context.LOCAL; // Revenir au contexte local après les paramètres
        }

        // Visiter les variables locales
        if (variables != null) {
            variables.accept(this);
        }

        // Visiter le corps de la fonction
        if (corps != null) {
            corps.accept(this);
        }

        // Restaurer le contexte précédent
        context = ancienContext;
        tableLocaleCourante = null; // Sortir de la table locale

        // Vérification spéciale pour la fonction 'main'
        if (nom.equals("main")) {
            if (typeRetour != Type.NUL || (parametres != null && parametres.length() > 0)) {
                throw new Exception("Erreur sémantique : 'main' doit être de type NUL et sans paramètres.");
            }
        }

        defaultOut(node); // Appel de la méthode de sortie par défaut
        return null;      // Retourner null (type Void)
    }


    // 4. Utilisation d'une variable simple
    @Override
    public Void visit(SaVarSimple node) throws Exception {
        defaultIn(node); // Appel de la méthode d'entrée par défaut

        String nom = node.getNom();
        TsItemVar item = null;

        // Recherche de la variable dans la table locale, si elle existe
        if (tableLocaleCourante != null) {
            item = tableLocaleCourante.getVar(nom);
        }
        // Sinon, recherche dans la table globale
        if (item == null) {
            item = tableGlobale.getVar(nom);
        }

        // Gestion des erreurs
        if (item == null) {
            throw new Exception("Erreur sémantique : Variable '" + nom + "' non déclarée.");
        }
        if (item instanceof TsItemVarTab) {
            throw new Exception("Erreur sémantique : '" + nom + "' est un tableau et doit être utilisé avec un indice.");
        }

        // Stocke l'association dans la map au lieu de modifier le nœud
        varToTsItem.put(node, item);

        defaultOut(node); // Appel de la méthode de sortie par défaut
        return null;
    }
    // 5. Utilisation d'une variable indicée (tableau)
    @Override
    public Void visit(SaVarIndicee node) throws Exception {
        defaultIn(node); // Gestion standard d’entrée dans le nœud

        // Étape 1 : Récupérer le nom du tableau
        String nom = node.getNom();

        // Étape 2 : Rechercher la variable dans les tables des symboles
        TsItemVar item = null;
        if (tableLocaleCourante != null) {
            item = tableLocaleCourante.getVar(nom); // Recherche locale
        }
        if (item == null) {
            item = tableGlobale.getVar(nom); // Recherche globale
        }

        // Étape 3 : Vérifications sémantiques
        if (item == null) {
            throw new Exception("Erreur sémantique : Tableau '" + nom + "' non déclaré.");
        }
        if (!(item instanceof TsItemVarTab)) {
            throw new Exception("Erreur sémantique : '" + nom + "' n’est pas un tableau et ne peut pas être indicé.");
        }

        // Étape 4 : Visiter l’expression de l’indice
        node.getIndice().accept(this);

        // Étape 5 : Associer l’entrée au nœud
        varToTsItem.put(node, item); // Si une map est utilisée

        defaultOut(node); // Gestion standard de sortie du nœud
        return null; // Retour obligatoire pour Void
    }

    // 6. Appel de fonction
    @Override
    public Void visit(SaAppel node) throws Exception {
        defaultIn(node); // Gestion standard d'entrée dans le nœud

        // Étape 1 : Récupérer le nom de la fonction appelée
        String nomFonction = node.getNom();

        // Étape 2 : Vérifier que la fonction existe dans la table globale
        TsItemFct itemFct = tableGlobale.getFct(nomFonction);
        if (itemFct == null) {
            throw new Exception("Erreur sémantique : Fonction '" + nomFonction + "' non déclarée.");
        }

        // Étape 3 : Récupérer la liste des arguments passés à la fonction
        SaLExp arguments = node.getArguments();
        int nbArgsAppel = (arguments != null) ? arguments.length() : 0;

        // Étape 4 : Vérifier que le nombre d'arguments correspond à la déclaration
        if (nbArgsAppel != itemFct.getNbArgs()) {
            throw new Exception("Erreur sémantique : Nombre incorrect d'arguments pour la fonction '" +
                    nomFonction + "'. Attendu : " + itemFct.getNbArgs() + ", Fourni : " + nbArgsAppel);
        }

        // Étape 5 : Visiter chaque argument pour vérification
        if (arguments != null) {
            arguments.accept(this);
        }

        // Étape 6 : Associer l'entrée de la table des symboles au nœud d'appel
        node.tsItem = itemFct; // Si le nœud a un attribut tsItem accessible directement

        defaultOut(node); // Gestion standard de sortie du nœud
        return null; // Retour obligatoire pour Void
    }
}