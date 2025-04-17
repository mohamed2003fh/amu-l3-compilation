package c3a;
import ts.*;
import sa.*;

// Import necessary Set classes
import java.util.HashSet;
import java.util.Set;

/**
 * Visiteur pour générer le code à trois adresses (C3a) à partir d'un arbre abstrait (Sa).
 * Ce visiteur parcourt l'arbre Sa (préalablement enrichi par les informations de la table des symboles)
 * et produit une séquence d'instructions C3a correspondante.
 * Il gère la création d'opérandes (variables, constantes, temporaires), la génération d'étiquettes
 * et la traduction des différentes structures du langage (affectations, opérations, contrôle de flux, appels).
 */
public class Sa2c3a extends SaDepthFirstVisitor <C3aOperand> {
    /** Le code C3a généré pour le programme complet. */
    private C3a c3a;
    int indentation;
    /** Ajoute un ensemble pour suivre les fonctions déjà traitées. */
    private Set<TsItemFct> processedFunctions;

    /**
     * Retourne le code C3a généré.
     * @return L'objet C3a contenant la séquence d'instructions.
     */
    public C3a getC3a(){return this.c3a;}

    /**
     * Constructeur pour Sa2c3a.
     * @param root L'arbre abstrait (Sa) à partir duquel générer le code C3a.
     * @param tableGlobale La table des symboles globale, nécessaire pour accéder aux informations sur les variables et fonctions.
     */
    public Sa2c3a(SaNode root, Ts tableGlobale){
        c3a = new C3a();
        // Initialiser l'ensemble
        processedFunctions = new HashSet<>();

        C3aTemp result = c3a.newTemp();
        TsItemFct mainFunctionItem = tableGlobale.getFct("main");
        if (mainFunctionItem == null) {
            System.err.println("Erreur: Fonction 'main' non trouvée dans la table des symboles globale.");
            // Gérer l'erreur de manière appropriée, peut-être lancer une exception ou quitter
            return;
        }
        C3aFunction fct = new C3aFunction(mainFunctionItem);
        c3a.ajouteInst(new C3aInstCall(fct, result, ""));
        c3a.ajouteInst(new C3aInstStop(result, ""));
        indentation = 0;

        try {
            root.accept(this);
        } catch (Exception e) {
            System.err.println("Erreur durant la génération du code C3A: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Méthode appelée à l'entrée de la visite d'un noeud SaNode.
     * Utilisée principalement pour le débogage (affichage de l'indentation et du type de noeud).
     * @param node Le noeud SaNode en cours de visite.
     */
    public void defaultIn(SaNode node)
    {
        for(int i = 0; i < indentation; i++){System.out.print(" ");}
        indentation++;
        System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    /**
     * Méthode appelée à la sortie de la visite d'un noeud SaNode.
     * Utilisée principalement pour le débogage (affichage de la fin de visite du noeud).
     * @param node Le noeud SaNode qui vient d'être visité.
     */
    public void defaultOut(SaNode node)
    {
        indentation--;
        for(int i = 0; i < indentation; i++){System.out.print(" ");}
        System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    /**
     * Visite un noeud de programme (SaProg).
     * Initialise le code C3a avec la table globale.
     * Traite les déclarations de fonctions (qui génèrent le code C3a pour chaque fonction).
     * @param node Le noeud SaProg à visiter.
     * @return null (le résultat est stocké dans l'attribut c3a).
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaProg node) throws Exception {
        defaultIn(node);

        if(node.getVariables() != null)
            node.getVariables().accept(this);

        if(node.getFonctions() != null)
            node.getFonctions().accept(this);

        defaultOut(node);
        return null;
    }

    /**
     * Visite un noeud de déclaration de fonction (SaDecFonc).
     * Génère le prologue de la fonction (étiquette d'entrée).
     * Traite le corps de la fonction.
     * Génère l'épilogue de la fonction (instruction de retour implicite si nécessaire).
     * @param node Le noeud SaDecFonc à visiter.
     * @return null.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaDecFonc node) throws Exception {
        defaultIn(node);

        TsItemFct function = node.tsItem;

        // --- CORRECTION START ---
        // Vérifie si cette fonction a déjà été traitée
        if (processedFunctions.contains(function)) {
            // Optionnel : Ajouter un message d'avertissement
            System.err.println("Warning: Skipping duplicate generation for function '" + (function != null ? function.getIdentif() : "null") + "'");
            defaultOut(node);
            return null; // Déjà traité, ne rien faire de plus
        }
        // Marquer cette fonction comme traitée
        processedFunctions.add(function);
        // --- CORRECTION END ---


        // Créer une étiquette de fonction - utiliser TsItemFct directement au lieu de C3aFunction
        c3a.ajouteInst(new C3aInstFBegin(function, "entree fonction"));

        // Traiter les paramètres
        if(node.getParametres() != null)
            node.getParametres().accept(this);

        // Traiter les variables locales
        if(node.getVariable() != null)
            node.getVariable().accept(this);

        // Traiter le corps de la fonction
        if(node.getCorps() != null)
            node.getCorps().accept(this);

        c3a.ajouteInst(new C3aInstFEnd(""));

        defaultOut(node);
        return null;
    }

    // Variable declaration list
    @Override
    public C3aOperand visit(SaLDecVar node) throws Exception {
        defaultIn(node);

        if(node.getTete() != null)
            node.getTete().accept(this);

        if(node.getQueue() != null)
            node.getQueue().accept(this);

        defaultOut(node);
        return null;
    }

    // Function declaration list
    @Override
    public C3aOperand visit(SaLDecFonc node) throws Exception {
        defaultIn(node);

        if(node.getTete() != null)
            node.getTete().accept(this);

        if(node.getQueue() != null)
            node.getQueue().accept(this);

        defaultOut(node);
        return null;
    }

    // Variable declaration
    @Override
    public C3aOperand visit(SaDecVar node) throws Exception {
        defaultIn(node);
        // Rien à faire pour les déclarations de variables en C3A
        defaultOut(node);
        return null;
    }

    // Array declaration
    @Override
    public C3aOperand visit(SaDecTab node) throws Exception {
        defaultIn(node);
        // Rien à faire pour les déclarations de tableaux en C3A
        defaultOut(node);
        return null;
    }

    // Instruction list
    @Override
    public C3aOperand visit(SaLInst node) throws Exception {
        defaultIn(node);

        if(node.getTete() != null)
            node.getTete().accept(this);

        if(node.getQueue() != null)
            node.getQueue().accept(this);

        defaultOut(node);
        return null;
    }

    // Block of instructions
    @Override
    public C3aOperand visit(SaInstBloc node) throws Exception {
        defaultIn(node);

        if(node.getVal() != null)
            node.getVal().accept(this);

        defaultOut(node);
        return null;
    }

    /**
     * Visite un noeud d'instruction d'écriture (SaInstEcriture).
     * Traite l'expression à écrire.
     * Génère une instruction C3a 'Write'.
     * @param node Le noeud SaInstEcriture à visiter.
     * @return null.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaInstEcriture node) throws Exception {
        defaultIn(node);

        C3aOperand exp = node.getArg().accept(this);
        c3a.ajouteInst(new C3aInstWrite(exp, ""));

        defaultOut(node);
        return null;
    }

    /**
     * Visite un noeud d'instruction de retour (SaInstRetour).
     * Traite l'expression de retour.
     * Génère une instruction C3a 'Return'.
     * @param node Le noeud SaInstRetour à visiter.
     * @return null.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaInstRetour node) throws Exception {
        defaultIn(node);

        C3aOperand exp = node.getVal().accept(this);
        c3a.ajouteInst(new C3aInstReturn(exp, ""));

        defaultOut(node);
        return null;
    }

    /**
     * Visite un noeud d'instruction d'affectation (SaInstAffect).
     * Traite la partie gauche (variable) et la partie droite (expression).
     * Génère une instruction C3a 'Affect' pour copier la valeur de l'expression dans la variable.
     * Gère les cas spécifiques des variables simples et indicées.
     * @param node Le noeud SaInstAffect à visiter.
     * @return null.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaInstAffect node) throws Exception {
        defaultIn(node);

        C3aOperand right = node.getRhs().accept(this);

        // Gérer la partie gauche
        C3aOperand left;
        if(node.getLhs() instanceof SaVarSimple) {
            SaVarSimple var = (SaVarSimple)node.getLhs();
            left = new C3aVar(var.tsItem, null); // Ajouter null comme second paramètre
        } else if(node.getLhs() instanceof SaVarIndicee) {
            SaVarIndicee var = (SaVarIndicee)node.getLhs();
            C3aOperand index = var.getIndice().accept(this);
            left = new C3aVar(var.tsItem, index);
        } else {
            throw new Exception("Partie gauche inattendue dans l'affectation"); // Partie gauche inattendue dans l'affectation
        }

        c3a.ajouteInst(new C3aInstAffect(right, left, ""));

        defaultOut(node);
        return null;
    }

    /**
     * Visite un noeud d'instruction "si" (SaInstSi).
     * Traite la condition.
     * Génère des étiquettes pour les blocs "alors", "sinon" et la fin du "si".
     * Génère une instruction de saut conditionnel (JumpIfEqual ou JumpIfNotEqual).
     * Traite les blocs "alors" et "sinon" (s'il existe).
     * Génère les sauts inconditionnels nécessaires et place les étiquettes.
     * @param node Le noeud SaInstSi à visiter.
     * @return null.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaInstSi node) throws Exception {
        defaultIn(node);

        C3aOperand test = node.getTest().accept(this);
        C3aLabel labelElse = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        // Si le test est faux, sauter à la partie "sinon"
        c3a.ajouteInst(new C3aInstJumpIfEqual(test, c3a.False, labelElse, ""));

        // Partie "alors"
        if(node.getAlors() != null)
            node.getAlors().accept(this);

        // Sauter à la fin après la partie "alors"
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));

        // Partie "sinon"
        c3a.addLabelToNextInst(labelElse);
        if(node.getSinon() != null)
            node.getSinon().accept(this);

        // Fin du "si-alors-sinon"
        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return null;
    }

    /**
     * Visite un noeud d'instruction "tant que" (SaInstTantQue).
     * Génère des étiquettes pour le début de la boucle, le corps et la fin.
     * Place l'étiquette de début.
     * Traite la condition.
     * Génère une instruction de saut conditionnel pour sortir de la boucle.
     * Traite le corps de la boucle.
     * Génère un saut inconditionnel pour revenir au début de la boucle.
     * Place l'étiquette de fin.
     * @param node Le noeud SaInstTantQue à visiter.
     * @return null.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaInstTantQue node) throws Exception {
        defaultIn(node);

        C3aLabel labelTest = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        // Étiquette pour le test
        c3a.addLabelToNextInst(labelTest);

        // Condition de test
        C3aOperand test = node.getTest().accept(this);

        // Si le test est faux, sauter à la fin
        c3a.ajouteInst(new C3aInstJumpIfEqual(test, c3a.False, labelEnd, ""));

        // Corps de la boucle
        if(node.getFaire() != null)
            node.getFaire().accept(this);

        // Sauter au test
        c3a.ajouteInst(new C3aInstJump(labelTest, ""));

        // Fin de la boucle
        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return null;
    }

    // Function call (as instruction)
    @Override
    public C3aOperand visit(SaAppel node) throws Exception {
        defaultIn(node);

        // Traiter les arguments
        if(node.getArguments() != null) {
            SaLExp args = node.getArguments();
            while(args != null) {
                if(args.getTete() != null) {
                    C3aOperand arg = args.getTete().accept(this);
                    c3a.ajouteInst(new C3aInstParam(arg, ""));
                }
                args = args.getQueue();
            }
        }

        // Appeler la fonction
        C3aFunction function = new C3aFunction(node.tsItem);
        C3aTemp result = c3a.newTemp();
        c3a.ajouteInst(new C3aInstCall(function, result, ""));

        defaultOut(node);
        return result; // Retourner le temporaire contenant le résultat, bien qu'il puisse ne pas être utilisé si appelé comme une instruction
    }

    // Function call (as expression)
    @Override
    public C3aOperand visit(SaExpAppel node) throws Exception {
        defaultIn(node);

        // La logique réelle de génération d'appel (params, instruction d'appel) devrait être dans visit(SaAppel)
        // SaExpAppel contient probablement juste un noeud SaAppel.
        C3aOperand result = node.getVal().accept(this); // Cela devrait déclencher visit(SaAppel)

        defaultOut(node);
        return result; // Retourner le temporaire contenant la valeur de retour de la fonction
    }

    /**
     * Visite un noeud d'entier littéral (SaExpInt).
     * Crée un opérande C3a constant avec la valeur de l'entier.
     * @param node Le noeud SaExpInt à visiter.
     * @return L'opérande C3a constant créé.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaExpInt node) throws Exception {
        defaultIn(node);

        C3aOperand result = new C3aConstant(node.getVal());

        defaultOut(node);
        return result;
    }

    // Variable access
    @Override
    public C3aOperand visit(SaExpVar node) throws Exception {
        defaultIn(node);

        C3aOperand result = node.getVar().accept(this);

        defaultOut(node);
        return result;
    }

    /**
     * Visite un noeud d'utilisation de variable simple (SaVarSimple).
     * Crée un opérande C3a variable correspondant à l'entrée dans la table des symboles.
     * @param node Le noeud SaVarSimple à visiter.
     * @return L'opérande C3a variable créé.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaVarSimple node) throws Exception {
        defaultIn(node);

        C3aOperand result = new C3aVar(node.tsItem, null); // Ajouter null comme second paramètre

        defaultOut(node);
        return result;
    }

    /**
     * Visite un noeud d'utilisation de variable indicée (SaVarIndicee).
     * Traite l'expression d'indice.
     * Crée un opérande C3a variable indicée correspondant à l'entrée dans la table des symboles et à l'opérande d'indice.
     * @param node Le noeud SaVarIndicee à visiter.
     * @return L'opérande C3a variable indicée créé.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaVarIndicee node) throws Exception {
        defaultIn(node);

        C3aOperand index = node.getIndice().accept(this);
        C3aOperand result = new C3aVar(node.tsItem, index);

        defaultOut(node);
        return result;
    }

    // Addition
    @Override
    public C3aOperand visit(SaExpAdd node) throws Exception
    {
        defaultIn(node);
        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand op2 = node.getOp2().accept(this);
        C3aOperand result = c3a.newTemp();

        c3a.ajouteInst(new C3aInstAdd(op1, op2, result, ""));
        defaultOut(node);
        return result;
    }

    // Subtraction
    @Override
    public C3aOperand visit(SaExpSub node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand op2 = node.getOp2().accept(this);
        C3aOperand result = c3a.newTemp();

        c3a.ajouteInst(new C3aInstSub(op1, op2, result, ""));

        defaultOut(node);
        return result;
    }

    // Multiplication
    @Override
    public C3aOperand visit(SaExpMult node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand op2 = node.getOp2().accept(this);
        C3aOperand result = c3a.newTemp();

        c3a.ajouteInst(new C3aInstMult(op1, op2, result, ""));

        defaultOut(node);
        return result;
    }

    // Division
    @Override
    public C3aOperand visit(SaExpDiv node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand op2 = node.getOp2().accept(this);
        C3aOperand result = c3a.newTemp();

        c3a.ajouteInst(new C3aInstDiv(op1, op2, result, ""));

        defaultOut(node);
        return result;
    }

    // Less than
    @Override
    public C3aOperand visit(SaExpInf node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand op2 = node.getOp2().accept(this);
        C3aOperand result = c3a.newTemp();

        C3aLabel labelTrue = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        c3a.ajouteInst(new C3aInstJumpIfLess(op1, op2, labelTrue, ""));
        c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));
        c3a.addLabelToNextInst(labelTrue);
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return result;
    }

    // Equal
    @Override
    public C3aOperand visit(SaExpEqual node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand op2 = node.getOp2().accept(this);
        C3aOperand result = c3a.newTemp();

        C3aLabel labelTrue = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, op2, labelTrue, ""));
        c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));
        c3a.addLabelToNextInst(labelTrue);
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return result;
    }

    // And
    @Override
    public C3aOperand visit(SaExpAnd node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand result = c3a.newTemp();
        C3aLabel labelFalse = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.False, labelFalse, "")); // Court-circuit si op1 est faux
        C3aOperand op2 = node.getOp2().accept(this); // Évaluer op2 seulement si op1 est vrai
        c3a.ajouteInst(new C3aInstJumpIfEqual(op2, c3a.False, labelFalse, "")); // Vérifier op2

        // Les deux sont vrais
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));

        // Au moins un est faux
        c3a.addLabelToNextInst(labelFalse);
        c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));

        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return result;
    }

    // Or
    @Override
    public C3aOperand visit(SaExpOr node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand result = c3a.newTemp();
        C3aLabel labelTrue = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.True, labelTrue, "")); // Court-circuit si op1 est vrai
        C3aOperand op2 = node.getOp2().accept(this); // Évaluer op2 seulement si op1 est faux
        c3a.ajouteInst(new C3aInstJumpIfEqual(op2, c3a.True, labelTrue, "")); // Vérifier op2

        // Les deux sont faux
        c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));

        // Au moins un est vrai
        c3a.addLabelToNextInst(labelTrue);
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));

        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return result;
    }

    // Not
    @Override
    public C3aOperand visit(SaExpNot node) throws Exception {
        defaultIn(node);

        C3aOperand op1 = node.getOp1().accept(this);
        C3aOperand result = c3a.newTemp();
        // Utiliser XOR avec True (1) qui inverse la valeur booléenne
        // Ou alternativement, utiliser la logique 1 - op1 si les valeurs booléennes sont strictement 0/1
        // En supposant 0/1 :
        C3aConstant one = new C3aConstant(1);
        c3a.ajouteInst(new C3aInstSub(one, op1, result, ""));

        // Alternative en utilisant des sauts (similaire à la comparaison) :
        /*
        C3aLabel labelFalse = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();
        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.True, labelFalse, "")); // Si vrai, sauter pour définir faux
        // L'entrée était fausse, définir le résultat à vrai
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));
        // L'entrée était vraie, définir le résultat à faux
        c3a.addLabelToNextInst(labelFalse);
        c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
        c3a.addLabelToNextInst(labelEnd);
        */

        defaultOut(node);
        return result;
    }

    // True
    @Override
    public C3aOperand visit(SaExpVrai node) throws Exception {
        defaultIn(node);
        defaultOut(node);
        return c3a.True;
    }

    // False
    @Override
    public C3aOperand visit(SaExpFaux node) throws Exception {
        defaultIn(node);
        defaultOut(node);
        return c3a.False;
    }

    /**
     * Visite un noeud d'expression de lecture (SaExpLire).
     * Crée un opérande temporaire pour stocker la valeur lue.
     * Génère une instruction C3a 'Read'.
     * @param node Le noeud SaExpLire à visiter.
     * @return L'opérande C3a temporaire contenant la valeur lue.
     * @throws Exception Si une erreur survient lors de la visite.
     */
    @Override
    public C3aOperand visit(SaExpLire node) throws Exception {
        defaultIn(node);

        C3aOperand result = c3a.newTemp();
        c3a.ajouteInst(new C3aInstRead(result, "lire")); // lire

        defaultOut(node);
        return result;
    }
}