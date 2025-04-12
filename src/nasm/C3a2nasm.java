package nasm;
import java.util.*;
import ts.*;
import c3a.*;

import javax.print.attribute.standard.MediaSize;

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


    public NasmOperand visit(C3a c3a){
        for (C3aInst inst : c3a.listeInst){
            inst.accept(this);
        }
        return null;
    }
    public NasmOperand visit(C3aInstAdd inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, ""));
        nasm.ajouteInst(new NasmAdd(null, dest, oper2, ""));
        return null;
    }
    public NasmOperand visit(C3aInstCall inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        TsItemFct currentFct_sauv = currentFct;
        currentFct = inst.op1.val;
        inst.op1.accept(this);
        nasm.ajouteInst(new NasmSub(null, esp, new NasmLabel("4"), ""));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel(inst.op1.val.identif), ""));
        nasm.ajouteInst(new NasmPop(null, inst.result.accept(this), ""));
        if(currentFct.nbArgs>0){
            String arg = ""+currentFct.table.getAdrArgCourante();
            nasm.ajouteInst(new NasmAdd(null, esp, new NasmLabel(arg), "désallocation des arguments"));
        }
        currentFct = currentFct_sauv;
        return null;
    }
    public NasmOperand visit(C3aInstFBegin inst){
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmRegister reg_ebx = nasm.newRegister(); reg_ebx.colorRegister(Nasm.REG_EBX);
        NasmRegister reg_ecx = nasm.newRegister(); reg_ecx.colorRegister(Nasm.REG_ECX);
        NasmRegister reg_edx = nasm.newRegister(); reg_edx.colorRegister(Nasm.REG_EDX);
        NasmLabel fnct = new NasmLabel(inst.val.identif);
        String arg = ""+inst.val.table.getAdrVarCourante();
        nasm.ajouteInst(new NasmPush(fnct, ebp, ""));
        nasm.ajouteInst(new NasmMov(null, ebp, esp, ""));
        nasm.ajouteInst(new NasmPush(null, reg_eax, ""));
        nasm.ajouteInst(new NasmPush(null, reg_ebx, ""));
        nasm.ajouteInst(new NasmPush(null, reg_ecx, ""));
        nasm.ajouteInst(new NasmPush(null, reg_edx, ""));
        nasm.ajouteInst(new NasmSub(null, esp, new NasmLabel(arg), ""));
        currentFct = inst.val;
        return null;
    }
    public NasmOperand visit(C3aInst inst){
        NasmOperand nas = inst.accept(this);
        nasm.ajouteInst(new NasmCall(inst.label.accept(this), nas, ""));
        return null;
    }
    public NasmOperand visit(C3aInstJumpIfLess inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, ""));
        nasm.ajouteInst(new NasmJl(null, result, ""));
        return null;
    }
    public NasmOperand visit(C3aInstMult inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, ""));
        nasm.ajouteInst(new NasmMul(null, dest, oper2, ""));
        return null;
    }
    public NasmOperand visit(C3aInstRead inst){
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmOperand label = inst.label.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, reg_eax, new NasmLabel("sinput"), ""));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("readline"), ""));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("atoi"), ""));
        nasm.ajouteInst(new NasmMov(null, result, reg_eax, ""));
        return null;
    }
    public NasmOperand visit(C3aInstSub inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, ""));
        nasm.ajouteInst(new NasmSub(null, dest, oper2, ""));
        return null;
    }
    public NasmOperand visit(C3aInstAffect inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);      // Source operand
        NasmOperand oper2 = inst.result.accept(this);   // Destination operand

        // Check for memory-to-memory move
        if (oper1 instanceof NasmAddress && oper2 instanceof NasmAddress) {
            // Illegal direct memory-to-memory move. Introduce a temporary register.
            // We need a register that is not part of oper1 or oper2's address calculation
            // Using a new temporary register is the safest approach.
            NasmRegister tempReg = nasm.newRegister(); // Allocate a new temporary register

            // Generate: MOV tempReg, oper1 (Load source memory into register)
            nasm.ajouteInst(new NasmMov(label, tempReg, oper1, "Load source into temp reg"));

            // Generate: MOV oper2, tempReg (Store register into destination memory)
            nasm.ajouteInst(new NasmMov(null, oper2, tempReg, "Store temp reg into dest"));
        } else {
            // At least one operand is a register or constant, or it's reg-to-mem / mem-to-reg.
            // Direct MOV is allowed in these cases.
            nasm.ajouteInst(new NasmMov(label, oper2, oper1, "")); // Original instruction
        }
        return null;
    }
    public NasmOperand visit(C3aInstDiv inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        NasmRegister result = nasm.newRegister();
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmRegister reg_edx = nasm.newRegister(); reg_edx.colorRegister(Nasm.REG_EDX);
        nasm.ajouteInst(new NasmMov(label, reg_edx, new NasmConstant(0), ""));
        nasm.ajouteInst(new NasmMov(null, reg_eax, oper1, ""));
        nasm.ajouteInst(new NasmMov(null, result, oper2, ""));
        nasm.ajouteInst(new NasmDiv(null, result, ""));
        nasm.ajouteInst(new NasmMov(null, reg_edx, reg_edx, ""));
        nasm.ajouteInst(new NasmMov(null, dest, reg_eax, ""));
        return null;
    }

    public NasmOperand visit(C3aInstFEnd inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmRegister reg_ebx = nasm.newRegister(); reg_ebx.colorRegister(Nasm.REG_EBX);
        NasmRegister reg_ecx = nasm.newRegister(); reg_ecx.colorRegister(Nasm.REG_ECX);
        NasmRegister reg_edx = nasm.newRegister(); reg_edx.colorRegister(Nasm.REG_EDX);
        nasm.ajouteInst(new NasmAdd(label, esp, new NasmLabel(currentFct.table.getAdrVarCourante()+""), ""));
        nasm.ajouteInst(new NasmPop(null, reg_edx, ""));
        nasm.ajouteInst(new NasmPop(null, reg_ecx, ""));
        nasm.ajouteInst(new NasmPop(null, reg_ebx, ""));
        nasm.ajouteInst(new NasmPop(null, reg_eax, ""));
        nasm.ajouteInst(new NasmPop(null, ebp, ""));
        nasm.ajouteInst(new NasmRet(null, ""));
        return null;
    }
    public NasmOperand visit(C3aInstJumpIfEqual inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, ""));
        nasm.ajouteInst(new NasmJe(null, result, ""));
        return null;
    }
    public NasmOperand visit(C3aInstJumpIfNotEqual inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper2, oper1, ""));
        nasm.ajouteInst(new NasmJne(null, result, ""));
        return null;
    }
    public NasmOperand visit(C3aInstJump inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand addr = inst.result.accept(this);
        nasm.ajouteInst(new NasmJmp(label, addr, ""));
        return null;
    }
    public NasmOperand visit(C3aInstParam inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmPush(label, oper1, ""));
        return null;
    }
    public NasmOperand visit(C3aInstReturn inst){
        NasmExp retour = new NasmExpPlus(ebp, new NasmConstant(8));
        NasmAddress addrRetour = new NasmAddress(retour, NasmSize.DWORD);
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmMov(label, addrRetour, oper1, ""));
        return null;
    }
    public NasmOperand visit(C3aInstWrite inst){
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmMov(label, reg_eax, oper1, ""));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("iprintLF"), ""));
        return null;
    }
    public NasmOperand visit(C3aInstStop inst){
        NasmRegister reg_ebx = nasm.newRegister(); reg_ebx.colorRegister(Nasm.REG_EBX);
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        nasm.ajouteInst(new NasmMov(null, reg_ebx, new NasmLabel("0"), ""));
        nasm.ajouteInst(new NasmMov(null, reg_eax, new NasmLabel("1"), ""));
        nasm.ajouteInst(new NasmInt(null, ""));
        return null;
    }

    public NasmOperand visit(C3aConstant oper){
        NasmOperand val = new NasmConstant(oper.val);
        return val;
    }
    public NasmOperand visit(C3aBooleanConstant oper){
        NasmOperand val = (oper.val) ? new NasmConstant(0) : new NasmConstant(1);
        return val;
    }
    public NasmOperand visit(C3aLabel oper){
        return new NasmLabel("l"+oper.number);
    }
    public NasmOperand visit(C3aTemp oper){
        return new NasmRegister(oper.num);
    }
    public NasmOperand visit(C3aVar oper){
        NasmOperand oper1 = null;

        if(currentFct != null && currentFct.table.getVar(oper.item.identif) != null){
            if(currentFct.table.getVar(oper.item.identif).isParam){
                NasmConstant saut = new NasmConstant(8+4* currentFct.nbArgs - oper.item.adresse);
                NasmExp exp = new NasmExpPlus(ebp, saut);
                oper1 = new NasmAddress(exp, NasmSize.DWORD);
            }else {
                NasmExp a = new NasmExpMinus(ebp, new NasmConstant(oper.item.adresse+4));
                oper1 = new NasmAddress(a, NasmSize.DWORD);
            }
        }else if (tableGlobale.getVar(oper.item.identif).taille==1){
            oper1 = new NasmAddress(new NasmLabel(oper.item.identif), NasmSize.DWORD);
        }else {
            NasmLabel label = new NasmLabel(oper.item.identif);
            NasmOperand op = oper.index.accept(this);
            NasmRegister result = nasm.newRegister();
            nasm.ajouteInst(new NasmMov(null, result, op, ""));
            nasm.ajouteInst(new NasmMul(null, result, new NasmConstant(4), ""));
            NasmExp exp = new NasmExpPlus(label, result);
            oper1 = new NasmAddress(exp, NasmSize.DWORD);
        }
        return oper1;
    }
    public NasmOperand visit(C3aFunction oper){
        currentFct = oper.getValue();
        return null;
    }

}

