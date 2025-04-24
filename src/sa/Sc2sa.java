package sa;
import lParser.analysis.*;
import lParser.node.*;
import util.Type;

/**
 * Classe Sc2sa : Convertisseur de l'arbre syntaxique concret (SC) en représentation abstraite (SA)
 * 
 * Cette classe implémente le pattern Visiteur pour parcourir l'arbre syntaxique généré par SableCC
 * et construire une représentation abstraite simplifiée du programme source.
 */
public class Sc2sa extends DepthFirstAdapter
{
    private SaNode returnValue;  // Valeur retournée par les méthodes de visite
    private Type returnType;     // Type retourné par les méthodes de visite de type
    private SaProg saRoot = null;  // Racine de l'arbre SA généré

    /**
     * Méthode appelée à l'entrée de chaque nœud par défaut (pour débogage)
     */
    public void defaultIn(@SuppressWarnings("unused") Node node)
    {
        //System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    /**
     * Méthode appelée à la sortie de chaque nœud par défaut (pour débogage)
     */
    public void defaultOut(@SuppressWarnings("unused") Node node)
    {
        //System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    /**
     * Récupère la racine de l'arbre SA généré
     * @return La racine de l'arbre SA
     */
    public SaProg getRoot()
    {
        return this.saRoot;
    }

    // ===============================================================
    // Méthodes de visite des structures principales du programme
    // ===============================================================

    /**
     * Traite un nœud programme (point d'entrée principal)
     */
    @Override
    public void caseAProgramme(AProgramme node) {
        // Visite la liste des déclarations de variables
        if (node.getListDeclarationVariable() != null) {
            node.getListDeclarationVariable().apply(this);
        }
        SaLDecVar variables = (SaLDecVar) this.returnValue;

        // Visite la liste des déclarations de fonctions
        if (node.getListDeclarationFonction() != null) {
            node.getListDeclarationFonction().apply(this);
        }
        SaLDecFonc fonctions = (SaLDecFonc) this.returnValue;

        // Crée le nœud programme
        this.saRoot = new SaProg(variables, fonctions);
        this.returnValue = this.saRoot;
    }

    // ===============================================================
    // Méthodes de visite des déclarations de variables
    // ===============================================================

    /**
     * Traite une liste de déclarations de variables
     */
    @Override
    public void caseADeclarationListDeclarationVariable(ADeclarationListDeclarationVariable node) {
        // Visite la déclaration
        if (node.getDeclaration() != null) {
            node.getDeclaration().apply(this);
        }
        SaDecVar head = (SaDecVar) this.returnValue;

        // Visite le reste de la liste
        if (node.getListDeclarationVariableP() != null) {
            node.getListDeclarationVariableP().apply(this);
        }
        SaLDecVar tail = (SaLDecVar) this.returnValue;

        // Crée le nœud liste
        this.returnValue = new SaLDecVar(head, tail);
    }

    /**
     * Traite une liste vide de déclarations de variables
     */
    @Override
    public void caseAEpsilonListDeclarationVariable(AEpsilonListDeclarationVariable node) {
        this.returnValue = null;
    }

    /**
     * Traite une continuation de liste de déclarations de variables (séparée par virgule)
     */
    @Override
    public void caseAVirguleListDeclarationVariableP(AVirguleListDeclarationVariableP node) {
        // Visite la déclaration
        if (node.getDeclaration() != null) {
            node.getDeclaration().apply(this);
        }
        SaDecVar head = (SaDecVar) this.returnValue;

        // Visite le reste de la liste
        if (node.getListDeclarationVariableP() != null) {
            node.getListDeclarationVariableP().apply(this);
        }
        SaLDecVar tail = (SaLDecVar) this.returnValue;

        // Crée le nœud liste
        this.returnValue = new SaLDecVar(head, tail);
    }

    /**
     * Traite une fin de liste de déclarations de variables
     */
    @Override
    public void caseAEpsilonListDeclarationVariableP(AEpsilonListDeclarationVariableP node) {
        this.returnValue = null;
    }

    // ===============================================================
    // Méthodes de visite des déclarations de variables
    // ===============================================================

    /**
     * Traite une déclaration de variable simple
     */
    @Override
    public void caseATypeDeclaration(ATypeDeclaration node) {
        // Récupère le type
        if (node.getType() != null) {
            node.getType().apply(this);
        }
        Type type = this.returnType;

        // Récupère l'identifiant
        String name = node.getIdent().getText();

        // Crée la déclaration de variable
        this.returnValue = new SaDecVarSimple(name, type);
    }

    /**
     * Traite une déclaration de tableau
     */
    @Override
    public void caseAType2Declaration(AType2Declaration node) {
        // Récupère le type
        if (node.getType() != null) {
            node.getType().apply(this);
        }
        Type type = this.returnType;

        // Récupère l'identifiant et la taille
        String name = node.getIdent().getText();
        int size = Integer.parseInt(node.getNombre().getText());

        // Crée la déclaration de tableau
        this.returnValue = new SaDecTab(name, type, size);
    }

    // ===============================================================
    // Méthodes de visite des types
    // ===============================================================

    /**
     * Traite le type entier
     */
    @Override
    public void caseAEntierType(AEntierType node) {
        this.returnType = Type.ENTIER;
    }

    /**
     * Traite le type booléen
     */
    @Override
    public void caseABoolType(ABoolType node) {
        this.returnType = Type.BOOL;
    }

    // ===============================================================
    // Méthodes de visite des déclarations de fonctions
    // ===============================================================

    /**
     * Traite une liste avec une seule déclaration de fonction
     */
    @Override
    public void caseADeclarationfonctionListDeclarationFonction(ADeclarationfonctionListDeclarationFonction node) {
        // Visite la déclaration de fonction
        if (node.getDeclarationfonction() != null) {
            node.getDeclarationfonction().apply(this);
        }
        SaDecFonc head = (SaDecFonc) this.returnValue;

        this.returnValue = new SaLDecFonc(head, null);
    }

    /**
     * Traite une liste avec plusieurs déclarations de fonctions
     */
    @Override
    public void caseADeclarationfonctionType2ListDeclarationFonction(ADeclarationfonctionType2ListDeclarationFonction node) {
        // Visite la déclaration de fonction
        if (node.getDeclarationfonction() != null) {
            node.getDeclarationfonction().apply(this);
        }
        SaDecFonc head = (SaDecFonc) this.returnValue;

        // Visite le reste de la liste
        if (node.getListDeclarationFonction() != null) {
            node.getListDeclarationFonction().apply(this);
        }
        SaLDecFonc tail = (SaLDecFonc) this.returnValue;

        // Crée le nœud liste
        this.returnValue = new SaLDecFonc(head, tail);
    }

    // ===============================================================
    // Méthodes de visite des déclarations de fonctions
    // ===============================================================

    /**
     * Traite une déclaration de fonction
     */
    @Override
    public void caseADeclarationfonction(ADeclarationfonction node) {
        // Récupère le type de retour
        Type returnType = Type.NUL; // Changé de Type.VOID à Type.NUL
        if (node.getTypeOption() != null) {
            node.getTypeOption().apply(this);
            returnType = this.returnType;
        }

        // Récupère le nom de la fonction
        String name = node.getIdent().getText();

        // Récupère les paramètres
        SaLDecVar params = null;
        if (node.getParametre() != null) {
            node.getParametre().apply(this);
            params = (SaLDecVar) this.returnValue;
        }

        // Récupère les variables locales
        SaLDecVar locals = null;
        if (node.getLocal() != null) {
            node.getLocal().apply(this);
            locals = (SaLDecVar) this.returnValue;
        }

        // Récupère le corps de la fonction
        SaInst body = null;
        if (node.getBloc() != null) {
            node.getBloc().apply(this);
            body = (SaInst) this.returnValue;
        }

        // Crée la déclaration de fonction
        this.returnValue = new SaDecFonc(name, returnType, params, locals, body);
    }

    // ===============================================================
    // Méthodes de visite des options de type pour fonction
    // ===============================================================

    /**
     * Traite une option de type pour la fonction (avec type de retour)
     */
    @Override
    public void caseATypeTypeOption(ATypeTypeOption node) {
        if (node.getType() != null) {
            node.getType().apply(this);
        }
        // returnType est déjà défini par le visiteur de type
    }

    /**
     * Traite une option de type vide pour la fonction (sans type de retour)
     */
    @Override
    public void caseAEpsilonTypeOption(AEpsilonTypeOption node) {
        this.returnType = Type.NUL; // Changé de Type.VOID à Type.NUL
    }

    // ===============================================================
    // Méthodes de visite des blocs et instructions
    // ===============================================================

    /**
     * Traite un bloc d'instructions
     */
    @Override
    public void caseABloc(ABloc node) {
        if (node.getListinst() != null) {
            node.getListinst().apply(this);
        }
        this.returnValue = new SaInstBloc((SaLInst) this.returnValue);
    }

    // ===============================================================
    // Méthodes de visite des listes d'instructions
    // ===============================================================

    /**
     * Traite une liste d'instructions
     */
    @Override
    public void caseAInstructionListinst(AInstructionListinst node) {
        // Visite l'instruction
        if (node.getInstruction() != null) {
            node.getInstruction().apply(this);
        }
        SaInst head = (SaInst) this.returnValue;

        // Visite le reste de la liste
        if (node.getListinst() != null) {
            node.getListinst().apply(this);
        }
        SaLInst tail = (SaLInst) this.returnValue;

        // Crée le nœud liste
        this.returnValue = new SaLInst(head, tail);
    }

    /**
     * Traite une liste vide d'instructions
     */
    @Override
    public void caseAEpsilonListinst(AEpsilonListinst node) {
        this.returnValue = null;
    }

    // ===============================================================
    // Méthodes de visite des instructions
    // ===============================================================

    /**
     * Traite une instruction d'affectation
     */
    @Override
    public void caseAAffectationInstruction(AAffectationInstruction node) {
        if (node.getAffectation() != null) {
            node.getAffectation().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'affectation
    }

    /**
     * Traite une instruction conditionnelle
     */
    @Override
    public void caseAConditionInstruction(AConditionInstruction node) {
        if (node.getCondition() != null) {
            node.getCondition().apply(this);
        }
        // returnValue est déjà défini par le visiteur de condition
    }

    /**
     * Traite une instruction de boucle tant que
     */
    @Override
    public void caseATantqueInstruction(ATantqueInstruction node) {
        // Récupère la condition
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp condition = (SaExp) this.returnValue;

        // Récupère le corps de la boucle
        if (node.getBloc() != null) {
            node.getBloc().apply(this);
        }
        SaInst body = (SaInst) this.returnValue;

        // Crée l'instruction tant que
        this.returnValue = new SaInstTantQue(condition, body);
    }

    /**
     * Traite une instruction d'appel de fonction
     */
    @Override
    public void caseAAfInstruction(AAfInstruction node) {
        // Récupère le nom de la fonction
        String name = node.getIdent().getText();

        // Récupère les arguments
        if (node.getListexp() != null) {
            node.getListexp().apply(this);
        }
        SaLExp args = (SaLExp) this.returnValue;

        // Crée l'appel de fonction (SaAppel implémente SaInst directement)
        this.returnValue = new SaAppel(name, args);
    }

    /**
     * Traite une instruction de retour
     */
    @Override
    public void caseARetourInstruction(ARetourInstruction node) {
        if (node.getRetour() != null) {
            node.getRetour().apply(this);
        }
        // returnValue est déjà défini par le visiteur de retour
    }

    /**
     * Traite une instruction d'écriture
     */
    @Override
    public void caseAInstrEcrireInstruction(AInstrEcrireInstruction node) {
        if (node.getEcrireInstruction() != null) {
            node.getEcrireInstruction().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'instruction d'écriture
    }

    // ===============================================================
    // Méthodes de visite des affectations
    // ===============================================================

    /**
     * Traite une affectation
     */
    @Override
    public void caseAAffectation(AAffectation node) {
        // Récupère la variable
        if (node.getVar() != null) {
            node.getVar().apply(this);
        }
        SaVar var = (SaVar) this.returnValue;

        // Récupère l'expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp exp = (SaExp) this.returnValue;

        // Crée l'instruction d'affectation
        this.returnValue = new SaInstAffect(var, exp);
    }

    // ===============================================================
    // Méthodes de visite des conditions (if/else)
    // ===============================================================

    /**
     * Traite une condition simple (if sans else)
     */
    @Override
    public void caseASiCondition(ASiCondition node) {
        // Récupère la condition
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp condition = (SaExp) this.returnValue;

        // Récupère le bloc then
        if (node.getBloc() != null) {
            node.getBloc().apply(this);
        }
        SaInst thenBlock = (SaInst) this.returnValue;

        // Crée l'instruction if (sans else)
        this.returnValue = new SaInstSi(condition, thenBlock, null);
    }

    /**
     * Traite une condition avec else (if-else)
     */
    @Override
    public void caseASinonCondition(ASinonCondition node) {
        // Récupère la condition
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp condition = (SaExp) this.returnValue;

        // Récupère le bloc then
        if (node.getSi2() != null) {
            node.getSi2().apply(this);
        }
        SaInst thenBlock = (SaInst) this.returnValue;

        // Récupère le bloc else
        if (node.getSinon2() != null) {
            node.getSinon2().apply(this);
        }
        SaInst elseBlock = (SaInst) this.returnValue;

        // Crée l'instruction if-else
        this.returnValue = new SaInstSi(condition, thenBlock, elseBlock);
    }

    // ===============================================================
    // Méthodes de visite des instructions de retour et d'écriture
    // ===============================================================

    /**
     * Traite une instruction de retour
     */
    @Override
    public void caseARetour(ARetour node) {
        // Récupère l'expression de retour
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp exp = (SaExp) this.returnValue;

        // Crée l'instruction de retour
        this.returnValue = new SaInstRetour(exp);
    }

    /**
     * Traite une instruction d'écriture
     */
    @Override
    public void caseAEcrireInstruction(AEcrireInstruction node) {
        // Récupère l'expression à écrire
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp exp = (SaExp) this.returnValue;

        // Crée l'instruction d'écriture
        this.returnValue = new SaInstEcriture(exp);
    }

    // ===============================================================
    // Méthodes de visite des variables
    // ===============================================================

    /**
     * Traite une variable simple (identificateur)
     */
    @Override
    public void caseAIdentificateurVar(AIdentificateurVar node) {
        // Récupère le nom de la variable
        String name = node.getIdent().getText();

        // Crée la variable simple
        this.returnValue = new SaVarSimple(name);
    }

    /**
     * Traite une variable indicée (tableau)
     */
    @Override
    public void caseAIdentificateurAvecTableauVar(AIdentificateurAvecTableauVar node) {
        // Récupère le nom de la variable
        String name = node.getIdent().getText();

        // Récupère l'expression d'indice
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp index = (SaExp) this.returnValue;

        // Crée la variable indicée
        this.returnValue = new SaVarIndicee(name, index);
    }

    // ===============================================================
    // Méthodes de visite des expressions d'appel de fonction
    // ===============================================================

    /**
     * Traite une expression d'appel de fonction
     */
    @Override
    public void caseAAppelfonctionExpr(AAppelfonctionExpr node) {
        // Récupère le nom de la fonction
        String name = node.getIdent().getText();

        // Récupère les arguments
        if (node.getListexp() != null) {
            node.getListexp().apply(this);
        }
        SaLExp args = (SaLExp) this.returnValue;

        // Crée l'appel de fonction
        SaAppel appel = new SaAppel(name, args);

        // Crée l'expression d'appel de fonction
        this.returnValue = new SaExpAppel(appel);
    }

    // ===============================================================
    // Méthodes de visite des listes d'expressions
    // ===============================================================

    /**
     * Traite une liste d'expressions
     */
    @Override
    public void caseAExpressionListexp(AExpressionListexp node) {
        // Récupère l'expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp head = (SaExp) this.returnValue;

        // Récupère le reste de la liste
        if (node.getListexpPrime() != null) {
            node.getListexpPrime().apply(this);
        }
        SaLExp tail = (SaLExp) this.returnValue;

        // Crée le nœud liste
        this.returnValue = new SaLExp(head, tail);
    }

    /**
     * Traite une liste vide d'expressions
     */
    @Override
    public void caseAEpsilonListexp(AEpsilonListexp node) {
        this.returnValue = null;
    }

    /**
     * Traite une continuation de liste d'expressions
     */
    @Override
    public void caseAExpressionListexpPrime(AExpressionListexpPrime node) {
        // Récupère l'expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp head = (SaExp) this.returnValue;

        // Récupère le reste de la liste
        if (node.getListexpPrime() != null) {
            node.getListexpPrime().apply(this);
        }
        SaLExp tail = (SaLExp) this.returnValue;

        // Crée le nœud liste
        this.returnValue = new SaLExp(head, tail);
    }

    /**
     * Traite une fin de liste d'expressions
     */
    @Override
    public void caseAEpsilonListexpPrime(AEpsilonListexpPrime node) {
        this.returnValue = null;
    }

    // ===============================================================
    // Méthodes de visite des expressions
    // ===============================================================

    /**
     * Traite une expression OR (OU logique)
     */
    @Override
    public void caseAOuExp(AOuExp node) {
        // Récupère l'opérande gauche
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp1() != null) {
            node.getExp1().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression OU
        this.returnValue = new SaExpOr(left, right);
    }

    /**
     * Traite une expression AND (ET logique)
     */
    @Override
    public void caseAEtExp1(AEtExp1 node) {
        // Récupère l'opérande gauche
        if (node.getExp1() != null) {
            node.getExp1().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression ET
        this.returnValue = new SaExpAnd(left, right);
    }

    /**
     * Traite une expression de comparaison INFÉRIEUR
     */
    @Override
    public void caseAInfExp2(AInfExp2 node) {
        // Récupère l'opérande gauche
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression INFÉRIEUR
        this.returnValue = new SaExpInf(left, right);
    }

    /**
     * Traite une expression de comparaison ÉGAL
     */
    @Override
    public void caseAEgalExp2(AEgalExp2 node) {
        // Récupère l'opérande gauche
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression ÉGAL
        this.returnValue = new SaExpEqual(left, right);
    }

    /**
     * Traite une expression d'ADDITION
     */
    @Override
    public void caseAPlusExp3(APlusExp3 node) {
        // Récupère l'opérande gauche
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression ADDITION
        this.returnValue = new SaExpAdd(left, right);
    }

    /**
     * Traite une expression de SOUSTRACTION
     */
    @Override
    public void caseAMoinsExp3(AMoinsExp3 node) {
        // Récupère l'opérande gauche
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression SOUSTRACTION
        this.returnValue = new SaExpSub(left, right);
    }

    /**
     * Traite une expression de MULTIPLICATION
     */
    @Override
    public void caseAMultExp4(AMultExp4 node) {
        // Récupère l'opérande gauche
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression MULTIPLICATION
        this.returnValue = new SaExpMult(left, right);
    }

    /**
     * Traite une expression de DIVISION
     */
    @Override
    public void caseADivExp4(ADivExp4 node) {
        // Récupère l'opérande gauche
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Récupère l'opérande droite
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Crée l'expression DIVISION
        this.returnValue = new SaExpDiv(left, right);
    }

    /**
     * Traite une expression de NÉGATION
     */
    @Override
    public void caseANonExp5(ANonExp5 node) {
        // Récupère l'opérande
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        SaExp operand = (SaExp) this.returnValue;

        // Crée l'expression NON
        this.returnValue = new SaExpNot(operand);
    }

    /**
     * Traite une expression entre parenthèses
     */
    @Override
    public void caseAOparentheseExp6(AOparentheseExp6 node) {
        // Propage simplement l'expression interne
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'expression
    }

    /**
     * Traite une expression constante entière
     */
    @Override
    public void caseANombreExp7(ANombreExp7 node) {
        // Récupère la valeur entière
        int value = Integer.parseInt(node.getNombre().getText());

        // Crée l'expression entière
        this.returnValue = new SaExpInt(value);
    }

    /**
     * Traite une expression constante booléenne VRAI
     */
    @Override
    public void caseAVraiExp7(AVraiExp7 node) {
        // Crée l'expression booléenne VRAI
        this.returnValue = new SaExpVrai();
    }

    /**
     * Traite une expression constante booléenne FAUX
     */
    @Override
    public void caseAFauxExp7(AFauxExp7 node) {
        // Crée l'expression booléenne FAUX
        this.returnValue = new SaExpFaux();
    }

    /**
     * Traite une expression de variable
     */
    @Override
    public void caseAVarExp7(AVarExp7 node) {
        // Récupère la variable
        if (node.getVar() != null) {
            node.getVar().apply(this);
        }
        SaVar var = (SaVar) this.returnValue;

        // Crée l'expression de variable
        this.returnValue = new SaExpVar(var);
    }

    /**
     * Traite une expression de lecture
     */
    @Override
    public void caseALireExp7(ALireExp7 node) {
        // Crée l'expression de lecture
        this.returnValue = new SaExpLire();
    }

    // ===============================================================
    // Méthodes de propagation pour la hiérarchie d'expressions
    // ===============================================================

    /**
     * Propage exp vers exp1
     */
    @Override
    public void caseANextExp(ANextExp node) {
        if (node.getExp1() != null) {
            node.getExp1().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp1
    }

    /**
     * Propage exp1 vers exp2
     */
    @Override
    public void caseANextExp1(ANextExp1 node) {
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp2
    }

    /**
     * Propage exp2 vers exp3
     */
    @Override
    public void caseANextExp2(ANextExp2 node) {
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp3
    }

    /**
     * Propage exp3 vers exp4
     */
    @Override
    public void caseANextExp3(ANextExp3 node) {
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp4
    }

    /**
     * Propage exp4 vers exp5
     */
    @Override
    public void caseANextExp4(ANextExp4 node) {
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp5
    }

    /**
     * Propage exp5 vers exp6
     */
    @Override
    public void caseANextExp5(ANextExp5 node) {
        if (node.getExp6() != null) {
            node.getExp6().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp6
    }

    /**
     * Propage exp6 vers exp7
     */
    @Override
    public void caseANextExp6(ANextExp6 node) {
        if (node.getExp7() != null) {
            node.getExp7().apply(this);
        }
        // returnValue est déjà défini par le visiteur d'exp7
    }
}
