package sa;
import lParser.analysis.*;
import lParser.node.*;
import util.Type;
import lParser.analysis.DepthFirstAdapter;

import java.util.ArrayList;

public class Sc2sa extends DepthFirstAdapter
{
    private SaNode returnValue;
    private Type returnType;
    private SaProg saRoot = null;

    // Listes temporaires pour accumuler les déclarations globales
    private ArrayList<SaDecVar> globalVarList = new ArrayList<>();
    private ArrayList<SaDecFonc> globalFoncList = new ArrayList<>();

    // Exemples de case pour AEntierType / ABoolType
    @Override
    public void caseAEntierType(AEntierType node)
    {
        // => entier
        this.returnType = Type.ENTIER;
    }
    @Override
    public void caseABoolType(ABoolType node)
    {
        // => bool
        this.returnType = Type.BOOL;
    }

    @Override
    public void caseAEpsilonTypeOption(AEpsilonTypeOption node)
    {
        // On veut dire : pas de type => null
        this.returnType = null;
        // Pas besoin de set returnValue, c’est juste un "vide".
    }

    @Override
    public void caseAEpsilonListDeclarationVariableP(AEpsilonListDeclarationVariableP node)
    {
        this.returnValue = null;
    }

    public void defaultIn(@SuppressWarnings("unused") Node node)
    {
	//System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    public void defaultOut(@SuppressWarnings("unused") Node node)
    {
	//System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    public SaProg getRoot() {return this.saRoot;}

    private SaLDecVar buildSaLDecVar(ArrayList<SaDecVar> vars, int i){
        if(i >= vars.size()) return null;
        return new SaLDecVar(vars.get(i), buildSaLDecVar(vars, i+1));
    }

    private SaLDecFonc buildSaLDecFonc(ArrayList<SaDecFonc> foncs, int i){
        if(i >= foncs.size()) return null;
        return new SaLDecFonc(foncs.get(i), buildSaLDecFonc(foncs, i+1));
    }

    @Override
    public void caseAProgramme(AProgramme node)
    {
        // 1) Visiter la liste de déclarations globales
        node.getListDeclarationGlobal().apply(this);

        // 2) Construire la liste chaînée pour les variables
        SaLDecVar varList = buildSaLDecVar(this.globalVarList, 0);

        // 3) Construire la liste chaînée pour les fonctions
        SaLDecFonc foncList = buildSaLDecFonc(this.globalFoncList, 0);

        // 4) Créer la racine de l’AST
        this.saRoot = new SaProg(varList, foncList);

        // On met aussi returnValue pour cohérence
        this.returnValue = this.saRoot;
    }


    @Override
    public void caseADeclarationGlobalListVListDeclarationGlobal(ADeclarationGlobalListVListDeclarationGlobal node)
    {
        // On ignore le token "virgule"
        node.getDeclarationGlobal().apply(this);
        node.getListDeclarationGlobal().apply(this);

        this.returnValue = null;
    }

    @Override
    public void caseADeclarationDeclarationGlobal(ADeclarationDeclarationGlobal node)
    {
        // 1) Parcours de la sous-règle "declaration"
        //    (ça donnera un SaDecVar ou SaDecTab dans returnValue)
        node.getDeclaration().apply(this);

        // 2) Récupération du résultat
        //    (on suppose que c’est forcément une variable/tab, donc un "SaDecVar"
        //     ou dérivé. Si vous gérez SaDecTab comme extends SaDecVar,
        //     le cast fonctionne.)
        SaDecVar decVar = (SaDecVar) this.returnValue;

        // 3) On l’ajoute dans la liste des variables globales
        this.globalVarList.add(decVar);

        // 4) On remet returnValue à null (on a déjà stocké ce qu'il faut)
        this.returnValue = null;
    }

    @Override
    public void caseADeclarationfonctionDeclarationGlobal(ADeclarationfonctionDeclarationGlobal node)
    {
        // 1) Parcourir la sous-production "declarationfonction"
        node.getDeclarationfonction().apply(this);

        // 2) Récupérer le SaDecFonc
        SaDecFonc decFonc = (SaDecFonc) this.returnValue;

        // 3) Si vous maintenez des listes globales :
        this.globalFoncList.add(decFonc);

        // Sinon, on se contente de faire :
        this.returnValue = decFonc;
    }

    @Override
    public void caseATypeDeclaration(ATypeDeclaration node)
    {
        // 1) Récupérer le type
        node.getType().apply(this);     // Va définir this.returnType
        Type varType = this.returnType; // On stocke en local

        // 2) Récupérer le nom de variable
        String varName = node.getIdent().getText();

        // 3) Créer le nœud AST correspondant
        SaDecVarSimple dec = new SaDecVarSimple(varName, varType);

        // 4) ReturnValue = ce nœud
        this.returnValue = dec;
    }

    @Override
    public void caseAType2Declaration(AType2Declaration node)
    {
        // 1) Récupérer le type
        node.getType().apply(this);     // => this.returnType
        Type tabType = this.returnType;

        // 2) Nom
        String tabName = node.getIdent().getText();

        // 3) Taille
        int taille = Integer.parseInt(node.getNombre().getText());

        // 4) Construire le nœud
        SaDecTab decTab = new SaDecTab(tabName, tabType, taille);

        // 5) ReturnValue
        this.returnValue = decTab;
    }

    private SaLDecVar ensureList(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof SaLDecVar) {
            return (SaLDecVar) obj;
        }
        if (obj instanceof SaDecVar) {
            // On "emballe" le nœud simple dans une liste à un élément
            return new SaLDecVar((SaDecVar) obj, null);
        }
        throw new RuntimeException("Type inattendu pour une liste de déclarations de variable : " + obj.getClass());
    }

    @Override
    public void caseADeclarationfonction(ADeclarationfonction node)
    {
        node.getTypeOption().apply(this);
        Type retType = this.returnType; // Si aucun type, ce sera null

        String nomFonc = node.getIdent().getText();

        // Pour les paramètres formels
        node.getParametre().apply(this);
        SaLDecVar paramList = ensureList(this.returnValue);

        // Pour les variables locales
        node.getLocal().apply(this);
        SaLDecVar localList = ensureList(this.returnValue);

        node.getBloc().apply(this);
        SaInst bloc = (SaInst) this.returnValue; // On suppose qu'on aura un SaInstBloc

        SaDecFonc decFonc = new SaDecFonc(nomFonc, retType, paramList, localList, bloc);
        this.returnValue = decFonc;
    }

    @Override
    public void caseAAffectationInstruction(AAffectationInstruction node)
    {
        // descend sur "affectation"
        node.getAffectation().apply(this);
        // Le résultat d’une affectation est un SaInstAffect => this.returnValue
    }

    @Override
    public void caseAAffectation(AAffectation node)
    {
        // var
        node.getVar().apply(this);
        SaVar lhs = (SaVar) this.returnValue;

        // exp
        node.getExp().apply(this);
        SaExp rhs = (SaExp) this.returnValue;

        // Construire l’instruction d’affectation
        SaInstAffect inst = new SaInstAffect(lhs, rhs);

        // => this.returnValue
        this.returnValue = inst;
    }

    @Override
    public void caseAConditionInstruction(AConditionInstruction node)
    {
        // On descend dans "condition"
        node.getCondition().apply(this);
        // Le résultat (un SaInstSi) est déjà dans this.returnValue
    }


    @Override
    public void caseASiCondition(ASiCondition node)
    {
        // 1) Récupérer l’expression test
        node.getExp().apply(this);
        SaExp test = (SaExp) this.returnValue;

        // 2) Récupérer le bloc "alors"
        node.getBloc().apply(this);
        SaInst alors = (SaInst) this.returnValue;
        //  Souvent, c’est un SaInstBloc, mais peu importe : le champ est SaInst.

        // 3) Construire l’instruction
        SaInstSi si = new SaInstSi(test, alors, null);

        // 4) Placer dans returnValue
        this.returnValue = si;
    }

    @Override
    public void caseATantqueInstruction(ATantqueInstruction node)
    {
        // 1) test
        node.getExp().apply(this);
        SaExp test = (SaExp) this.returnValue;

        // 2) bloc
        node.getBloc().apply(this);
        SaInst bloc = (SaInst) this.returnValue;

        // 3) Créer le nœud AST
        SaInstTantQue tq = new SaInstTantQue(test, bloc);

        // 4) this.returnValue
        this.returnValue = tq;
    }


    @Override
    public void caseAEcrireInstruction(AEcrireInstruction node)
    {
        // ecrire '(' exp ')' ';'
        node.getExp().apply(this);
        SaExp arg = (SaExp) this.returnValue;

        SaInstEcriture ecrire = new SaInstEcriture(arg);
        this.returnValue = ecrire;
    }

    @Override
    public void caseARetourInstruction(ARetourInstruction node)
    {
        // 1) Descendre sur "PRetour"
        node.getRetour().apply(this);

        // 2) this.returnValue doit être un SaInstRetour
    }

    @Override
    public void caseARetour(ARetour node)
    {
        // r exp ';'
        node.getExp().apply(this);
        SaExp val = (SaExp) this.returnValue;

        SaInstRetour ret = new SaInstRetour(val);
        this.returnValue = ret;
    }

    @Override
    public void caseAAppelfonctionExprExp7(AAppelfonctionExprExp7 node)
    {
        // 1) Descendre dans appelfonctionExpr
        node.getAppelfonctionExpr().apply(this);

        // 2) Récupérer le SaAppel
        SaAppel appel = (SaAppel) this.returnValue;

        // 3) Créer le SaExpAppel
        SaExpAppel expAppel = new SaExpAppel(appel);

        // 4) Stocker dans returnValue
        this.returnValue = expAppel;
    }

    @Override
    public void caseAAppelfonctionExpr(AAppelfonctionExpr node)
    {
        // ident ( listexp )
        String nom = node.getIdent().getText();

        // Liste d’arguments
        node.getListexp().apply(this);
        SaLExp arguments = (SaLExp) this.returnValue;

        // Construire le SaAppel
        SaAppel appel = new SaAppel(nom, arguments);

        // Stocker
        this.returnValue = appel;
    }

    @Override
    public void caseAIdentificateurVar(AIdentificateurVar node)
    {
        // var = ident
        String nom = node.getIdent().getText();
        SaVarSimple var = new SaVarSimple(nom);
        this.returnValue = var;
    }

    @Override
    public void caseAIdentificateurAvecTableauVar(AIdentificateurAvecTableauVar node)
    {
        // var = ident [ exp ]
        String nom = node.getIdent().getText();

        // Visiter l’expression d’indice
        node.getExp().apply(this);
        SaExp indice = (SaExp) this.returnValue;

        // Construire la variable indexée
        SaVarIndicee var = new SaVarIndicee(nom, indice);
        this.returnValue = var;
    }

    @Override
    public void caseAVarExp7(AVarExp7 node)
    {
        node.getVar().apply(this);
        SaVar var = (SaVar) this.returnValue;

        SaExpVar expVar = new SaExpVar(var);
        this.returnValue = expVar;
    }

    @Override
    public void caseALireExp7(ALireExp7 node)
    {
        // lire
        this.returnValue = new SaExpLire();
    }

    @Override
    public void caseANombreExp7(ANombreExp7 node)
    {
        int val = Integer.parseInt(node.getNombre().getText());
        SaExpInt expInt = new SaExpInt(val);
        this.returnValue = expInt;
    }

    @Override
    public void caseAVraiExp7(AVraiExp7 node)
    {
        this.returnValue = new SaExpVrai();
    }

    @Override
    public void caseAFauxExp7(AFauxExp7 node)
    {
        this.returnValue = new SaExpFaux();
    }

    @Override
    public void caseAPlusExp3(APlusExp3 node)
    {
        // 1) Visiter le fils gauche (exp3)
        node.getExp3().apply(this);
        SaExp left = (SaExp) this.returnValue;

        // 2) Visiter le fils droit (exp4)
        node.getExp4().apply(this);
        SaExp right = (SaExp) this.returnValue;

        // 3) Construire l’opération
        SaExpAdd add = new SaExpAdd(left, right);

        // 4) Stocker
        this.returnValue = add;
    }

    @Override
    public void caseAMoinsExp3(AMoinsExp3 node)
    {
        // 1) Visiter exp3
        node.getExp3().apply(this);
        SaExp left = (SaExp) this.returnValue;

        // 2) Visiter exp4
        node.getExp4().apply(this);
        SaExp right = (SaExp) this.returnValue;

        // 3) Construire Sub
        SaExpSub sub = new SaExpSub(left, right);

        // 4) Stocker
        this.returnValue = sub;
    }

    @Override
    public void caseAMultExp4(AMultExp4 node)
    {
        // 1) exp4
        node.getExp4().apply(this);
        SaExp left = (SaExp) this.returnValue;

        // 2) exp5
        node.getExp5().apply(this);
        SaExp right = (SaExp) this.returnValue;

        // 3) Construire l’opération
        SaExpMult mult = new SaExpMult(left, right);

        // 4) this.returnValue
        this.returnValue = mult;
    }

    @Override
    public void caseADivExp4(ADivExp4 node)
    {
        node.getExp4().apply(this);
        SaExp left = (SaExp) this.returnValue;

        node.getExp5().apply(this);
        SaExp right = (SaExp) this.returnValue;

        SaExpDiv div = new SaExpDiv(left, right);

        this.returnValue = div;
    }

    @Override
    public void caseAEgalExp2(AEgalExp2 node)
    {
        // 1) exp2
        node.getExp2().apply(this);
        SaExp left = (SaExp) this.returnValue;

        // 2) exp3
        node.getExp3().apply(this);
        SaExp right = (SaExp) this.returnValue;

        // 3) new SaExpEqual
        SaExpEqual eq = new SaExpEqual(left, right);
        this.returnValue = eq;
    }


    @Override
    public void caseAInfExp2(AInfExp2 node)
    {
        node.getExp2().apply(this);
        SaExp left = (SaExp) this.returnValue;

        node.getExp3().apply(this);
        SaExp right = (SaExp) this.returnValue;

        SaExpInf inf = new SaExpInf(left, right);
        this.returnValue = inf;
    }

    @Override
    public void caseAEtExp1(AEtExp1 node)
    {
        // 1) exp1
        node.getExp1().apply(this);
        SaExp left = (SaExp) this.returnValue;

        // 2) exp2
        node.getExp2().apply(this);
        SaExp right = (SaExp) this.returnValue;

        // 3) new SaExpAnd
        SaExpAnd and = new SaExpAnd(left, right);
        this.returnValue = and;
    }

    @Override
    public void caseAOuExp(AOuExp node)
    {
        // 1) exp
        node.getExp().apply(this);
        SaExp left = (SaExp) this.returnValue;

        // 2) exp1
        node.getExp1().apply(this);
        SaExp right = (SaExp) this.returnValue;

        SaExpOr or = new SaExpOr(left, right);
        this.returnValue = or;
    }

    @Override
    public void caseANonExp5(ANonExp5 node)
    {
        // "!" exp5
        node.getExp5().apply(this);
        SaExp operand = (SaExp) this.returnValue;

        SaExpNot not = new SaExpNot(operand);
        this.returnValue = not;
    }

    @Override
    public void caseANextExp3(ANextExp3 node)
    {
        node.getExp4().apply(this);
    }
    @Override
    public void caseANextExp4(ANextExp4 node)
    {
        node.getExp5().apply(this);
    }
    @Override
    public void caseANextExp2(ANextExp2 node)
    {
        node.getExp3().apply(this);
    }
    @Override
    public void caseANextExp1(ANextExp1 node)
    {
        node.getExp2().apply(this);
    }
    @Override
    public void caseANextExp(ANextExp node)
    {
        node.getExp1().apply(this);
    }

    /**
     * list_declaration_global = { epsilon } : AEpsilonListDeclarationGlobal
     */
    @Override
    public void caseAEpsilonListDeclarationGlobal(AEpsilonListDeclarationGlobal node)
    {
        // Pas de sous-nœud à visiter.
        // On définit returnValue = null pour signaler "liste vide"
        this.returnValue = null;
    }

    /**
     * list_declaration_variable = { epsilon } : AEpsilonListDeclarationVariable
     */
    @Override
    public void caseAEpsilonListDeclarationVariable(AEpsilonListDeclarationVariable node)
    {
        this.returnValue = null;
    }

    /**
     * listinst = { epsilon } : AEpsilonListinst
     */
    @Override
    public void caseAEpsilonListinst(AEpsilonListinst node)
    {
        this.returnValue = null;
    }

    /**
     * listexp = { epsilon } : AEpsilonListexp
     */
    @Override
    public void caseAEpsilonListexp(AEpsilonListexp node)
    {
        this.returnValue = null;
    }

    /**
     * listexp_prime = { epsilon } : AEpsilonListexpPrime
     */
    @Override
    public void caseAEpsilonListexpPrime(AEpsilonListexpPrime node)
    {
        this.returnValue = null;
    }

    @Override
    public void caseABloc(ABloc node)
    {
        // On ignore les tokens { et }
        // 1) Visiter la liste d’instructions
        node.getListinst().apply(this);
        SaLInst liste = (SaLInst) this.returnValue;

        // 2) Construire l’instruction bloc
        SaInstBloc bloc = new SaInstBloc(liste);

        // 3) this.returnValue
        this.returnValue = bloc;
    }

    @Override
    public void caseAInstructionListinst(AInstructionListinst node)
    {
        // 1) Visiter instruction
        node.getInstruction().apply(this);
        SaInst head = (SaInst) this.returnValue;

        // 2) Visiter listinst
        node.getListinst().apply(this);
        SaLInst tail = (SaLInst) this.returnValue;

        // 3) Construction de SaLInst(tête, queue)
        SaLInst liste = new SaLInst(head, tail);

        // 4) this.returnValue
        this.returnValue = liste;
    }

    @Override
    public void caseASinonCondition(ASinonCondition node)
    {
        // On ignore les tokens TSi, TAlors, TSinon
        // 1) Expression de test
        node.getExp().apply(this);
        SaExp test = (SaExp) this.returnValue;

        // 2) Bloc "si2" (alors)
        node.getSi2().apply(this);
        SaInst blocAlors = (SaInst) this.returnValue;

        // 3) Bloc "sinon2" (sinon)
        node.getSinon2().apply(this);
        SaInst blocSinon = (SaInst) this.returnValue;

        // 4) Construire l’instruction si avec else
        SaInstSi si = new SaInstSi(test, blocAlors, blocSinon);

        // 5) this.returnValue
        this.returnValue = si;
    }

    @Override
    public void caseAExpressionListexp(AExpressionListexp node)
    {
        // listexp = exp listexp_prime
        // 1) Visiter exp
        node.getExp().apply(this);
        SaExp head = (SaExp) this.returnValue;

        // 2) Visiter listexp_prime
        node.getListexpPrime().apply(this);
        SaLExp tail = (SaLExp) this.returnValue;

        // 3) Construire la liste d’expressions
        this.returnValue = new SaLExp(head, tail);
    }

    @Override
    public void caseAExpressionListexpPrime(AExpressionListexpPrime node)
    {
        // virgule exp listexp_prime
        // On ignore la virgule
        node.getExp().apply(this);
        SaExp head = (SaExp) this.returnValue;

        node.getListexpPrime().apply(this);
        SaLExp tail = (SaLExp) this.returnValue;

        this.returnValue = new SaLExp(head, tail);
    }

    @Override
    public void caseAVirguleListDeclarationVariableP(AVirguleListDeclarationVariableP node)
    {
        node.getDeclaration().apply(this);
        SaDecVar head = (SaDecVar) this.returnValue; // e.g., SaDecVarSimple("b", Type.ENTIER)

        node.getListDeclarationVariableP().apply(this);
        SaLDecVar tail = (SaLDecVar) this.returnValue; // From recursive call or null

        this.returnValue = new SaLDecVar(head, tail);
    }

    @Override
    public void caseADeclarationListDeclarationVariable(ADeclarationListDeclarationVariable node)
    {
        node.getDeclaration().apply(this);
        SaDecVar head = (SaDecVar) this.returnValue; // e.g., SaDecVarSimple("a", Type.ENTIER)

        node.getListDeclarationVariableP().apply(this);
        SaLDecVar tail = (SaLDecVar) this.returnValue; // From recursive list or null

        this.returnValue = new SaLDecVar(head, tail);
    }

    @Override
    public void caseAAfInstruction(AAfInstruction node)
    {
        // ident ( listexp ) ;
        String nom = node.getIdent().getText();

        node.getListexp().apply(this);
        SaLExp arguments = (SaLExp) this.returnValue;

        // SaAppel doit implémenter SaInst
        SaAppel appel = new SaAppel(nom, arguments);

        this.returnValue = appel; // => SaInst
    }


}
