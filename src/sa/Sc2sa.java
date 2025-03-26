package sa;
import lParser.analysis.*;
import lParser.node.*;
import util.Type;

public class Sc2sa extends DepthFirstAdapter
{
    private SaNode returnValue;
    private Type returnType;
    private SaProg saRoot = null;

    public void defaultIn(@SuppressWarnings("unused") Node node)
    {
        //System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    public void defaultOut(@SuppressWarnings("unused") Node node)
    {
        //System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    public SaProg getRoot()
    {
        return this.saRoot;
    }

    // Programme
    @Override
    public void caseAProgramme(AProgramme node) {
        // Visit list of variable declarations
        if (node.getListDeclarationVariable() != null) {
            node.getListDeclarationVariable().apply(this);
        }
        SaLDecVar variables = (SaLDecVar) this.returnValue;

        // Visit list of function declarations
        if (node.getListDeclarationFonction() != null) {
            node.getListDeclarationFonction().apply(this);
        }
        SaLDecFonc fonctions = (SaLDecFonc) this.returnValue;

        // Create the program node
        this.saRoot = new SaProg(variables, fonctions);
        this.returnValue = this.saRoot;
    }

    // List of variable declarations
    @Override
    public void caseADeclarationListDeclarationVariable(ADeclarationListDeclarationVariable node) {
        // Visit the declaration
        if (node.getDeclaration() != null) {
            node.getDeclaration().apply(this);
        }
        SaDecVar head = (SaDecVar) this.returnValue;

        // Visit the rest of the list
        if (node.getListDeclarationVariableP() != null) {
            node.getListDeclarationVariableP().apply(this);
        }
        SaLDecVar tail = (SaLDecVar) this.returnValue;

        // Create the list node
        this.returnValue = new SaLDecVar(head, tail);
    }

    @Override
    public void caseAEpsilonListDeclarationVariable(AEpsilonListDeclarationVariable node) {
        this.returnValue = null;
    }

    @Override
    public void caseAVirguleListDeclarationVariableP(AVirguleListDeclarationVariableP node) {
        // Visit the declaration
        if (node.getDeclaration() != null) {
            node.getDeclaration().apply(this);
        }
        SaDecVar head = (SaDecVar) this.returnValue;

        // Visit the rest of the list
        if (node.getListDeclarationVariableP() != null) {
            node.getListDeclarationVariableP().apply(this);
        }
        SaLDecVar tail = (SaLDecVar) this.returnValue;

        // Create the list node
        this.returnValue = new SaLDecVar(head, tail);
    }

    @Override
    public void caseAEpsilonListDeclarationVariableP(AEpsilonListDeclarationVariableP node) {
        this.returnValue = null;
    }

    // Variable declarations
    @Override
    public void caseATypeDeclaration(ATypeDeclaration node) {
        // Get the type
        if (node.getType() != null) {
            node.getType().apply(this);
        }
        Type type = this.returnType;

        // Get the identifier
        String name = node.getIdent().getText();

        // Create the variable declaration
        this.returnValue = new SaDecVarSimple(name, type);
    }

    @Override
    public void caseAType2Declaration(AType2Declaration node) {
        // Get the type
        if (node.getType() != null) {
            node.getType().apply(this);
        }
        Type type = this.returnType;

        // Get the identifier and size
        String name = node.getIdent().getText();
        int size = Integer.parseInt(node.getNombre().getText());

        // Create the array declaration
        this.returnValue = new SaDecTab(name, type, size);
    }

    // Types
    @Override
    public void caseAEntierType(AEntierType node) {
        this.returnType = Type.ENTIER;
    }

    @Override
    public void caseABoolType(ABoolType node) {
        this.returnType = Type.BOOL;
    }

    // List of function declarations
    @Override
    public void caseADeclarationfonctionListDeclarationFonction(ADeclarationfonctionListDeclarationFonction node) {
        // Visit the function declaration
        if (node.getDeclarationfonction() != null) {
            node.getDeclarationfonction().apply(this);
        }
        SaDecFonc head = (SaDecFonc) this.returnValue;

        this.returnValue = new SaLDecFonc(head, null);
    }

    @Override
    public void caseADeclarationfonctionType2ListDeclarationFonction(ADeclarationfonctionType2ListDeclarationFonction node) {
        // Visit the function declaration
        if (node.getDeclarationfonction() != null) {
            node.getDeclarationfonction().apply(this);
        }
        SaDecFonc head = (SaDecFonc) this.returnValue;

        // Visit the rest of the list
        if (node.getListDeclarationFonction() != null) {
            node.getListDeclarationFonction().apply(this);
        }
        SaLDecFonc tail = (SaLDecFonc) this.returnValue;

        // Create the list node
        this.returnValue = new SaLDecFonc(head, tail);
    }

    // Function declaration
    @Override
    public void caseADeclarationfonction(ADeclarationfonction node) {
        // Get the return type
        Type returnType = Type.NUL; // Changed from Type.VOID to Type.NUL
        if (node.getTypeOption() != null) {
            node.getTypeOption().apply(this);
            returnType = this.returnType;
        }

        // Get the function name
        String name = node.getIdent().getText();

        // Get the parameters
        SaLDecVar params = null;
        if (node.getParametre() != null) {
            node.getParametre().apply(this);
            params = (SaLDecVar) this.returnValue;
        }

        // Get the local variables
        SaLDecVar locals = null;
        if (node.getLocal() != null) {
            node.getLocal().apply(this);
            locals = (SaLDecVar) this.returnValue;
        }

        // Get the function body
        SaInst body = null;
        if (node.getBloc() != null) {
            node.getBloc().apply(this);
            body = (SaInst) this.returnValue;
        }

        // Create the function declaration
        this.returnValue = new SaDecFonc(name, returnType, params, locals, body);
    }

    // Type option (for function return type)
    @Override
    public void caseATypeTypeOption(ATypeTypeOption node) {
        if (node.getType() != null) {
            node.getType().apply(this);
        }
        // returnType is already set by the type visitor
    }

    @Override
    public void caseAEpsilonTypeOption(AEpsilonTypeOption node) {
        this.returnType = Type.NUL; // Changed from Type.VOID to Type.NUL
    }

    // Block of instructions
    @Override
    public void caseABloc(ABloc node) {
        if (node.getListinst() != null) {
            node.getListinst().apply(this);
        }
        this.returnValue = new SaInstBloc((SaLInst) this.returnValue);
    }

    // List of instructions
    @Override
    public void caseAInstructionListinst(AInstructionListinst node) {
        // Visit the instruction
        if (node.getInstruction() != null) {
            node.getInstruction().apply(this);
        }
        SaInst head = (SaInst) this.returnValue;

        // Visit the rest of the list
        if (node.getListinst() != null) {
            node.getListinst().apply(this);
        }
        SaLInst tail = (SaLInst) this.returnValue;

        // Create the list node
        this.returnValue = new SaLInst(head, tail);
    }

    @Override
    public void caseAEpsilonListinst(AEpsilonListinst node) {
        this.returnValue = null;
    }

    // Instructions
    @Override
    public void caseAAffectationInstruction(AAffectationInstruction node) {
        if (node.getAffectation() != null) {
            node.getAffectation().apply(this);
        }
        // returnValue is already set by the affectation visitor
    }

    @Override
    public void caseAConditionInstruction(AConditionInstruction node) {
        if (node.getCondition() != null) {
            node.getCondition().apply(this);
        }
        // returnValue is already set by the condition visitor
    }

    @Override
    public void caseATantqueInstruction(ATantqueInstruction node) {
        // Get the condition
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp condition = (SaExp) this.returnValue;

        // Get the body
        if (node.getBloc() != null) {
            node.getBloc().apply(this);
        }
        SaInst body = (SaInst) this.returnValue;

        // Create the while instruction
        this.returnValue = new SaInstTantQue(condition, body);
    }

    @Override
    public void caseAAfInstruction(AAfInstruction node) {
        // Get the function name
        String name = node.getIdent().getText();

        // Get the arguments
        if (node.getListexp() != null) {
            node.getListexp().apply(this);
        }
        SaLExp args = (SaLExp) this.returnValue;

        // Create the function call (SaAppel implements SaInst directly)
        this.returnValue = new SaAppel(name, args);
    }

    @Override
    public void caseARetourInstruction(ARetourInstruction node) {
        if (node.getRetour() != null) {
            node.getRetour().apply(this);
        }
        // returnValue is already set by the retour visitor
    }

    @Override
    public void caseAInstrEcrireInstruction(AInstrEcrireInstruction node) {
        if (node.getEcrireInstruction() != null) {
            node.getEcrireInstruction().apply(this);
        }
        // returnValue is already set by the ecrire_instruction visitor
    }

    // Affectation
    @Override
    public void caseAAffectation(AAffectation node) {
        // Get the variable
        if (node.getVar() != null) {
            node.getVar().apply(this);
        }
        SaVar var = (SaVar) this.returnValue;

        // Get the expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp exp = (SaExp) this.returnValue;

        // Create the assignment instruction
        this.returnValue = new SaInstAffect(var, exp);
    }

    // Condition (if/else)
    @Override
    public void caseASiCondition(ASiCondition node) {
        // Get the condition
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp condition = (SaExp) this.returnValue;

        // Get the then block
        if (node.getBloc() != null) {
            node.getBloc().apply(this);
        }
        SaInst thenBlock = (SaInst) this.returnValue;

        // Create the if instruction (without else)
        this.returnValue = new SaInstSi(condition, thenBlock, null);
    }

    @Override
    public void caseASinonCondition(ASinonCondition node) {
        // Get the condition
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp condition = (SaExp) this.returnValue;

        // Get the then block
        if (node.getSi2() != null) {
            node.getSi2().apply(this);
        }
        SaInst thenBlock = (SaInst) this.returnValue;

        // Get the else block
        if (node.getSinon2() != null) {
            node.getSinon2().apply(this);
        }
        SaInst elseBlock = (SaInst) this.returnValue;

        // Create the if-else instruction
        this.returnValue = new SaInstSi(condition, thenBlock, elseBlock);
    }

    // Return statement
    @Override
    public void caseARetour(ARetour node) {
        // Get the return expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp exp = (SaExp) this.returnValue;

        // Create the return instruction
        this.returnValue = new SaInstRetour(exp);
    }

    // Write instruction
    @Override
    public void caseAEcrireInstruction(AEcrireInstruction node) {
        // Get the expression to write
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp exp = (SaExp) this.returnValue;

        // Create the write instruction
        this.returnValue = new SaInstEcriture(exp);
    }

    // Variables
    @Override
    public void caseAIdentificateurVar(AIdentificateurVar node) {
        // Get the variable name
        String name = node.getIdent().getText();

        // Create the simple variable
        this.returnValue = new SaVarSimple(name);
    }

    @Override
    public void caseAIdentificateurAvecTableauVar(AIdentificateurAvecTableauVar node) {
        // Get the variable name
        String name = node.getIdent().getText();

        // Get the index expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp index = (SaExp) this.returnValue;

        // Create the indexed variable
        this.returnValue = new SaVarIndicee(name, index);
    }

    // Function call expression
    @Override
    public void caseAAppelfonctionExpr(AAppelfonctionExpr node) {
        // Get the function name
        String name = node.getIdent().getText();

        // Get the arguments
        if (node.getListexp() != null) {
            node.getListexp().apply(this);
        }
        SaLExp args = (SaLExp) this.returnValue;

        // Create the function call
        SaAppel appel = new SaAppel(name, args);

        // Create the function call expression
        this.returnValue = new SaExpAppel(appel);
    }

    // List of expressions
    @Override
    public void caseAExpressionListexp(AExpressionListexp node) {
        // Get the expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp head = (SaExp) this.returnValue;

        // Get the rest of the list
        if (node.getListexpPrime() != null) {
            node.getListexpPrime().apply(this);
        }
        SaLExp tail = (SaLExp) this.returnValue;

        // Create the list node
        this.returnValue = new SaLExp(head, tail);
    }

    @Override
    public void caseAEpsilonListexp(AEpsilonListexp node) {
        this.returnValue = null;
    }

    @Override
    public void caseAExpressionListexpPrime(AExpressionListexpPrime node) {
        // Get the expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp head = (SaExp) this.returnValue;

        // Get the rest of the list
        if (node.getListexpPrime() != null) {
            node.getListexpPrime().apply(this);
        }
        SaLExp tail = (SaLExp) this.returnValue;

        // Create the list node
        this.returnValue = new SaLExp(head, tail);
    }

    @Override
    public void caseAEpsilonListexpPrime(AEpsilonListexpPrime node) {
        this.returnValue = null;
    }

    // Expressions
    @Override
    public void caseAOuExp(AOuExp node) {
        // Get the left operand
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp1() != null) {
            node.getExp1().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the OR expression
        this.returnValue = new SaExpOr(left, right);
    }

    @Override
    public void caseAEtExp1(AEtExp1 node) {
        // Get the left operand
        if (node.getExp1() != null) {
            node.getExp1().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the AND expression
        this.returnValue = new SaExpAnd(left, right);
    }

    @Override
    public void caseAInfExp2(AInfExp2 node) {
        // Get the left operand
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the LESS THAN expression
        this.returnValue = new SaExpInf(left, right);
    }

    @Override
    public void caseAEgalExp2(AEgalExp2 node) {
        // Get the left operand
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the EQUAL expression
        this.returnValue = new SaExpEqual(left, right);
    }

    @Override
    public void caseAPlusExp3(APlusExp3 node) {
        // Get the left operand
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the ADDITION expression
        this.returnValue = new SaExpAdd(left, right);
    }

    @Override
    public void caseAMoinsExp3(AMoinsExp3 node) {
        // Get the left operand
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the SUBTRACTION expression
        this.returnValue = new SaExpSub(left, right);
    }

    @Override
    public void caseAMultExp4(AMultExp4 node) {
        // Get the left operand
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the MULTIPLICATION expression
        this.returnValue = new SaExpMult(left, right);
    }

    @Override
    public void caseADivExp4(ADivExp4 node) {
        // Get the left operand
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        SaExp left = (SaExp) this.returnValue;

        // Get the right operand
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        SaExp right = (SaExp) this.returnValue;

        // Create the DIVISION expression
        this.returnValue = new SaExpDiv(left, right);
    }

    @Override
    public void caseANonExp5(ANonExp5 node) {
        // Get the operand
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        SaExp operand = (SaExp) this.returnValue;

        // Create the NOT expression
        this.returnValue = new SaExpNot(operand);
    }

    @Override
    public void caseAOparentheseExp6(AOparentheseExp6 node) {
        // Just propagate the inner expression
        if (node.getExp() != null) {
            node.getExp().apply(this);
        }
        // returnValue is already set by the exp visitor
    }

    @Override
    public void caseANombreExp7(ANombreExp7 node) {
        // Get the integer value
        int value = Integer.parseInt(node.getNombre().getText());

        // Create the integer expression
        this.returnValue = new SaExpInt(value);
    }

    @Override
    public void caseAVraiExp7(AVraiExp7 node) {
        // Create the TRUE expression
        this.returnValue = new SaExpVrai();
    }

    @Override
    public void caseAFauxExp7(AFauxExp7 node) {
        // Create the FALSE expression
        this.returnValue = new SaExpFaux();
    }

    @Override
    public void caseAVarExp7(AVarExp7 node) {
        // Get the variable
        if (node.getVar() != null) {
            node.getVar().apply(this);
        }
        SaVar var = (SaVar) this.returnValue;

        // Create the variable expression
        this.returnValue = new SaExpVar(var);
    }

    @Override
    public void caseALireExp7(ALireExp7 node) {
        // Create the READ expression
        this.returnValue = new SaExpLire();
    }

    // Propagation methods for the expression hierarchy
    @Override
    public void caseANextExp(ANextExp node) {
        if (node.getExp1() != null) {
            node.getExp1().apply(this);
        }
        // returnValue is already set by the exp1 visitor
    }

    @Override
    public void caseANextExp1(ANextExp1 node) {
        if (node.getExp2() != null) {
            node.getExp2().apply(this);
        }
        // returnValue is already set by the exp2 visitor
    }

    @Override
    public void caseANextExp2(ANextExp2 node) {
        if (node.getExp3() != null) {
            node.getExp3().apply(this);
        }
        // returnValue is already set by the exp3 visitor
    }

    @Override
    public void caseANextExp3(ANextExp3 node) {
        if (node.getExp4() != null) {
            node.getExp4().apply(this);
        }
        // returnValue is already set by the exp4 visitor
    }

    @Override
    public void caseANextExp4(ANextExp4 node) {
        if (node.getExp5() != null) {
            node.getExp5().apply(this);
        }
        // returnValue is already set by the exp5 visitor
    }

    @Override
    public void caseANextExp5(ANextExp5 node) {
        if (node.getExp6() != null) {
            node.getExp6().apply(this);
        }
        // returnValue is already set by the exp6 visitor
    }

    @Override
    public void caseANextExp6(ANextExp6 node) {
        if (node.getExp7() != null) {
            node.getExp7().apply(this);
        }
        // returnValue is already set by the exp7 visitor
    }
}
