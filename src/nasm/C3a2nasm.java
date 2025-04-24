package nasm;
import java.util.*;
import ts.*;
import c3a.*;

/**
 * Classe C3a2nasm : Convertisseur de code intermédiaire C3A en assembleur NASM
 * 
 * Cette classe implémente le pattern Visiteur pour parcourir le code C3A
 * et générer le code assembleur NASM correspondant.
 */
public class C3a2nasm implements C3aVisitor <NasmOperand> {
    // --- Attributs ---
    private C3a c3a;                  // Code C3A d'entrée
    private Nasm nasm;                // Code NASM de sortie
    private Ts tableGlobale;          // Table des symboles globale
    private TsItemFct currentFct;     // Fonction courante en cours de traitement
    private NasmRegister esp;         // Registre ESP (pointeur de pile)
    private NasmRegister ebp;         // Registre EBP (pointeur de base)

    /**
     * Constructeur de la classe C3a2nasm
     * @param c3a Code C3A à convertir
     * @param tableGlobale Table des symboles globale
     */
    public C3a2nasm(C3a c3a, Ts tableGlobale){
        this.c3a = c3a;
        nasm = new Nasm(tableGlobale);
        nasm.setTempCounter(c3a.getTempCounter());

        this.tableGlobale = tableGlobale;
        this.currentFct = null;
        
        // Initialisation des registres esp et ebp
        esp = new NasmRegister(-1);
        esp.colorRegister(Nasm.REG_ESP);

        ebp = new NasmRegister(-1);
        ebp.colorRegister(Nasm.REG_EBP);
    }

    /**
     * Récupère le code NASM généré
     * @return Le code NASM généré
     */
    public Nasm getNasm(){
        return nasm;
    }

    // ===============================================================
    // Méthodes de visite pour les instructions C3A
    // ===============================================================

    /**
     * Méthode principale pour parcourir tout le code C3A
     */
    public NasmOperand visit(C3a c3a){
        for (C3aInst inst : c3a.listeInst){
            inst.accept(this);
        }
        return null;
    }
    
    /**
     * Traite une instruction d'addition
     * Génère: dest = op1; dest += op2;
     */
    public NasmOperand visit(C3aInstAdd inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, "Charge la première opérande"));
        nasm.ajouteInst(new NasmAdd(null, dest, oper2, "Addition"));
        return null;
    }
    
    /**
     * Traite une instruction d'appel de fonction
     * Génère l'appel à une fonction et récupère sa valeur de retour
     */
    public NasmOperand visit(C3aInstCall inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        // Sauvegarde de la fonction courante
        TsItemFct currentFct_sauv = currentFct;
        currentFct = inst.op1.val;
        inst.op1.accept(this);
        
        // Alloue de l'espace pour la valeur de retour
        nasm.ajouteInst(new NasmSub(null, esp, new NasmLabel("4"), "Réserve de l'espace pour la valeur de retour"));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel(inst.op1.val.identif), "Appel de fonction"));
        nasm.ajouteInst(new NasmPop(null, inst.result.accept(this), "Récupère la valeur de retour"));
        
        // Désallocation des arguments si nécessaire
        if(currentFct.nbArgs>0){
            String arg = ""+currentFct.table.getAdrArgCourante();
            nasm.ajouteInst(new NasmAdd(null, esp, new NasmLabel(arg), "Désallocation des arguments"));
        }
        
        // Restauration de la fonction courante
        currentFct = currentFct_sauv;
        return null;
    }
    
    /**
     * Traite le début d'une fonction
     * Génère le prologue de la fonction
     */
    public NasmOperand visit(C3aInstFBegin inst){
        // Initialisation des registres
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmRegister reg_ebx = nasm.newRegister(); reg_ebx.colorRegister(Nasm.REG_EBX);
        NasmRegister reg_ecx = nasm.newRegister(); reg_ecx.colorRegister(Nasm.REG_ECX);
        NasmRegister reg_edx = nasm.newRegister(); reg_edx.colorRegister(Nasm.REG_EDX);
        
        // Étiquette de la fonction
        NasmLabel fnct = new NasmLabel(inst.val.identif);
        String arg = ""+inst.val.table.getAdrVarCourante();
        
        // Prologue standard de fonction
        nasm.ajouteInst(new NasmPush(fnct, ebp, "Sauvegarde EBP"));
        nasm.ajouteInst(new NasmMov(null, ebp, esp, "Nouvelle base EBP"));
        
        // Sauvegarde des registres
        nasm.ajouteInst(new NasmPush(null, reg_eax, "Sauvegarde EAX"));
        nasm.ajouteInst(new NasmPush(null, reg_ebx, "Sauvegarde EBX"));
        nasm.ajouteInst(new NasmPush(null, reg_ecx, "Sauvegarde ECX"));
        nasm.ajouteInst(new NasmPush(null, reg_edx, "Sauvegarde EDX"));
        
        // Allocation mémoire pour les variables locales
        nasm.ajouteInst(new NasmSub(null, esp, new NasmLabel(arg), "Allocation variables locales"));
        
        // Met à jour la fonction courante
        currentFct = inst.val;
        return null;
    }
    
    /**
     * Méthode générique pour les instructions C3A
     */
    public NasmOperand visit(C3aInst inst){
        NasmOperand nas = inst.accept(this);
        nasm.ajouteInst(new NasmCall(inst.label.accept(this), nas, "Instruction générique"));
        return null;
    }
    
    /**
     * Traite un saut conditionnel "si inférieur"
     */
    public NasmOperand visit(C3aInstJumpIfLess inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, "Comparaison"));
        nasm.ajouteInst(new NasmJl(null, result, "Saut si inférieur"));
        return null;
    }
    
    /**
     * Traite une instruction de multiplication
     * Génère: dest = op1; dest *= op2;
     */
    public NasmOperand visit(C3aInstMult inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, "Charge la première opérande"));
        nasm.ajouteInst(new NasmMul(null, dest, oper2, "Multiplication"));
        return null;
    }
    
    /**
     * Traite une instruction de lecture
     * Utilise les fonctions readline et atoi
     */
    public NasmOperand visit(C3aInstRead inst){
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmOperand label = inst.label.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, reg_eax, new NasmLabel("sinput"), "Adresse de sinput"));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("readline"), "Lecture de la ligne"));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("atoi"), "Conversion en entier"));
        nasm.ajouteInst(new NasmMov(null, result, reg_eax, "Stockage du résultat"));
        return null;
    }
    
    /**
     * Traite une instruction de soustraction
     * Génère: dest = op1; dest -= op2;
     */
    public NasmOperand visit(C3aInstSub inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        nasm.ajouteInst(new NasmMov(label, dest, oper1, "Charge la première opérande"));
        nasm.ajouteInst(new NasmSub(null, dest, oper2, "Soustraction"));
        return null;
    }
    
    /**
     * Traite une instruction d'affectation
     * Prend en compte les cas spéciaux comme les mouvements mémoire-à-mémoire
     */
    public NasmOperand visit(C3aInstAffect inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);      // Opérande source
        NasmOperand oper2 = inst.result.accept(this);   // Opérande destination

        // Vérification des mouvements mémoire-à-mémoire
        if (oper1 instanceof NasmAddress && oper2 instanceof NasmAddress) {
            // Déplacement direct mémoire-à-mémoire illégal. Introduction d'un registre temporaire.
            // Nous avons besoin d'un registre qui ne fait pas partie du calcul d'adresse de oper1 ou oper2
            // L'utilisation d'un nouveau registre temporaire est l'approche la plus sûre.
            NasmRegister tempReg = nasm.newRegister(); // Allocation d'un nouveau registre temporaire

            // Génère: MOV tempReg, oper1 (Charge la source dans le registre)
            nasm.ajouteInst(new NasmMov(label, tempReg, oper1, "Charge la source dans un registre temporaire"));

            // Génère: MOV oper2, tempReg (Stocke le registre dans la destination)
            nasm.ajouteInst(new NasmMov(null, oper2, tempReg, "Stocke le registre temporaire dans la destination"));
        } else {
            // Au moins un opérande est un registre ou une constante, ou c'est reg-à-mém / mém-à-reg.
            // Le MOV direct est autorisé dans ces cas.
            nasm.ajouteInst(new NasmMov(label, oper2, oper1, "Affectation directe"));
        }
        return null;
    }
    
    /**
     * Traite une instruction de division
     * Utilise les registres EAX et EDX pour la division x86
     */
    public NasmOperand visit(C3aInstDiv inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand dest = inst.result.accept(this);
        
        NasmRegister result = nasm.newRegister();
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmRegister reg_edx = nasm.newRegister(); reg_edx.colorRegister(Nasm.REG_EDX);
        
        // Préparation pour la division x86 (edx:eax / diviseur)
        nasm.ajouteInst(new NasmMov(label, reg_edx, new NasmConstant(0), "Met EDX à zéro"));
        nasm.ajouteInst(new NasmMov(null, reg_eax, oper1, "Charge le dividende dans EAX"));
        nasm.ajouteInst(new NasmMov(null, result, oper2, "Charge le diviseur"));
        nasm.ajouteInst(new NasmDiv(null, result, "Division"));
        nasm.ajouteInst(new NasmMov(null, reg_edx, reg_edx, "Utilise EDX (reste)"));
        nasm.ajouteInst(new NasmMov(null, dest, reg_eax, "Stocke le quotient"));
        return null;
    }

    /**
     * Traite la fin d'une fonction
     * Génère l'épilogue de la fonction
     */
    public NasmOperand visit(C3aInstFEnd inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        
        // Initialisation des registres
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmRegister reg_ebx = nasm.newRegister(); reg_ebx.colorRegister(Nasm.REG_EBX);
        NasmRegister reg_ecx = nasm.newRegister(); reg_ecx.colorRegister(Nasm.REG_ECX);
        NasmRegister reg_edx = nasm.newRegister(); reg_edx.colorRegister(Nasm.REG_EDX);
        
        // Épilogue de la fonction
        nasm.ajouteInst(new NasmAdd(label, esp, new NasmLabel(currentFct.table.getAdrVarCourante()+""), "Désallocation des variables locales"));
        
        // Restauration des registres
        nasm.ajouteInst(new NasmPop(null, reg_edx, "Restaure EDX"));
        nasm.ajouteInst(new NasmPop(null, reg_ecx, "Restaure ECX"));
        nasm.ajouteInst(new NasmPop(null, reg_ebx, "Restaure EBX"));
        nasm.ajouteInst(new NasmPop(null, reg_eax, "Restaure EAX"));
        nasm.ajouteInst(new NasmPop(null, ebp, "Restaure EBP"));
        nasm.ajouteInst(new NasmRet(null, "Retour de la fonction"));
        return null;
    }
    
    /**
     * Traite un saut conditionnel "si égal"
     */
    public NasmOperand visit(C3aInstJumpIfEqual inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper1, oper2, "Comparaison d'égalité"));
        nasm.ajouteInst(new NasmJe(null, result, "Saut si égal"));
        return null;
    }
    
    /**
     * Traite un saut conditionnel "si non égal"
     */
    public NasmOperand visit(C3aInstJumpIfNotEqual inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        NasmOperand oper2 = inst.op2.accept(this);
        NasmOperand result = inst.result.accept(this);
        nasm.ajouteInst(new NasmCmp(label, oper2, oper1, "Comparaison de non-égalité"));
        nasm.ajouteInst(new NasmJne(null, result, "Saut si non égal"));
        return null;
    }
    
    /**
     * Traite un saut inconditionnel
     */
    public NasmOperand visit(C3aInstJump inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand addr = inst.result.accept(this);
        nasm.ajouteInst(new NasmJmp(label, addr, "Saut inconditionnel"));
        return null;
    }
    
    /**
     * Traite un paramètre de fonction
     * Empile le paramètre
     */
    public NasmOperand visit(C3aInstParam inst){
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmPush(label, oper1, "Empile le paramètre"));
        return null;
    }
    
    /**
     * Traite une instruction de retour
     * Stocke la valeur de retour à l'adresse [ebp+8]
     */
    public NasmOperand visit(C3aInstReturn inst){
        NasmExp retour = new NasmExpPlus(ebp, new NasmConstant(8));
        NasmAddress addrRetour = new NasmAddress(retour, NasmSize.DWORD);
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmMov(label, addrRetour, oper1, "Stocke la valeur de retour"));
        return null;
    }
    
    /**
     * Traite une instruction d'écriture/affichage
     * Utilise la fonction iprintLF
     */
    public NasmOperand visit(C3aInstWrite inst){
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        NasmOperand label = (inst.label != null) ? inst.label.accept(this) : null;
        NasmOperand oper1 = inst.op1.accept(this);
        nasm.ajouteInst(new NasmMov(label, reg_eax, oper1, "Charge la valeur à afficher"));
        nasm.ajouteInst(new NasmCall(null, new NasmLabel("iprintLF"), "Affiche la valeur"));
        return null;
    }
    
    /**
     * Traite une instruction d'arrêt du programme
     * Génère un appel système (int 0x80) pour terminer
     */
    public NasmOperand visit(C3aInstStop inst){
        NasmRegister reg_ebx = nasm.newRegister(); reg_ebx.colorRegister(Nasm.REG_EBX);
        NasmRegister reg_eax = nasm.newRegister(); reg_eax.colorRegister(Nasm.REG_EAX);
        nasm.ajouteInst(new NasmMov(null, reg_ebx, new NasmLabel("0"), "Code de retour 0"));
        nasm.ajouteInst(new NasmMov(null, reg_eax, new NasmLabel("1"), "Appel système exit"));
        nasm.ajouteInst(new NasmInt(null, "Interruption"));
        return null;
    }

    // ===============================================================
    // Méthodes de visite pour les opérandes C3A
    // ===============================================================

    /**
     * Traite une constante entière
     */
    public NasmOperand visit(C3aConstant oper){
        NasmOperand val = new NasmConstant(oper.val);
        return val;
    }
    
    /**
     * Traite une constante booléenne
     * Convertit true->0, false->1 comme convention
     */
    public NasmOperand visit(C3aBooleanConstant oper){
        NasmOperand val = (oper.val) ? new NasmConstant(0) : new NasmConstant(1);
        return val;
    }

    /**
     * Traite une étiquette C3A
     * Convertit en étiquette NASM avec préfixe 'l'
     */
    public NasmOperand visit(C3aLabel oper){
        return new NasmLabel("l"+oper.number);
    }

    /**
     * Traite une variable temporaire C3A
     * Convertit en registre NASM
     */
    public NasmOperand visit(C3aTemp oper){
        return new NasmRegister(oper.num);
    }
    
    /**
     * Traite une variable C3A
     * Convertit en adresse mémoire NASM appropriée selon le contexte
     */
    public NasmOperand visit(C3aVar oper){
        NasmOperand oper1 = null;

        if(currentFct != null && currentFct.table.getVar(oper.item.identif) != null){
            if(currentFct.table.getVar(oper.item.identif).isParam){
                // Paramètre de fonction
                NasmConstant saut = new NasmConstant(8+4* currentFct.nbArgs - oper.item.adresse);
                NasmExp exp = new NasmExpPlus(ebp, saut);
                oper1 = new NasmAddress(exp, NasmSize.DWORD);
            }else {
                // Variable locale
                NasmExp a = new NasmExpMinus(ebp, new NasmConstant(oper.item.adresse+4));
                oper1 = new NasmAddress(a, NasmSize.DWORD);
            }
        }else if (tableGlobale.getVar(oper.item.identif).taille==1){
            // Variable globale simple
            oper1 = new NasmAddress(new NasmLabel(oper.item.identif), NasmSize.DWORD);
        }else {
            // Tableau global avec accès indexé
            NasmLabel label = new NasmLabel(oper.item.identif);
            NasmOperand op = oper.index.accept(this);
            NasmRegister result = nasm.newRegister();
            nasm.ajouteInst(new NasmMov(null, result, op, "Charge l'index"));
            nasm.ajouteInst(new NasmMul(null, result, new NasmConstant(4), "Multiplie par 4 (taille d'un entier)"));
            NasmExp exp = new NasmExpPlus(label, result);
            oper1 = new NasmAddress(exp, NasmSize.DWORD);
        }
        return oper1;
    }
    
    /**
     * Traite une fonction C3A
     * Met à jour la fonction courante
     */
    public NasmOperand visit(C3aFunction oper){
        currentFct = oper.getValue();
        return null;
    }
}

