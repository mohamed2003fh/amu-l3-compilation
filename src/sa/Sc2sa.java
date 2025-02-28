package sa;

import lParser.analysis.*;
import lParser.node.*;
import util.Type;
import lParser.analysis.DepthFirstAdapter;
import java.util.ArrayList;

/**
 * Classe Sc2sa : Transforme un AST généré par un parser en un AST basé sur SaNode.
 * Implémente le pattern Visitor via DepthFirstAdapter pour une traversée en profondeur.
 */
public class Sc2sa extends DepthFirstAdapter {
    // Champs pour stocker les résultats temporaires et l'AST final
    private SaNode returnValue;              // Résultat temporaire d'une visite
    private Type returnType;                 // Type temporaire (ex. ENTIER, BOOL)
    private SaProg saRoot = null;            // Racine de l'AST SaNode final

    // Listes temporaires pour accumuler les déclarations globales
    private ArrayList<SaDecVar> globalVarList = new ArrayList<>(); // Variables globales
    private ArrayList<SaDecFonc> globalFoncList = new ArrayList<>(); // Fonctions globales

    // =========================================================================
    // Méthodes utilitaires
    // =========================================================================

    /**
     * Retourne la racine de l'AST SaNode après transformation.
     * @return SaProg - La racine de l'AST transformé
     */
    public SaProg getRoot() {
        return this.saRoot;
    }

    /**
     * Construit une liste chaînée de déclarations de variables à partir d'une ArrayList.
     * @param vars Liste des déclarations de variables
     * @param i Index courant
     * @return SaLDecVar - Liste chaînée ou null si fin atteinte
     */
    private SaLDecVar buildSaLDecVar(ArrayList<SaDecVar> vars, int i) {
        if (i >= vars.size()) return null;
        return new SaLDecVar(vars.get(i), buildSaLDecVar(vars, i + 1));
    }

    /**
     * Construit une liste chaînée de déclarations de fonctions à partir d'une ArrayList.
     * @param foncs Liste des déclarations de fonctions
     * @param i Index courant
     * @return SaLDecFonc - Liste chaînée ou null si fin atteinte
     */
    private SaLDecFonc buildSaLDecFonc(ArrayList<SaDecFonc> foncs, int i) {
        if (i >= foncs.size()) return null;
        return new SaLDecFonc(foncs.get(i), buildSaLDecFonc(foncs, i + 1));
    }

    /**
     * Assure que l'objet est une liste SaLDecVar ou le convertit en une liste.
     * @param obj Objet à vérifier (null, SaLDecVar ou SaDecVar)
     * @return SaLDecVar - Liste chaînée ou null
     * @throws RuntimeException si type inattendu
     */
    private SaLDecVar ensureList(Object obj) {
        if (obj == null) return null;
        if (obj instanceof SaLDecVar) return (SaLDecVar) obj;
        if (obj instanceof SaDecVar) return new SaLDecVar((SaDecVar) obj, null);
        throw new RuntimeException("Type inattendu pour une liste de déclarations : " + obj.getClass());
    }

    // =========================================================================
    // Méthodes de débogage
    // =========================================================================

    /**
     * Appelé au début de la visite d'un nœud (débogage désactivé).
     * @param node Nœud en cours de visite
     */
    @Override
    public void defaultIn(@SuppressWarnings("unused") Node node) {
        // System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    /**
     * Appelé à la fin de la visite d'un nœud (débogage désactivé).
     * @param node Nœud en cours de visite
     */
    @Override
    public void defaultOut(@SuppressWarnings("unused") Node node) {
        // System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    // =========================================================================
    // Gestion des types
    // =========================================================================

    /** Définit le type retour comme ENTIER pour un nœud de type entier. */
    @Override
    public void caseAEntierType(AEntierType node) {
        this.returnType = Type.ENTIER;
    }

    /** Définit le type retour comme BOOL pour un nœud de type booléen. */
    @Override
    public void caseABoolType(ABoolType node) {
        this.returnType = Type.BOOL;
    }

    /** Indique l'absence de type (null) pour une option de type epsilon. */
    @Override
    public void caseAEpsilonTypeOption(AEpsilonTypeOption node) {
        this.returnType = null;
    }

    // =========================================================================
    // Gestion du programme principal
    // =========================================================================

    /**
     * Transforme le nœud racine du programme en SaProg.
     * Visite les déclarations globales et construit l'AST final.
     */
    @Override
    public void caseAProgramme(AProgramme node) {
        // 1) Visiter les déclarations globales pour remplir globalVarList et globalFoncList
        node.getListDeclarationGlobal().apply(this);

        // 2) Construire les listes chaînées
        SaLDecVar varList = buildSaLDecVar(this.globalVarList, 0);
        SaLDecFonc foncList = buildSaLDecFonc(this.globalFoncList, 0);

        // 3) Créer la racine de l'AST SaNode
        this.saRoot = new SaProg(varList, foncList);
        this.returnValue = this.saRoot; // Cohérence avec le Visitor
    }

    // =========================================================================
    // Gestion des déclarations globales
    // =========================================================================

    /** Visite une liste récursive de déclarations globales séparées par des virgules. */
    @Override
    public void caseADeclarationGlobalListVListDeclarationGlobal(ADeclarationGlobalListVListDeclarationGlobal node) {
        node.getDeclarationGlobal().apply(this);
        node.getListDeclarationGlobal().apply(this);
        this.returnValue = null; // Pas de résultat direct
    }

    /** Ajoute une déclaration de variable globale à globalVarList. */
    @Override
    public void caseADeclarationDeclarationGlobal(ADeclarationDeclarationGlobal node) {
        node.getDeclaration().apply(this);           // Visite la déclaration (SaDecVar ou SaDecTab)
        SaDecVar decVar = (SaDecVar) this.returnValue; // Récupère le résultat
        this.globalVarList.add(decVar);              // Ajoute à la liste globale
        this.returnValue = null;                     // Réinitialise
    }

    /** Ajoute une déclaration de fonction globale à globalFoncList. */
    @Override
    public void caseADeclarationfonctionDeclarationGlobal(ADeclarationfonctionDeclarationGlobal node) {
        node.getDeclarationfonction().apply(this);   // Visite la déclaration de fonction
        SaDecFonc decFonc = (SaDecFonc) this.returnValue; // Récupère le résultat
        this.globalFoncList.add(decFonc);            // Ajoute à la liste globale
        this.returnValue = decFonc;                  // Conserve pour cohérence
    }

    // =========================================================================
    // Gestion des déclarations de variables et tableaux
    // =========================================================================

    /** Crée un nœud SaDecVarSimple pour une déclaration de variable simple. */
    @Override
    public void caseATypeDeclaration(ATypeDeclaration node) {
        node.getType().apply(this);                  // Récupère le type (ENTIER ou BOOL)
        Type varType = this.returnType;
        String varName = node.getIdent().getText();  // Récupère le nom de la variable
        this.returnValue = new SaDecVarSimple(varName, varType); // Crée le nœud
    }

    /** Crée un nœud SaDecTab pour une déclaration de tableau. */
    @Override
    public void caseAType2Declaration(AType2Declaration node) {
        node.getType().apply(this);                  // Récupère le type
        Type tabType = this.returnType;
        String tabName = node.getIdent().getText();  // Nom du tableau
        int taille = Integer.parseInt(node.getNombre().getText()); // Taille du tableau
        this.returnValue = new SaDecTab(tabName, tabType, taille); // Crée le nœud
    }

    // =========================================================================
    // Gestion des fonctions
    // =========================================================================

    /** Construit un nœud SaDecFonc pour une déclaration de fonction. */
    @Override
    public void caseADeclarationfonction(ADeclarationfonction node) {
        node.getTypeOption().apply(this);            // Type de retour (ou null)
        Type retType = this.returnType;
        String nomFonc = node.getIdent().getText();  // Nom de la fonction

        node.getParametre().apply(this);             // Paramètres formels
        SaLDecVar paramList = ensureList(this.returnValue);

        node.getLocal().apply(this);                 // Variables locales
        SaLDecVar localList = ensureList(this.returnValue);

        node.getBloc().apply(this);                  // Corps de la fonction
        SaInst bloc = (SaInst) this.returnValue;

        this.returnValue = new SaDecFonc(nomFonc, retType, paramList, localList, bloc);
    }

    // =========================================================================
    // Gestion des instructions
    // =========================================================================

    /** Visite une instruction d'affectation. */
    @Override
    public void caseAAffectationInstruction(AAffectationInstruction node) {
        node.getAffectation().apply(this);           // Résultat dans returnValue
    }

    /** Crée un nœud SaInstAffect pour une affectation. */
    @Override
    public void caseAAffectation(AAffectation node) {
        node.getVar().apply(this);                   // Variable à gauche
        SaVar lhs = (SaVar) this.returnValue;
        node.getExp().apply(this);                   // Expression à droite
        SaExp rhs = (SaExp) this.returnValue;
        this.returnValue = new SaInstAffect(lhs, rhs); // Crée l'instruction
    }

    /** Visite une instruction conditionnelle. */
    @Override
    public void caseAConditionInstruction(AConditionInstruction node) {
        node.getCondition().apply(this);             // Résultat dans returnValue
    }

    /** Crée un nœud SaInstSi pour une condition sans else. */
    @Override
    public void caseASiCondition(ASiCondition node) {
        node.getExp().apply(this);                   // Condition
        SaExp test = (SaExp) this.returnValue;
        node.getBloc().apply(this);                  // Bloc alors
        SaInst alors = (SaInst) this.returnValue;
        this.returnValue = new SaInstSi(test, alors, null); // Pas de else
    }

    /** Crée un nœud SaInstSi pour une condition avec else. */
    @Override
    public void caseASinonCondition(ASinonCondition node) {
        node.getExp().apply(this);                   // Condition
        SaExp test = (SaExp) this.returnValue;
        node.getSi2().apply(this);                   // Bloc alors
        SaInst blocAlors = (SaInst) this.returnValue;
        node.getSinon2().apply(this);                // Bloc sinon
        SaInst blocSinon = (SaInst) this.returnValue;
        this.returnValue = new SaInstSi(test, blocAlors, blocSinon);
    }

    /** Crée un nœud SaInstTantQue pour une boucle while. */
    @Override
    public void caseATantqueInstruction(ATantqueInstruction node) {
        node.getExp().apply(this);                   // Condition
        SaExp test = (SaExp) this.returnValue;
        node.getBloc().apply(this);                  // Corps
        SaInst bloc = (SaInst) this.returnValue;
        this.returnValue = new SaInstTantQue(test, bloc);
    }

    /** Crée un nœud SaInstEcriture pour une instruction d'écriture. */
    @Override
    public void caseAEcrireInstruction(AEcrireInstruction node) {
        node.getExp().apply(this);                   // Expression à écrire
        SaExp arg = (SaExp) this.returnValue;
        this.returnValue = new SaInstEcriture(arg);
    }

    /** Visite une instruction de retour. */
    @Override
    public void caseARetourInstruction(ARetourInstruction node) {
        node.getRetour().apply(this);                // Résultat dans returnValue
    }

    /** Crée un nœud SaInstRetour pour un retour. */
    @Override
    public void caseARetour(ARetour node) {
        node.getExp().apply(this);                   // Valeur retournée
        SaExp val = (SaExp) this.returnValue;
        this.returnValue = new SaInstRetour(val);
    }

    /** Crée un nœud SaAppel pour un appel de fonction comme instruction. */
    @Override
    public void caseAAfInstruction(AAfInstruction node) {
        String nom = node.getIdent().getText();      // Nom de la fonction
        node.getListexp().apply(this);               // Arguments
        SaLExp arguments = (SaLExp) this.returnValue;
        this.returnValue = new SaAppel(nom, arguments); // SaAppel implémente SaInst
    }

    // =========================================================================
    // Gestion des blocs et listes d'instructions
    // =========================================================================

    /** Crée un nœud SaInstBloc pour un bloc d'instructions. */
    @Override
    public void caseABloc(ABloc node) {
        node.getListinst().apply(this);              // Liste d'instructions
        SaLInst liste = (SaLInst) this.returnValue;
        this.returnValue = new SaInstBloc(liste);
    }

    /** Construit une liste chaînée SaLInst d'instructions. */
    @Override
    public void caseAInstructionListinst(AInstructionListinst node) {
        node.getInstruction().apply(this);           // Tête
        SaInst head = (SaInst) this.returnValue;
        node.getListinst().apply(this);              // Queue
        SaLInst tail = (SaLInst) this.returnValue;
        this.returnValue = new SaLInst(head, tail);
    }

    // =========================================================================
    // Gestion des expressions
    // =========================================================================

    /** Crée un nœud SaExpAppel pour un appel de fonction dans une expression. */
    @Override
    public void caseAAppelfonctionExprExp7(AAppelfonctionExprExp7 node) {
        node.getAppelfonctionExpr().apply(this);
        SaAppel appel = (SaAppel) this.returnValue;
        this.returnValue = new SaExpAppel(appel);
    }

    /** Crée un nœud SaAppel pour un appel de fonction. */
    @Override
    public void caseAAppelfonctionExpr(AAppelfonctionExpr node) {
        String nom = node.getIdent().getText();
        node.getListexp().apply(this);
        SaLExp arguments = (SaLExp) this.returnValue;
        this.returnValue = new SaAppel(nom, arguments);
    }

    /** Crée un nœud SaVarSimple pour une variable simple. */
    @Override
    public void caseAIdentificateurVar(AIdentificateurVar node) {
        String nom = node.getIdent().getText();
        this.returnValue = new SaVarSimple(nom);
    }

    /** Crée un nœud SaVarIndicee pour une variable indexée (tableau). */
    @Override
    public void caseAIdentificateurAvecTableauVar(AIdentificateurAvecTableauVar node) {
        String nom = node.getIdent().getText();
        node.getExp().apply(this);                   // Indice
        SaExp indice = (SaExp) this.returnValue;
        this.returnValue = new SaVarIndicee(nom, indice);
    }

    /** Crée un nœud SaExpVar pour une variable dans une expression. */
    @Override
    public void caseAVarExp7(AVarExp7 node) {
        node.getVar().apply(this);
        SaVar var = (SaVar) this.returnValue;
        this.returnValue = new SaExpVar(var);
    }

    /** Crée un nœud SaExpLire pour une lecture (input). */
    @Override
    public void caseALireExp7(ALireExp7 node) {
        this.returnValue = new SaExpLire();
    }

    /** Crée un nœud SaExpInt pour une constante entière. */
    @Override
    public void caseANombreExp7(ANombreExp7 node) {
        int val = Integer.parseInt(node.getNombre().getText());
        this.returnValue = new SaExpInt(val);
    }

    /** Crée un nœud SaExpVrai pour une constante booléenne true. */
    @Override
    public void caseAVraiExp7(AVraiExp7 node) {
        this.returnValue = new SaExpVrai();
    }

    /** Crée un nœud SaExpFaux pour une constante booléenne false. */
    @Override
    public void caseAFauxExp7(AFauxExp7 node) {
        this.returnValue = new SaExpFaux();
    }

    /** Crée un nœud SaExpAdd pour une addition. */
    @Override
    public void caseAPlusExp3(APlusExp3 node) {
        node.getExp3().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp4().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpAdd(left, right);
    }

    /** Crée un nœud SaExpSub pour une soustraction. */
    @Override
    public void caseAMoinsExp3(AMoinsExp3 node) {
        node.getExp3().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp4().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpSub(left, right);
    }

    /** Crée un nœud SaExpMult pour une multiplication. */
    @Override
    public void caseAMultExp4(AMultExp4 node) {
        node.getExp4().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp5().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpMult(left, right);
    }

    /** Crée un nœud SaExpDiv pour une division. */
    @Override
    public void caseADivExp4(ADivExp4 node) {
        node.getExp4().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp5().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpDiv(left, right);
    }

    /** Crée un nœud SaExpEqual pour une égalité. */
    @Override
    public void caseAEgalExp2(AEgalExp2 node) {
        node.getExp2().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp3().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpEqual(left, right);
    }

    /** Crée un nœud SaExpInf pour une comparaison inférieure. */
    @Override
    public void caseAInfExp2(AInfExp2 node) {
        node.getExp2().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp3().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpInf(left, right);
    }

    /** Crée un nœud SaExpAnd pour un ET logique. */
    @Override
    public void caseAEtExp1(AEtExp1 node) {
        node.getExp1().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp2().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpAnd(left, right);
    }

    /** Crée un nœud SaExpOr pour un OU logique. */
    @Override
    public void caseAOuExp(AOuExp node) {
        node.getExp().apply(this);
        SaExp left = (SaExp) this.returnValue;
        node.getExp1().apply(this);
        SaExp right = (SaExp) this.returnValue;
        this.returnValue = new SaExpOr(left, right);
    }

    /** Crée un nœud SaExpNot pour une négation logique. */
    @Override
    public void caseANonExp5(ANonExp5 node) {
        node.getExp5().apply(this);
        SaExp operand = (SaExp) this.returnValue;
        this.returnValue = new SaExpNot(operand);
    }

    // =========================================================================
    // Transitions dans les expressions
    // =========================================================================

    /** Propager la visite à exp4. */
    @Override
    public void caseANextExp3(ANextExp3 node) {
        node.getExp4().apply(this);
    }

    /** Propager la visite à exp5. */
    @Override
    public void caseANextExp4(ANextExp4 node) {
        node.getExp5().apply(this);
    }

    /** Propager la visite à exp3. */
    @Override
    public void caseANextExp2(ANextExp2 node) {
        node.getExp3().apply(this);
    }

    /** Propager la visite à exp2. */
    @Override
    public void caseANextExp1(ANextExp1 node) {
        node.getExp2().apply(this);
    }

    /** Propager la visite à exp1. */
    @Override
    public void caseANextExp(ANextExp node) {
        node.getExp1().apply(this);
    }

    // =========================================================================
    // Gestion des listes (cas epsilon)
    // =========================================================================

    /** Liste vide de déclarations globales. */
    @Override
    public void caseAEpsilonListDeclarationGlobal(AEpsilonListDeclarationGlobal node) {
        this.returnValue = null;
    }

    /** Liste vide de déclarations de variables. */
    @Override
    public void caseAEpsilonListDeclarationVariable(AEpsilonListDeclarationVariable node) {
        this.returnValue = null;
    }

    /** Liste vide d'instructions. */
    @Override
    public void caseAEpsilonListinst(AEpsilonListinst node) {
        this.returnValue = null;
    }

    /** Liste vide d'expressions. */
    @Override
    public void caseAEpsilonListexp(AEpsilonListexp node) {
        this.returnValue = null;
    }

    /** Liste vide d'expressions supplémentaires (prime). */
    @Override
    public void caseAEpsilonListexpPrime(AEpsilonListexpPrime node) {
        this.returnValue = null;
    }

    /** Liste vide de déclarations de variables (option). */
    @Override
    public void caseAEpsilonListDeclarationVariableP(AEpsilonListDeclarationVariableP node) {
        this.returnValue = null;
    }

    // =========================================================================
    // Gestion des listes d'expressions
    // =========================================================================

    /** Construit une liste chaînée SaLExp pour une liste d'expressions. */
    @Override
    public void caseAExpressionListexp(AExpressionListexp node) {
        node.getExp().apply(this);
        SaExp head = (SaExp) this.returnValue;
        node.getListexpPrime().apply(this);
        SaLExp tail = (SaLExp) this.returnValue;
        this.returnValue = new SaLExp(head, tail);
    }

    /** Construit une liste chaînée SaLExp pour une liste d'expressions récursive. */
    @Override
    public void caseAExpressionListexpPrime(AExpressionListexpPrime node) {
        node.getExp().apply(this);
        SaExp head = (SaExp) this.returnValue;
        node.getListexpPrime().apply(this);
        SaLExp tail = (SaLExp) this.returnValue;
        this.returnValue = new SaLExp(head, tail);
    }

    // =========================================================================
    // Gestion des listes de déclarations de variables
    // =========================================================================

    /** Construit une liste chaînée SaLDecVar pour une liste de variables avec virgule. */
    @Override
    public void caseAVirguleListDeclarationVariableP(AVirguleListDeclarationVariableP node) {
        node.getDeclaration().apply(this);
        SaDecVar head = (SaDecVar) this.returnValue;
        node.getListDeclarationVariableP().apply(this);
        SaLDecVar tail = (SaLDecVar) this.returnValue;
        this.returnValue = new SaLDecVar(head, tail);
    }

    /** Construit une liste chaînée SaLDecVar pour une liste de déclarations. */
    @Override
    public void caseADeclarationListDeclarationVariable(ADeclarationListDeclarationVariable node) {
        node.getDeclaration().apply(this);
        SaDecVar head = (SaDecVar) this.returnValue;
        node.getListDeclarationVariableP().apply(this);
        SaLDecVar tail = (SaLDecVar) this.returnValue;
        this.returnValue = new SaLDecVar(head, tail);
    }
}