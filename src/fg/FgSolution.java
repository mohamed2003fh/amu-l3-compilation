package fg;
import util.graph.*;
import nasm.*;
import util.intset.*;
import java.io.*;
import java.util.*;

/**
 * Classe FgSolution - Analyse de Flot de Données
 * 
 * Cette classe implémente la résolution des équations induites par le graphe d'analyse
 * pour calculer les ensembles de registres virtuels qui sont vivants sur chaque
 * arc du graphe d'analyse.
 * 
 * Le problème est résolu de façon itérative en calculant pour chaque instruction:
 * - use: registres utilisés par l'instruction
 * - def: registres définis par l'instruction
 * - in: registres vivants à l'entrée de l'instruction
 * - out: registres vivants à la sortie de l'instruction
 */
public class FgSolution{
	int iterNum = 0;           // Compteur d'itérations pour la résolution
	public Nasm nasm;          // Code NASM à analyser
	Fg fg;                     // Graphe de flot de contrôle
	public Map< NasmInst, IntSet> use;  // Registres utilisés par chaque instruction
	public Map< NasmInst, IntSet> def;  // Registres définis par chaque instruction
	public Map< NasmInst, IntSet> in;   // Registres vivants à l'entrée de chaque instruction
	public Map< NasmInst, IntSet> out;  // Registres vivants à la sortie de chaque instruction
	private int setSize;       // Taille des ensembles IntSet (basée sur le nombre de registres temporaires)

	/**
	 * Constructeur
	 * @param nasm Code NASM à analyser
	 * @param fg Graphe de flot de contrôle
	 */
	public FgSolution(Nasm nasm, Fg fg){
		this.nasm = nasm;
		this.fg = fg;
		// Détermination de la taille des ensembles IntSet basée sur le compteur de temporaires NASM
		this.setSize = nasm.getTempCounter();

		this.use = new HashMap< NasmInst, IntSet>();
		this.def = new HashMap< NasmInst, IntSet>();
		this.in =  new HashMap< NasmInst, IntSet>();
		this.out = new HashMap< NasmInst, IntSet>();

		initializeUseDef(); // Initialisation des ensembles use et def
		solve();           // Résolution des équations pour calculer in et out
	}

	/**
	 * Initialise les ensembles use et def pour chaque instruction NASM.
	 * Pour chaque instruction, on détermine:
	 * - Les registres qu'elle utilise (lecture)
	 * - Les registres qu'elle définit (écriture)
	 */
	private void initializeUseDef() {
		for (Object item : nasm.sectionText) {
			if (!(item instanceof NasmInst)) continue; // Ignorer les non-instructions

			NasmInst inst = (NasmInst) item;
			// Utiliser la taille déterminée pour les IntSets
			IntSet useSet = new IntSet(this.setSize);
			IntSet defSet = new IntSet(this.setSize);

			// Vérifier l'opérande destination
			if (inst.destination != null && inst.destination instanceof NasmRegister) {
				NasmRegister destReg = (NasmRegister) inst.destination;
				if (destReg.isGeneralRegister()) {
					// S'assurer que la valeur du registre est dans les limites avant de l'ajouter
					if (destReg.val < this.setSize) {
						if (inst.destDef) {
							defSet.add(destReg.val); // Le registre est défini (écrit)
						}
						if (inst.destUse) {
							useSet.add(destReg.val); // Le registre est utilisé (lu)
						}
					} else {
						System.err.println("Attention: Indice de registre " + destReg.val + 
							" hors limites (taille=" + this.setSize + ") dans la destination de: " + inst);
					}
				}
			}

			// Vérifier l'opérande source
			if (inst.source != null && inst.source instanceof NasmRegister) {
				NasmRegister srcReg = (NasmRegister) inst.source;
				if (srcReg.isGeneralRegister()) {
					// S'assurer que la valeur du registre est dans les limites avant de l'ajouter
					if (srcReg.val < this.setSize) {
						if (inst.srcDef) { // Rare pour la source, mais vérifier les flags
							defSet.add(srcReg.val);
						}
						if (inst.srcUse) {
							useSet.add(srcReg.val);
						}
					} else {
						System.err.println("Attention: Indice de registre " + srcReg.val + 
							" hors limites (taille=" + this.setSize + ") dans la source de: " + inst);
					}
				}
			}

			// Vérifier l'opérande adresse pour les utilisations de registres dans NasmExp
			if (inst.address != null && inst.address instanceof NasmAddress) {
				NasmAddress addr = (NasmAddress) inst.address;
				if (addr.val instanceof NasmExp) { // Vérifier si la valeur est un NasmExp
					NasmExp addrExp = (NasmExp) addr.val;
					ArrayList<NasmRegister> regsInAddr = addrExp.getRegisters();
					for (NasmRegister reg : regsInAddr) {
						if (reg.isGeneralRegister()) {
							// S'assurer que la valeur du registre est dans les limites avant de l'ajouter
							if (reg.val < this.setSize) {
								useSet.add(reg.val); // Les registres dans une adresse sont toujours 'use'
							} else {
								System.err.println("Attention: Indice de registre " + reg.val + 
									" hors limites (taille=" + this.setSize + ") dans l'opérande adresse de: " + inst);
							}
						}
					}
				}
			}

			// Vérifier également l'opérande source si c'est un NasmAddress (ex. push [eax+r1])
			if (inst.source != null && inst.source instanceof NasmAddress) {
				NasmAddress addr = (NasmAddress) inst.source;
				if (addr.val instanceof NasmExp) { // Vérifier si la valeur est un NasmExp
					NasmExp addrExp = (NasmExp) addr.val;
					ArrayList<NasmRegister> regsInAddr = addrExp.getRegisters();
					for (NasmRegister reg : regsInAddr) {
						if (reg.isGeneralRegister()) {
							// S'assurer que la valeur du registre est dans les limites avant de l'ajouter
							if (reg.val < this.setSize) {
								useSet.add(reg.val); // Les registres dans une adresse sont toujours 'use'
							} else {
								System.err.println("Attention: Indice de registre " + reg.val + 
									" hors limites (taille=" + this.setSize + ") dans l'opérande adresse source de: " + inst);
							}
						}
					}
				}
			}

			use.put(inst, useSet);
			def.put(inst, defSet);
		}
	}

	/**
	 * Résout de manière itérative les équations de flot de données pour calculer les ensembles IN et OUT.
	 * 
	 * L'algorithme utilise les équations:
	 * - IN[n] = USE[n] ∪ (OUT[n] - DEF[n])
	 * - OUT[n] = ∪ IN[s] pour tous les successeurs s de n
	 * 
	 * L'algorithme s'arrête lorsqu'un point fixe est atteint (plus de changement dans les ensembles).
	 */
	private void solve() {
		// Initialiser les ensembles IN et OUT pour tous les nœuds d'instruction du graphe
		for(Node n : fg.node2Inst.keySet()){
			NasmInst inst = fg.node2Inst.get(n);
			// Utiliser la taille déterminée
			in.put(inst, new IntSet(this.setSize));
			out.put(inst, new IntSet(this.setSize));
		}

		boolean changed;
		do {
			changed = false;
			iterNum++;

			// Itérer sur les nœuds du graphe
			for(Node n : fg.node2Inst.keySet()){
				NasmInst currentInst = fg.node2Inst.get(n);

				// Obtenir les ensembles actuels (garantis d'exister depuis l'initialisation)
				IntSet currentIn = in.get(currentInst);
				IntSet currentOut = out.get(currentInst);
				IntSet useSet = use.get(currentInst);
				IntSet defSet = def.get(currentInst);

				// Stocker les anciens ensembles pour comparaison en utilisant la méthode de copie correcte
				IntSet oldIn = currentIn.copy();
				IntSet oldOut = currentOut.copy();

				// Calculer le nouvel OUT(n) = Union de IN(s) pour tous les successeurs s
				// Utiliser la taille déterminée
				IntSet newOut = new IntSet(this.setSize);
				for (NodeList succNodes = n.succ(); succNodes != null; succNodes = succNodes.tail) {
					Node succNode = succNodes.head;
					if (succNode != null) {
						NasmInst succInst = fg.node2Inst.get(succNode);
						if (succInst != null && in.containsKey(succInst)) {
							// Utiliser la méthode union correcte (modifie newOut en place)
							newOut.union(in.get(succInst));
						}
					}
				}
				out.put(currentInst, newOut); // newOut contient maintenant l'union

				// Calculer le nouvel IN(n) = use(n) U (OUT(n) - def(n))
				// Utiliser copy() et la méthode minus() correcte
				IntSet tempOutMinusDef = newOut.copy().minus(defSet);
				// Utiliser copy() et la méthode union() correcte
				IntSet newIn = useSet.copy().union(tempOutMinusDef);
				in.put(currentInst, newIn);

				// Vérifier si IN ou OUT a changé en utilisant la méthode equal() correcte
				if (!newIn.equal(oldIn) || !newOut.equal(oldOut)) {
					changed = true;
				}
			}
		} while (changed);
	}

	/**
	 * Affiche les résultats de l'analyse de flot de données dans un fichier ou sur la sortie standard.
	 * Pour chaque instruction, affiche les ensembles use, def, in et out.
	 * 
	 * @param baseFileName Nom de base du fichier de sortie (null pour la sortie standard)
	 */
	public void affiche(String baseFileName){
		String fileName;
		PrintStream out = System.out;

		if (baseFileName != null){
			try {
				fileName = baseFileName + ".fgs";
				out = new PrintStream(fileName);
			} catch (IOException e) {
				System.err.println("Erreur d'ouverture du fichier " + baseFileName + ".fgs : " + e.getMessage());
				return; // Arrêter si le fichier ne peut pas être ouvert
			}
		}

		out.println("iter num = " + iterNum);
		// Itérer en utilisant les clés de node2Inst (nœuds) pour un ordre cohérent avec solve()
		for(Node n : fg.node2Inst.keySet()){
			NasmInst nasmInst = fg.node2Inst.get(n);
			if (nasmInst != null) { // Vérifier si l'instruction existe pour le nœud
				// S'assurer que les maps contiennent la clé avant d'y accéder
				IntSet useVal = this.use.get(nasmInst);
				IntSet defVal = this.def.get(nasmInst);
				IntSet inVal = this.in.get(nasmInst);
				IntSet outVal = this.out.get(nasmInst);
				out.println("use = "+ useVal + "	 def = "+ defVal + "		in = " + inVal + "	 	out = " + outVal + "	 	" + n + " " + nasmInst);
			}
		}

		// Fermer le flux s'il ne s'agit pas de System.out
		if (out != System.out) {
			out.close();
		}
	}
}
