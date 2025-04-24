package ig;
import util.graph.*;
import nasm.*;
import fg.FgSolution;
import util.intset.*;
import java.util.*;
import java.io.PrintStream;
import java.io.IOException;

/**
 * Classe Ig : Graphe d'interférence pour l'allocation de registres
 * 
 * Cette classe construit et manipule le graphe d'interférence utilisé pour 
 * l'allocation de registres par coloration de graphe. Un graphe d'interférence 
 * représente les conflits entre variables temporaires qui ne peuvent pas être 
 * stockées dans le même registre physique.
 * 
 * @author Équipe de compilation
 * @version 1.0
 */
public class Ig {
	/** Le graphe d'interférence */
	public Graph graph; 
	
	/** Solution de l'analyse de vivacité (ensembles in/out) */
	public FgSolution fgs; 
	
	/** Nombre de registres virtuels (nœuds dans le graphe) */
	public int regNb; 
	
	/** Le code NASM contenant les instructions */
	public Nasm nasm; 
	
	/** Correspondance entre numéro de registre virtuel et nœud du graphe */
	public Node int2Node[]; 
	
	/** Correspondance entre numéro de registre virtuel et LISTE de tous les objets NasmRegister avec ce numéro */
	private Map<Integer, List<NasmRegister>> int2Regs;
	
	/** Constante définissant l'absence de couleur, reflétant ColorGraph */
	static final int NOCOLOR = -1;

	/**
	 * Constructeur de la classe Ig
	 * 
	 * @param fgs Solution de l'analyse de vivacité à utiliser
	 */
	public Ig(FgSolution fgs){
		this.fgs = fgs;
		this.graph = new Graph();
		this.nasm = fgs.nasm;
		this.regNb = this.nasm.getTempCounter();
		this.int2Node = new Node[regNb];
		this.int2Regs = new HashMap<>();
		populateInt2RegsMap();
		this.build(); // Appel à la construction du graphe
	}

	/**
	 * Méthode auxiliaire pour trouver et cartographier tous les objets NasmRegister.
	 * Parcourt les instructions NASM et collecte tous les registres virtuels utilisés.
	 */
	private void populateInt2RegsMap(){
		for (int i = 0; i < regNb; i++) {
			int2Regs.put(i, new ArrayList<NasmRegister>());
		}
		for(Object item : nasm.sectionText) {
			if (!(item instanceof NasmInst)) continue;
			NasmInst inst = (NasmInst) item;
			checkAndMapRegister(inst.destination);
			checkAndMapRegister(inst.source);
			if(inst.address instanceof NasmAddress){
				NasmAddress addr = (NasmAddress) inst.address;
				if(addr.val instanceof NasmExp){
					ArrayList<NasmRegister> regs = ((NasmExp)addr.val).getRegisters();
					for(NasmRegister reg : regs) checkAndMapRegister(reg);
				}
			}
			if(inst.source instanceof NasmAddress){
				NasmAddress addr = (NasmAddress) inst.source;
				if(addr.val instanceof NasmExp){
					ArrayList<NasmRegister> regs = ((NasmExp)addr.val).getRegisters();
					for(NasmRegister reg : regs) checkAndMapRegister(reg);
				}
			}
		}
	}

	/**
	 * Ajoute une instance de NasmRegister à la liste correspondant à son numéro virtuel
	 * 
	 * @param op Opérande à vérifier et éventuellement ajouter
	 */
	private void checkAndMapRegister(NasmOperand op) {
		if (op instanceof NasmRegister) {
			NasmRegister reg = (NasmRegister) op;
			if (reg.val >= 0 && reg.val < regNb) {
				List<NasmRegister> regList = int2Regs.get(reg.val);
				if (regList != null) {
					if (!regList.contains(reg)) {
						regList.add(reg);
					}
				}
			}
		}
	}

	/**
	 * Construit le graphe d'interférence basé sur l'Algorithme 1 du TP08.
	 * Ajoute des arêtes entre deux registres distincts r, r' s'ils apparaissent 
	 * ensemble dans un ensemble in(s) ou un ensemble out(s).
	 */
	public void build(){
		// Étape 1 : Créer les nœuds
		for (int i = 0; i < regNb; i++) {
			if(int2Regs.containsKey(i) && !int2Regs.get(i).isEmpty()) {
				int2Node[i] = graph.newNode();
			} else {
				int2Node[i] = null;
			}
		}

		 // Étape 2 : Ajouter les arêtes d'interférence basées sur l'Algorithme 1
		for (Object item : nasm.sectionText) {
			if (!(item instanceof NasmInst)) continue;
			NasmInst inst = (NasmInst) item;

			IntSet inSet = fgs.in.get(inst);
			IntSet outSet = fgs.out.get(inst);

			// Ajouter des arêtes basées sur l'ensemble IN
			if (inSet != null) {
				for (int r1 = 0; r1 < regNb; r1++) {
					if (inSet.isMember(r1) && int2Node[r1] != null) {
						for (int r2 = r1 + 1; r2 < regNb; r2++) {
							if (inSet.isMember(r2) && int2Node[r2] != null) {
								graph.addNOEdge(int2Node[r1], int2Node[r2]);
							}
						}
					}
				}
			}

			// Ajouter des arêtes basées sur l'ensemble OUT
			if (outSet != null) {
				for (int r1 = 0; r1 < regNb; r1++) {
					if (outSet.isMember(r1) && int2Node[r1] != null) {
						for (int r2 = r1 + 1; r2 < regNb; r2++) {
							if (outSet.isMember(r2) && int2Node[r2] != null) {
								graph.addNOEdge(int2Node[r1], int2Node[r2]);
							}
						}
					}
				}
			}
		}
	}

	/**
	 * Récupère un tableau des registres virtuels précolorés
	 * 
	 * @return Un tableau d'entiers où l'indice est le numéro de registre virtuel
	 *         et la valeur est l'indice de couleur (-1 si non précoloré)
	 */
	public int[] getPrecoloredTemporaries(){
		int[] preColored = new int[regNb];
		Arrays.fill(preColored, NOCOLOR); // Utilisation de la constante locale

		for(int i=0; i<regNb; i++){
			List<NasmRegister> regList = int2Regs.get(i);
			if(regList != null && !regList.isEmpty()){
				NasmRegister reg = regList.get(0);
				if(reg.color != Nasm.REG_UNK){ // Vérifier si précoloré
					int colorIndex = -1;
					if(reg.color == Nasm.REG_EAX) colorIndex = 0;
					else if(reg.color == Nasm.REG_EBX) colorIndex = 1;
					else if(reg.color == Nasm.REG_ECX) colorIndex = 2;
					else if(reg.color == Nasm.REG_EDX) colorIndex = 3;

					if (colorIndex != -1) {
						preColored[i] = colorIndex;
					}
				}
			}
		}
		return preColored;
	}

	/**
	 * Affiche le graphe d'interférence, soit sur la sortie standard,
	 * soit dans un fichier si un nom de base est fourni.
	 * 
	 * @param baseFileName Nom de base du fichier de sortie (null pour sortie standard)
	 */
	public void affiche(String baseFileName){
		String fileName;
		PrintStream out = System.out;

		if (baseFileName != null){
			try {
				fileName = baseFileName + ".ig";
				out = new PrintStream(fileName);
			} catch (IOException e) {
				System.err.println("Erreur lors de l'ouverture du fichier " + baseFileName + ".ig: " + e.getMessage());
				return;
			}
		}

		out.println("Graphe d'Interférence (regNb=" + regNb + "):");
		try {
			for (int i = 0; i < regNb; i++) {
				Node node = int2Node[i];
				if(node == null){
					continue;
				}
				out.print("Registre @" + i + " (" + node + "): ");
				NodeList neighbors = node.succ();

				if (neighbors == null) {
					out.print("Aucun voisin");
				}
				else {
					out.print("Voisins: ");
					Set<Integer> printedNeighbors = new HashSet<>();
					for (NodeList q = neighbors; q != null; q = q.tail) {
						Node neighbor = q.head;
						if(neighbor == null){
							System.err.println("Erreur : Nœud voisin est null pour le nœud @" + i);
							continue;
						}
						int neighborReg = -1;
						for (int j = 0; j < regNb; j++) {
							if (int2Node[j] != null && int2Node[j] == neighbor) {
								neighborReg = j;
								break;
							}
						}
						if(neighborReg != -1 && printedNeighbors.add(neighborReg)) {
							out.print("@" + neighborReg + " ");
						} else if (neighborReg == -1 && neighbor != node){
							System.err.println("Avertissement : Impossible de trouver l'indice de registre pour le nœud voisin : " + neighbor + " du nœud @" + i);
						}
					}
				}
				out.println();
			}
		} catch (Exception e) {
			System.err.println("Erreur lors de l'affichage IG : " + e.getMessage());
			e.printStackTrace();
		}

		if (out != System.out) {
			out.close();
		}
	}

	/**
	 * Alloue des registres physiques aux registres virtuels en utilisant
	 * l'algorithme de coloration de graphe.
	 */
	public void allocateRegisters(){
		int K = 4; // Nombre de registres physiques (EAX, EBX, ECX, EDX)
		System.out.println("[Coloration du Graphe] K=" + K);
		int[] preColored = getPrecoloredTemporaries();

		System.out.print("Précolorés: [ ");
		boolean firstPre = true;
		for(int i=0; i<preColored.length; i++) {
			if(preColored[i]!=NOCOLOR) {
				if(!firstPre) System.out.print(", ");
				System.out.print("@"+i+":"+preColored[i]);
				firstPre = false;
			}
		}
		System.out.println(" ]");

		ColorGraph colorGraph = new ColorGraph(this.graph, K, preColored);
		System.out.println("Exécution de ColorGraph.color()...");
		try {
			colorGraph.color(); // Exécute l'algorithme de coloration : simplifier, déborder, sélectionner
		} catch (Exception e) {
			System.err.println("*** Exception pendant ColorGraph.color() : " + e.getMessage());
			e.printStackTrace();
			System.out.println("[Application des Couleurs] - IGNORÉ en raison d'une erreur de coloration");
			return; // Ne pas tenter d'appliquer les couleurs si la coloration a échoué
		}

		System.out.println("Résultats de coloration (sommet: couleur):");
		colorGraph.affiche();

		System.out.println("[Application des Couleurs]");
		int spillCount = 0;
		for(int i=0; i<regNb; i++){
			List<NasmRegister> regList = int2Regs.get(i);

			if(regList != null && !regList.isEmpty()){ // Si ce registre virtuel existe
				NasmRegister firstReg = regList.get(0); // Obtenir une instance pour vérifier la précoloration

				if (firstReg.color == Nasm.REG_UNK) { // Colorer uniquement si non précoloré
					int assignedColorIndex = colorGraph.color[i];
					if(assignedColorIndex != NOCOLOR){
						int physicalReg = -1;
						if(assignedColorIndex == 0) physicalReg = Nasm.REG_EAX;
						else if(assignedColorIndex == 1) physicalReg = Nasm.REG_EBX;
						else if(assignedColorIndex == 2) physicalReg = Nasm.REG_ECX;
						else if(assignedColorIndex == 3) physicalReg = Nasm.REG_EDX;
						else System.err.println("Erreur : Indice de couleur invalide assigné : " + assignedColorIndex + " pour le registre @" + i);

						if(physicalReg != -1){
							for(NasmRegister regInstance : regList){
								regInstance.colorRegister(physicalReg);
							}
						}
					} else {
						spillCount++;
						System.err.println("Débordement requis pour le registre @" + i + " (Nœud "+ (int2Node[i]!=null ? int2Node[i] : "null") + ") - Assignation par défaut à EAX");
						for(NasmRegister regInstance : regList){
							regInstance.colorRegister(Nasm.REG_EAX);
						}
					}
				}
			}
		}
		System.out.println("[Fin de l'Application des Couleurs] Débordements signalés : " + spillCount);
	}
}
