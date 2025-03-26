package ts;

import sa.*;
import util.Error;
import util.Type;

public class Sa2ts extends SaDepthFirstVisitor<Void> {
    enum Context {
        LOCAL,
        GLOBAL,
        PARAM
    }

    private Ts tableGlobale;
    private Ts tableLocaleCourante;
    private Context context;

    public Ts getTableGlobale() {
        return this.tableGlobale;
    }

    public Sa2ts() {
        tableGlobale = new Ts();
        tableLocaleCourante = null;
        context = Context.GLOBAL;
    }

    @Override
    public Void visit(SaDecTab node) throws Exception {
        String idTab = node.getNom();
        Type typeTab = node.getType();
        int tailleTab = node.getTaille();

        // Arrays can only be declared in global scope
        if (context != Context.GLOBAL) {
            throw new ErrorException(Error.TS, "Array " + idTab + " must be declared in global scope");
        }

        // Check BOTH variables and functions for conflicts
        if (tableGlobale.getVar(idTab) != null || tableGlobale.getFct(idTab) != null) {
            throw new ErrorException(Error.TS, "Array " + idTab + " already declared or name conflicts with variable/function");
        }

        // Add array to global table and link to node
        TsItemVar item = tableGlobale.addTab(idTab, typeTab, tailleTab);
        node.setTsItem(item);

        return null;
    }

    @Override
    public Void visit(SaDecFonc node) throws Exception {
        String nom_fonction = node.getNom();
        Type type = node.getTypeRetour();

        // Check if function already exists or name conflicts with variable
        if (tableGlobale.getFct(nom_fonction) != null || tableGlobale.getVar(nom_fonction) != null) {
            throw new ErrorException(Error.TS, "Function " + nom_fonction + " already declared or name conflicts with variable/array");
        }

        // Create local symbol table for the function
        tableLocaleCourante = new Ts();

        // Process parameters
        int paramCount = 0;
        if (node.getParametres() != null) {
            context = Context.PARAM;
            node.getParametres().accept(this);
            paramCount = node.getParametres().length();
        }

        // Add function to global table
        node.tsItem = tableGlobale.addFct(nom_fonction, type, paramCount, tableLocaleCourante, node);

        // Process local variables
        if (node.getVariable() != null) {
            context = Context.LOCAL;

            // Check for duplicate names between parameters and local variables
            if (node.getParametres() != null) {
                SaLDecVar paramList = node.getParametres();
                while (paramList != null) {
                    SaDecVar param = paramList.getTete();
                    if (param != null) {
                        String paramName = param.getNom();
                        SaLDecVar localList = node.getVariable();
                        while (localList != null) {
                            SaDecVar local = localList.getTete();
                            if (local != null && local.getNom().equals(paramName)) {
                                throw new ErrorException(Error.TS, "Local variable " + paramName + " has same name as parameter");
                            }
                            localList = localList.getQueue();
                        }
                    }
                    paramList = paramList.getQueue();
                }
            }

            node.getVariable().accept(this);
        }

        // Process function body
        if (node.getCorps() != null) {
            context = Context.LOCAL;
            node.getCorps().accept(this);
        }

        // Reset context to global
        context = Context.GLOBAL;
        tableLocaleCourante = null;

        return null;
    }

    @Override
    public Void visit(SaDecVar node) throws Exception {
        String nom_var = node.getNom();
        Type type_Var = node.getType();

        if (context == Context.LOCAL) {
            // Check if variable already exists in local scope
            if (tableLocaleCourante.getVar(nom_var) != null) {
                throw new ErrorException(Error.TS, "Variable " + nom_var + " already declared in this function");
            }

            // Add variable to local table
            TsItemVar item = tableLocaleCourante.addVar(nom_var, type_Var);
            node.setTsItem(item);

        } else if (context == Context.PARAM) {
            // Check if parameter already exists
            if (tableLocaleCourante.getVar(nom_var) != null) {
                throw new ErrorException(Error.TS, "Parameter " + nom_var + " already declared");
            }

            // Add parameter to local table
            TsItemVar item = tableLocaleCourante.addParam(nom_var, type_Var);
            node.setTsItem(item);

        } else if (context == Context.GLOBAL) {
            // Check if variable already exists in global scope or conflicts with function
            if (tableGlobale.getVar(nom_var) != null || tableGlobale.getFct(nom_var) != null) {
                throw new ErrorException(Error.TS, "Variable " + nom_var + " already declared or conflicts with function name");
            }

            // Add variable to global table
            TsItemVar item = tableGlobale.addVar(nom_var, type_Var);
            node.setTsItem(item);
        }

        return null;
    }

    @Override
    public Void visit(SaVarSimple node) throws Exception {
        String nom_var = node.getNom();
        TsItemVar var = null;

        // Search for variable in current scope first, then global
        if (tableLocaleCourante != null) {
            var = tableLocaleCourante.getVar(nom_var);
        }

        // If not found in local scope, look in global scope
        if (var == null) {
            var = tableGlobale.getVar(nom_var);
        }

        // If variable not found anywhere, report error
        if (var == null) {
            throw new ErrorException(Error.TS, "Variable " + nom_var + " not declared");
        }

        // Check that it's not an array being used without index
        if (var instanceof TsItemVarTab) {
            throw new ErrorException(Error.TS, "Array " + nom_var + " cannot be used without index");
        }

        // Link the variable usage to its symbol table entry
        node.tsItem = (TsItemVarSimple) var;

        return null;
    }

    @Override
    public Void visit(SaVarIndicee node) throws Exception {
        String nom_var = node.getNom();

        // Process the index expression
        if (node.getIndice() != null) {
            node.getIndice().accept(this);
        }

        // Look for the array in the global scope (arrays are always global)
        TsItemVar var = tableGlobale.getVar(nom_var);

        // If array not found, report error
        if (var == null) {
            throw new ErrorException(Error.TS, "Array " + nom_var + " not declared");
        }

        // Check if it's actually an array
        if (!(var instanceof TsItemVarTab)) {
            throw new ErrorException(Error.TS, nom_var + " is not an array");
        }

        // Link the array usage to its symbol table entry
        node.tsItem = var;

        return null;
    }

    @Override
    public Void visit(SaAppel node) throws Exception {
        String nom_fonction = node.getNom();
        SaLExp arguments = node.getArguments();

        // Look for the function in the global scope
        TsItemFct fct = tableGlobale.getFct(nom_fonction);

        // If function not found, report error
        if (fct == null) {
            throw new ErrorException(Error.TS, "Function " + nom_fonction + " not declared");
        }

        // Process arguments
        int argCount = 0;
        if (arguments != null) {
            arguments.accept(this);
            argCount = arguments.length();
        }

        // Check if argument count matches parameter count
        if (argCount != fct.getNbArgs()) {
            throw new ErrorException(Error.TS, "Function " + nom_fonction + " called with " + argCount +
                    " arguments but declared with " + fct.getNbArgs() + " parameters");
        }

        // Link the function call to its symbol table entry
        node.tsItem = fct;

        return null;
    }

    // This method is added to ensure the program has a main function
    @Override
    public Void visit(SaProg node) throws Exception {
        // Process global variables
        if (node.getVariables() != null) {
            node.getVariables().accept(this);
        }

        // Process function declarations
        if (node.getFonctions() != null) {
            node.getFonctions().accept(this);
        }

        // Check if main function exists
        TsItemFct mainFct = tableGlobale.getFct("main");
        if (mainFct == null) {
            throw new ErrorException(Error.TS, "No main function declared");
        }

        // Check if main has no parameters
        if (mainFct.getNbArgs() != 0) {
            throw new ErrorException(Error.TS, "Main function should have no parameters");
        }

        return null;
    }
}
