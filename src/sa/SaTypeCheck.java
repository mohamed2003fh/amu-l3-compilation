package sa;
import util.Type;
import util.Error;
import ts.*;

public class SaTypeCheck extends SaDepthFirstVisitor <Void>{
	private TsItemFct fonctionCourante;

	public SaTypeCheck(SaNode root)
	{
		try{
			root.accept(this);
		} catch(ErrorException e){
			System.err.print("ERREUR DE TYPAGE : ");
			System.err.println(e.getMessage());
			System.exit(e.getCode());
		} catch(Exception e){
			System.err.println("ERREUR INATTENDUE : " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public void defaultIn(SaNode node)
	{
		//                      System.out.println("<" + node.getClass().getSimpleName() + ">");
	}

	public void defaultOut(SaNode node)
	{
		//              System.out.println("</" + node.getClass().getSimpleName() + ">");
	}

	// Program entry point
	@Override
	public Void visit(SaProg node) throws Exception {
		defaultIn(node);

		// Check global variables
		if (node.getVariables() != null)
			node.getVariables().accept(this);

		// Check functions
		if (node.getFonctions() != null)
			node.getFonctions().accept(this);

		defaultOut(node);
		return null;
	}

	// Function declaration
	@Override
	public Void visit(SaDecFonc node) throws Exception {
		defaultIn(node);

		// Set current function for return type checking
		fonctionCourante = node.tsItem;

		// Check parameters
		if (node.getParametres() != null)
			node.getParametres().accept(this);

		// Check local variables
		if (node.getVariable() != null)
			node.getVariable().accept(this);

		// Check function body
		if (node.getCorps() != null)
			node.getCorps().accept(this);

		// Reset current function
		fonctionCourante = null;

		defaultOut(node);
		return null;
	}

	// Function call
	@Override
	public Void visit(SaAppel node) throws Exception {
		defaultIn(node);

		TsItemFct fct = node.tsItem;
		if (fct == null)
			throw new ErrorException(Error.TYPE, "function not found: " + node.getNom());

		// Check arguments
		SaLExp args = node.getArguments();
		int argCount = (args != null) ? args.length() : 0;

		if (argCount != fct.getNbArgs())
			throw new ErrorException(Error.TYPE, "function " + node.getNom() + " called with wrong number of arguments");

		// Check argument types
		if (args != null) {
			args.accept(this);

			// Get parameter types from function declaration
			SaLDecVar params = fct.saDecFonc.getParametres();

			// Compare argument types with parameter types
			SaLExp currentArg = args;
			SaLDecVar currentParam = params;

			while (currentArg != null && currentParam != null) {
				Type argType = currentArg.getTete().getType();
				Type paramType = currentParam.getTete().getType();

				if (!Type.checkCompatibility(argType, paramType))
					throw new ErrorException(Error.TYPE, "argument type mismatch in call to " + node.getNom());

				currentArg = currentArg.getQueue();
				currentParam = currentParam.getQueue();
			}
		}

		defaultOut(node);
		return null;
	}

	// Function call expression
	@Override
	public Void visit(SaExpAppel node) throws Exception {
		defaultIn(node);

		// Check the function call
		node.getVal().accept(this);

		defaultOut(node);
		return null;
	}

	// Return statement
	@Override
	public Void visit(SaInstRetour node) throws Exception {
		defaultIn(node);

		// Check return expression
		if (node.getVal() != null)
			node.getVal().accept(this);

		// Check return type compatibility with function declaration
		if (fonctionCourante != null) {
			Type returnType = node.getVal().getType();
			Type declaredType = fonctionCourante.getTypeRetour();

			if (!Type.checkCompatibility(returnType, declaredType))
				throw new ErrorException(Error.TYPE, "return type mismatch");
		}

		defaultOut(node);
		return null;
	}

	// Assignment
	@Override
	public Void visit(SaInstAffect node) throws Exception {
		defaultIn(node);

		// Check left-hand side
		node.getLhs().accept(this);

		// Check right-hand side
		node.getRhs().accept(this);

		// Check type compatibility
		// Get type from TsItemVar for the left-hand side
		TsItemVar lhsItem = node.getLhs().getTsItem();
		if (lhsItem == null)
			throw new ErrorException(Error.TYPE, "variable not found in symbol table");

		Type lhsType = lhsItem.getType();
		Type rhsType = node.getRhs().getType();

		if (!Type.checkCompatibility(lhsType, rhsType))
			throw new ErrorException(Error.TYPE, "assignment type mismatch");

		defaultOut(node);
		return null;
	}

	// If statement
	@Override
	public Void visit(SaInstSi node) throws Exception {
		defaultIn(node);

		// Check condition
		node.getTest().accept(this);

		// Condition must be boolean
		if (!Type.checkCompatibility(node.getTest().getType(), Type.BOOL))
			throw new ErrorException(Error.TYPE, "if condition must be boolean");

		// Check then branch
		if (node.getAlors() != null)
			node.getAlors().accept(this);

		// Check else branch
		if (node.getSinon() != null)
			node.getSinon().accept(this);

		defaultOut(node);
		return null;
	}

	// While statement
	@Override
	public Void visit(SaInstTantQue node) throws Exception {
		defaultIn(node);

		// Check condition
		node.getTest().accept(this);

		// Condition must be boolean
		if (!Type.checkCompatibility(node.getTest().getType(), Type.BOOL))
			throw new ErrorException(Error.TYPE, "while condition must be boolean");

		// Check body
		if (node.getFaire() != null)
			node.getFaire().accept(this);

		defaultOut(node);
		return null;
	}

	// Variable access
	@Override
	public Void visit(SaVarSimple node) throws Exception {
		defaultIn(node);
		// Type checking for variable access is handled by the symbol table
		defaultOut(node);
		return null;
	}

	// Array access
	@Override
	public Void visit(SaVarIndicee node) throws Exception {
		defaultIn(node);

		// Check index expression
		node.getIndice().accept(this);

		// Index must be integer
		if (!Type.checkCompatibility(node.getIndice().getType(), Type.ENTIER))
			throw new ErrorException(Error.TYPE, "array index must be integer");

		defaultOut(node);
		return null;
	}

	// Variable expression
	@Override
	public Void visit(SaExpVar node) throws Exception {
		defaultIn(node);

		// Check variable
		node.getVar().accept(this);

		defaultOut(node);
		return null;
	}

	// Integer literal
	@Override
	public Void visit(SaExpInt node) throws Exception {
		defaultIn(node);
		// Integer literals are always of type ENTIER
		defaultOut(node);
		return null;
	}

	// True literal
	@Override
	public Void visit(SaExpVrai node) throws Exception {
		defaultIn(node);
		// True literals are always of type BOOL
		defaultOut(node);
		return null;
	}

	// False literal
	@Override
	public Void visit(SaExpFaux node) throws Exception {
		defaultIn(node);
		// False literals are always of type BOOL
		defaultOut(node);
		return null;
	}

	// Read expression
	@Override
	public Void visit(SaExpLire node) throws Exception {
		defaultIn(node);
		// Read expressions are always of type ENTIER
		defaultOut(node);
		return null;
	}

	// Write instruction
	@Override
	public Void visit(SaInstEcriture node) throws Exception {
		defaultIn(node);

		// Check expression to write
		if (node.getArg() != null) {
			node.getArg().accept(this);

			// Expression can be either integer or boolean
			Type argType = node.getArg().getType();
			if (!Type.checkCompatibility(argType, Type.ENTIER) && !Type.checkCompatibility(argType, Type.BOOL))
				throw new ErrorException(Error.TYPE, "write argument must be integer or boolean");
		}

		defaultOut(node);
		return null;
	}

	// Addition
	@Override
	public Void visit(SaExpAdd node) throws Exception
	{
		defaultIn(node);
		node.getOp1().accept(this);
		node.getOp2().accept(this);
		if(!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
				!Type.checkCompatibility(node.getOp2().getType(),Type.ENTIER))
			throw new ErrorException(Error.TYPE, "exp addition");
		defaultOut(node);
		return null;
	}

	// Subtraction
	@Override
	public Void visit(SaExpSub node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
				!Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
			throw new ErrorException(Error.TYPE, "exp subtraction");

		defaultOut(node);
		return null;
	}

	// Multiplication
	@Override
	public Void visit(SaExpMult node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
				!Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
			throw new ErrorException(Error.TYPE, "exp multiplication");

		defaultOut(node);
		return null;
	}

	// Division
	@Override
	public Void visit(SaExpDiv node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
				!Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
			throw new ErrorException(Error.TYPE, "exp division");

		defaultOut(node);
		return null;
	}

	// Less than
	@Override
	public Void visit(SaExpInf node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
				!Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
			throw new ErrorException(Error.TYPE, "exp less than");

		defaultOut(node);
		return null;
	}

	// Equal
	@Override
	public Void visit(SaExpEqual node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		Type op1Type = node.getOp1().getType();
		Type op2Type = node.getOp2().getType();

		// Both operands must be of the same type (either both ENTIER or both BOOL)
		if (!Type.checkCompatibility(op1Type, op2Type))
			throw new ErrorException(Error.TYPE, "exp equal: operands must be of the same type");

		// And that type must be either ENTIER or BOOL
		if (!Type.checkCompatibility(op1Type, Type.ENTIER) && !Type.checkCompatibility(op1Type, Type.BOOL))
			throw new ErrorException(Error.TYPE, "exp equal: operands must be either integer or boolean");

		defaultOut(node);
		return null;
	}

	// And
	@Override
	public Void visit(SaExpAnd node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.BOOL) ||
				!Type.checkCompatibility(node.getOp2().getType(), Type.BOOL))
			throw new ErrorException(Error.TYPE, "exp and");

		defaultOut(node);
		return null;
	}

	// Or
	@Override
	public Void visit(SaExpOr node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);
		node.getOp2().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.BOOL) ||
				!Type.checkCompatibility(node.getOp2().getType(), Type.BOOL))
			throw new ErrorException(Error.TYPE, "exp or");

		defaultOut(node);
		return null;
	}

	// Not
	@Override
	public Void visit(SaExpNot node) throws Exception {
		defaultIn(node);

		node.getOp1().accept(this);

		if (!Type.checkCompatibility(node.getOp1().getType(), Type.BOOL))
			throw new ErrorException(Error.TYPE, "exp not");

		defaultOut(node);
		return null;
	}

	// Lists of instructions
	@Override
	public Void visit(SaLInst node) throws Exception {
		defaultIn(node);

		if (node.getTete() != null)
			node.getTete().accept(this);

		if (node.getQueue() != null)
			node.getQueue().accept(this);

		defaultOut(node);
		return null;
	}

	// Block of instructions
	@Override
	public Void visit(SaInstBloc node) throws Exception {
		defaultIn(node);

		if (node.getVal() != null)
			node.getVal().accept(this);

		defaultOut(node);
		return null;
	}

	// Lists of expressions
	@Override
	public Void visit(SaLExp node) throws Exception {
		defaultIn(node);

		if (node.getTete() != null)
			node.getTete().accept(this);

		if (node.getQueue() != null)
			node.getQueue().accept(this);

		defaultOut(node);
		return null;
	}

	// Lists of variable declarations
	@Override
	public Void visit(SaLDecVar node) throws Exception {
		defaultIn(node);

		if (node.getTete() != null)
			node.getTete().accept(this);

		if (node.getQueue() != null)
			node.getQueue().accept(this);

		defaultOut(node);
		return null;
	}

	// Lists of function declarations
	@Override
	public Void visit(SaLDecFonc node) throws Exception {
		defaultIn(node);

		if (node.getTete() != null)
			node.getTete().accept(this);

		if (node.getQueue() != null)
			node.getQueue().accept(this);

		defaultOut(node);
		return null;
	}
}
