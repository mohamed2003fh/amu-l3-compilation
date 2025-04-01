package nasm;
import java.util.*;
import ts.*;
import c3a.*;

public class C3a2nasm implements C3aVisitor <NasmOperand> {
    private C3a c3a;
    private Nasm nasm;
    private Ts tableGlobale;
    private TsItemFct currentFct;
    private NasmRegister esp;
    private NasmRegister ebp;


    public C3a2nasm(C3a c3a, Ts tableGlobale){
        this.c3a = c3a;
        nasm = new Nasm(tableGlobale);
        nasm.setTempCounter(c3a.getTempCounter());

        this.tableGlobale = tableGlobale;
        this.currentFct = null;
        esp = new NasmRegister(-1);
        esp.colorRegister(Nasm.REG_ESP);

        ebp = new NasmRegister(-1);
        ebp.colorRegister(Nasm.REG_EBP);
    }

    public Nasm getNasm(){return nasm;}

    public NasmOperand getLabelFromC3aInst(C3aInst inst){
        return (inst.label != null) ? inst.label.accept(this) : null;
    }

    public NasmOperand visit(C3aInstAdd inst)
    {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, ""));
        nasm.ajouteInst(new NasmAdd(null, dest, oper2, ""));
        return null;
    }

    public NasmOperand visit(C3a c3a) {
        for (C3aInst inst : c3a.listeInst) {
            inst.accept(this);
        }
        return null;
    }
    public NasmOperand visit(C3aInstCall inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        C3aFunction c3aFunction = (C3aFunction) inst.op1;
        int paramSize = c3aFunction.val.getNbArgs() * 4;
        NasmOperand function = c3aFunction.accept(this);
        nasm.ajouteInst(new NasmCall(label, function, "call function"));
        if (paramSize > 0) {
            nasm.ajouteInst(new NasmAdd(null, esp, new NasmConstant(paramSize), "deallocate params"));
        }
        if (inst.result != null) {
            NasmOperand dest = inst.result.accept(this);
            NasmRegister eax = nasm.newEaxRegister();
            nasm.ajouteInst(new NasmMov(null, dest, eax, "store return value"));
        }
        return null;
    }
    public NasmOperand visit(C3aInstFBegin inst) {
        this.currentFct = inst.val;
        // Prologue de la fonction
        nasm.ajouteInst(new NasmPush(null, this.ebp, "save ebp"));
        nasm.ajouteInst(new NasmMov(null, this.ebp, this.esp, "set ebp to esp"));
        // Calculer la taille des variables locales
        int localSize = 0;
        for (TsItemVar var : this.currentFct.table.variables.values()) {
            if (!var.isParam) { // Accès direct au champ isParam
                localSize += var.getTaille();
            }
        }
        if (localSize > 0) {
            nasm.ajouteInst(new NasmSub(null, this.esp, new NasmConstant(localSize), "allocate locals"));
        }
        return null;
    }
    public NasmOperand visit(C3aInstMult inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, "copy oper1 to dest"));
        nasm.ajouteInst(new NasmMul(null, dest, oper2, "multiply by oper2"));
        return null;
    }
    public NasmOperand visit(C3aInstDiv inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);

        // Préparer les registres
        NasmRegister eax = nasm.newEaxRegister();
        NasmRegister edx = nasm.newEdxRegister();

        // Charger le dividende dans eax
        nasm.ajouteInst(new NasmMov(label, eax, oper1, "load dividend into eax"));

        // Mettre edx à 0 (simplification pour entiers non signés)
        nasm.ajouteInst(new NasmMov(null, edx, new NasmConstant(0), "clear edx"));

        // Division (vérifiez si NasmDiv existe, sinon utilisez une classe personnalisée)
        nasm.ajouteInst(new NasmDiv(null, oper2, "divide eax by oper2"));

        // Stocker le quotient
        nasm.ajouteInst(new NasmMov(null, dest, eax, "store quotient in dest"));

        return null;
    }
    public NasmOperand visit(C3aInstFEnd inst) {
        // Récupérer le label (s'il existe)
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        nasm.ajouteInst(new NasmMov(label, this.esp, this.ebp, "restore esp"));
        nasm.ajouteInst(new NasmPop(null, this.ebp, "restore ebp"));
        nasm.ajouteInst(new NasmRet(null, "return"));
        this.currentFct = null;
        return null;
    }
    public NasmOperand visit(C3aInst inst) {
        System.err.println("Instruction non supportée : " + inst);
        return null;
    }

    public NasmOperand visit(C3aInstJumpIfLess inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand target = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, "compare oper1 and oper2"));
        nasm.ajouteInst(new NasmJl(null, target, "jump if less"));
        return null;
    }

    public NasmOperand visit(C3aInstRead inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmCall(label, new NasmLabel("readi"), "read input"));
        nasm.ajouteInst(new NasmMov(null, dest, nasm.newEaxRegister(), "store input in dest"));
        return null;
    }
    public NasmOperand visit(C3aInstSub inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, "copy oper1 to dest"));
        nasm.ajouteInst(new NasmSub(null, dest, oper2, "subtract oper2"));
        return null;
    }

    public NasmOperand visit(C3aInstAffect inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, "assign oper1 to dest"));
        return null;
    }

    public NasmOperand visit(C3aInstJumpIfEqual inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand target = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, "compare oper1 and oper2"));
        nasm.ajouteInst(new NasmJe(null, target, "jump if equal"));
        return null;
    }
    public NasmOperand visit(C3aInstJumpIfNotEqual inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand target = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, "compare oper1 and oper2"));
        nasm.ajouteInst(new NasmJne(null, target, "jump if not equal"));
        return null;
    }
    public NasmOperand visit(C3aInstJump inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand target = inst.result.accept(this);
        nasm.ajouteInst(new NasmJmp(label, target, "jump to target"));
        return null;
    }
    public NasmOperand visit(C3aInstParam inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmPush(label, oper1, "push parameter"));
        return null;
    }

    public NasmOperand visit(C3aInstReturn inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmRegister eax = nasm.newEaxRegister();
        nasm.ajouteInst(new NasmMov(label, eax, oper1, "set return value"));
        return null;
    }
    public NasmOperand visit(C3aInstWrite inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmMov(label, nasm.newEaxRegister(), oper1, "prepare value to print"));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("printi"), "print value"));
        return null;
    }
    public NasmOperand visit(C3aInstStop inst) {
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        nasm.ajouteInst(new NasmCall(label, new NasmLabel("exit"), "stop program"));
        return null;
    }

    public NasmOperand visit(C3aConstant oper) {
        return new NasmConstant(oper.val);
    }
    public NasmOperand visit(C3aBooleanConstant oper) {
        return new NasmConstant(oper.val ? 1 : 0);
    }
    public NasmOperand visit(C3aLabel oper) {
        return new NasmLabel(oper.toString());
    }

    public NasmOperand visit(C3aTemp oper) {
        return new NasmRegister(oper.num);
    }

    public NasmOperand visit(C3aVar oper) {
        TsItemVar item = oper.item;
        Ts tableGlobale = nasm.tableGlobale;

        if (item.getPortee() == tableGlobale) {
            return new NasmAddress(new NasmLabel(item.getIdentif()), NasmSize.DWORD);
        } else {
            int offset = item.getAdresse();
            if (item.isParam) {
                NasmLabel ebpLabel = new NasmLabel("ebp + " + offset);
                return new NasmAddress(ebpLabel, NasmSize.DWORD);
            } else {
                NasmLabel ebpLabel = new NasmLabel("ebp - " + offset);
                return new NasmAddress(ebpLabel, NasmSize.DWORD);
            }
        }
    }

    public NasmOperand visit(C3aFunction oper) {
        return new NasmLabel(oper.val.getIdentif());
    }

}