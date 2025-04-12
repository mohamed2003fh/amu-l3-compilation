package c3a;
import ts.*;
import sa.*;

// Import necessary Set classes
import java.util.HashSet;
import java.util.Set;

public class Sa2c3a extends SaDepthFirstVisitor <C3aOperand> {
    private C3a c3a;
    int indentation;
    // Add a set to keep track of functions already processed
    private Set<TsItemFct> processedFunctions;

    public C3a getC3a(){return this.c3a;}

    public Sa2c3a(SaNode root, Ts tableGlobale){
        c3a = new C3a();
        // Initialize the set
        processedFunctions = new HashSet<>();

        C3aTemp result = c3a.newTemp();
        TsItemFct mainFunctionItem = tableGlobale.getFct("main");
        if (mainFunctionItem == null) {
            System.err.println("Error: 'main' function not found in the global symbol table.");
            // Handle error appropriately, maybe throw an exception or exit
            return;
        }
        C3aFunction fct = new C3aFunction(mainFunctionItem);
        c3a.ajouteInst(new C3aInstCall(fct, result, ""));
        c3a.ajouteInst(new C3aInstStop(result, ""));
        indentation = 0;

        try {
            root.accept(this);
        } catch (Exception e) {
            System.err.println("Error during C3A code generation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void defaultIn(SaNode node)
    {
        for(int i = 0; i < indentation; i++){System.out.print(" ");}
        indentation++;
        System.out.println("<" + node.getClass().getSimpleName() + ">");
    }

    public void defaultOut(SaNode node)
    {
        indentation--;
        for(int i = 0; i < indentation; i++){System.out.print(" ");}
        System.out.println("</" + node.getClass().getSimpleName() + ">");
    }

    // Program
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

    // Function declaration
    @Override
    public C3aOperand visit(SaDecFonc node) throws Exception {
        defaultIn(node);

        TsItemFct function = node.tsItem;

        // --- CORRECTION START ---
        // Check if this function has already been processed
        if (processedFunctions.contains(function)) {
            // Optional: Add a warning message
            System.err.println("Warning: Skipping duplicate generation for function '" + (function != null ? function.getIdentif() : "null") + "'");
            defaultOut(node);
            return null; // Already processed, do nothing more
        }
        // Mark this function as processed
        processedFunctions.add(function);
        // --- CORRECTION END ---


        // Create function label - use TsItemFct directly instead of C3aFunction
        c3a.ajouteInst(new C3aInstFBegin(function, "entree fonction"));

        // Process parameters
        if(node.getParametres() != null)
            node.getParametres().accept(this);

        // Process local variables
        if(node.getVariable() != null)
            node.getVariable().accept(this);

        // Process function body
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
        // Nothing to do for variable declarations in C3A
        defaultOut(node);
        return null;
    }

    // Array declaration
    @Override
    public C3aOperand visit(SaDecTab node) throws Exception {
        defaultIn(node);
        // Nothing to do for array declarations in C3A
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

    // Write instruction
    @Override
    public C3aOperand visit(SaInstEcriture node) throws Exception {
        defaultIn(node);

        C3aOperand exp = node.getArg().accept(this);
        c3a.ajouteInst(new C3aInstWrite(exp, ""));

        defaultOut(node);
        return null;
    }

    // Return instruction
    @Override
    public C3aOperand visit(SaInstRetour node) throws Exception {
        defaultIn(node);

        C3aOperand exp = node.getVal().accept(this);
        c3a.ajouteInst(new C3aInstReturn(exp, ""));

        defaultOut(node);
        return null;
    }

    // Assignment instruction
    @Override
    public C3aOperand visit(SaInstAffect node) throws Exception {
        defaultIn(node);

        C3aOperand right = node.getRhs().accept(this);

        // Handle left-hand side
        C3aOperand left;
        if(node.getLhs() instanceof SaVarSimple) {
            SaVarSimple var = (SaVarSimple)node.getLhs();
            left = new C3aVar(var.tsItem, null); // Add null as second parameter
        } else if(node.getLhs() instanceof SaVarIndicee) {
            SaVarIndicee var = (SaVarIndicee)node.getLhs();
            C3aOperand index = var.getIndice().accept(this);
            left = new C3aVar(var.tsItem, index);
        } else {
            throw new Exception("Unexpected left-hand side in assignment");
        }

        c3a.ajouteInst(new C3aInstAffect(right, left, ""));

        defaultOut(node);
        return null;
    }

    // If-then-else instruction
    @Override
    public C3aOperand visit(SaInstSi node) throws Exception {
        defaultIn(node);

        C3aOperand test = node.getTest().accept(this);
        C3aLabel labelElse = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        // If test is false, jump to else part
        c3a.ajouteInst(new C3aInstJumpIfEqual(test, c3a.False, labelElse, ""));

        // Then part
        if(node.getAlors() != null)
            node.getAlors().accept(this);

        // Jump to end after then part
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));

        // Else part
        c3a.addLabelToNextInst(labelElse);
        if(node.getSinon() != null)
            node.getSinon().accept(this);

        // End of if-then-else
        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return null;
    }

    // While instruction
    @Override
    public C3aOperand visit(SaInstTantQue node) throws Exception {
        defaultIn(node);

        C3aLabel labelTest = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();

        // Label for the test
        c3a.addLabelToNextInst(labelTest);

        // Test condition
        C3aOperand test = node.getTest().accept(this);

        // If test is false, jump to end
        c3a.ajouteInst(new C3aInstJumpIfEqual(test, c3a.False, labelEnd, ""));

        // Loop body
        if(node.getFaire() != null)
            node.getFaire().accept(this);

        // Jump back to test
        c3a.ajouteInst(new C3aInstJump(labelTest, ""));

        // End of loop
        c3a.addLabelToNextInst(labelEnd);

        defaultOut(node);
        return null;
    }

    // Function call (as instruction)
    @Override
    public C3aOperand visit(SaAppel node) throws Exception {
        defaultIn(node);

        // Process arguments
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

        // Call function
        C3aFunction function = new C3aFunction(node.tsItem);
        C3aTemp result = c3a.newTemp();
        c3a.ajouteInst(new C3aInstCall(function, result, ""));

        defaultOut(node);
        return result; // Return the temporary holding the result, although it might not be used if called as an instruction
    }

    // Function call (as expression)
    @Override
    public C3aOperand visit(SaExpAppel node) throws Exception {
        defaultIn(node);

        // The actual call generation logic (params, call instruction) should be in visit(SaAppel)
        // SaExpAppel likely just holds an SaAppel node.
        C3aOperand result = node.getVal().accept(this); // This should trigger visit(SaAppel)

        defaultOut(node);
        return result; // Return the temporary holding the function's return value
    }

    // Integer constant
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

    // Simple variable
    @Override
    public C3aOperand visit(SaVarSimple node) throws Exception {
        defaultIn(node);

        C3aOperand result = new C3aVar(node.tsItem, null); // Add null as second parameter

        defaultOut(node);
        return result;
    }

    // Array access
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

        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.False, labelFalse, "")); // Short-circuit if op1 is false
        C3aOperand op2 = node.getOp2().accept(this); // Evaluate op2 only if op1 is true
        c3a.ajouteInst(new C3aInstJumpIfEqual(op2, c3a.False, labelFalse, "")); // Check op2

        // Both are true
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));

        // At least one is false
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

        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.True, labelTrue, "")); // Short-circuit if op1 is true
        C3aOperand op2 = node.getOp2().accept(this); // Evaluate op2 only if op1 is false
        c3a.ajouteInst(new C3aInstJumpIfEqual(op2, c3a.True, labelTrue, "")); // Check op2

        // Both are false
        c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));

        // At least one is true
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
        // Use XOR with True (1) which flips the boolean value
        // Or alternatively, use the 1 - op1 logic if boolean values are strictly 0/1
        // Assuming 0/1:
        C3aConstant one = new C3aConstant(1);
        c3a.ajouteInst(new C3aInstSub(one, op1, result, ""));

        // Alternative using jumps (similar to comparison):
        /*
        C3aLabel labelFalse = c3a.newAutoLabel();
        C3aLabel labelEnd = c3a.newAutoLabel();
        c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.True, labelFalse, "")); // If true, jump to set false
        // Input was false, set result to true
        c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
        c3a.ajouteInst(new C3aInstJump(labelEnd, ""));
        // Input was true, set result to false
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

    // Read
    @Override
    public C3aOperand visit(SaExpLire node) throws Exception {
        defaultIn(node);

        C3aOperand result = c3a.newTemp();
        c3a.ajouteInst(new C3aInstRead(result, "read"));

        defaultOut(node);
        return result;
    }
}