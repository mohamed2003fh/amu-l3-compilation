package ig;
import util.graph.*;
import nasm.*;
import fg.FgSolution;
import util.intset.*;
import java.util.*;
import java.io.PrintStream;
import java.io.IOException;

public class Ig {
	public Graph graph; // The interference graph
	public FgSolution fgs; // Liveness analysis solution (in/out sets)
	public int regNb; // Number of virtual registers (nodes in the graph)
	public Nasm nasm; // The NASM code containing instructions
	public Node int2Node[]; // Map from virtual register number to graph node
	// Map virtual register number to a LIST of all NasmRegister objects with that number
	private Map<Integer, List<NasmRegister>> int2Regs;
	static final int NOCOLOR = -1; // Define constant locally, mirroring ColorGraph

	public Ig(FgSolution fgs){
		this.fgs = fgs;
		this.graph = new Graph();
		this.nasm = fgs.nasm;
		this.regNb = this.nasm.getTempCounter();
		this.int2Node = new Node[regNb];
		this.int2Regs = new HashMap<>();
		populateInt2RegsMap();
		this.build(); // Call graph construction
	}

	/**
	 * Helper method to find and map all NasmRegister objects.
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

	// Adds a NasmRegister instance to the list for its virtual number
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
	 * Builds the interference graph based on Algorithm 1 from TP08 PDF.
	 * Adds edges between any two distinct registers r, r' if they both
	 * appear together in any in(s) set or any out(s) set.
	 */
	public void build(){
		// Step 1: Create nodes
		for (int i = 0; i < regNb; i++) {
			if(int2Regs.containsKey(i) && !int2Regs.get(i).isEmpty()) {
				int2Node[i] = graph.newNode();
			} else {
				int2Node[i] = null;
			}
		}

		// Step 2: Add interference edges based on Algorithm 1
		for (Object item : nasm.sectionText) {
			if (!(item instanceof NasmInst)) continue;
			NasmInst inst = (NasmInst) item;

			IntSet inSet = fgs.in.get(inst);
			IntSet outSet = fgs.out.get(inst);

			// Add edges based on IN set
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

			// Add edges based on OUT set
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

	public int[] getPrecoloredTemporaries(){
		int[] preColored = new int[regNb];
		Arrays.fill(preColored, NOCOLOR); // Use local constant

		for(int i=0; i<regNb; i++){
			List<NasmRegister> regList = int2Regs.get(i);
			if(regList != null && !regList.isEmpty()){
				NasmRegister reg = regList.get(0);
				if(reg.color != Nasm.REG_UNK){ // Check if pre-colored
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


	public void affiche(String baseFileName){
		String fileName;
		PrintStream out = System.out;

		if (baseFileName != null){
			try {
				fileName = baseFileName + ".ig";
				out = new PrintStream(fileName);
			} catch (IOException e) {
				System.err.println("Error opening file " + baseFileName + ".ig: " + e.getMessage());
				return;
			}
		}

		out.println("Interference Graph (regNb=" + regNb + "):");
		try {
			for (int i = 0; i < regNb; i++) {
				Node node = int2Node[i];
				if(node == null){
					continue;
				}
				out.print("Register @" + i + " (" + node + "): ");
				NodeList neighbors = node.succ();

				if (neighbors == null) {
					out.print("No Neighbors");
				}
				else {
					out.print("Neighbors: ");
					Set<Integer> printedNeighbors = new HashSet<>();
					for (NodeList q = neighbors; q != null; q = q.tail) {
						Node neighbor = q.head;
						if(neighbor == null){
							System.err.println("Error: Neighbor node is null for node @" + i);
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
							System.err.println("Warning: Could not find register index for neighbor node: " + neighbor + " of node @" + i);
						}
					}
				}
				out.println();
			}
		} catch (Exception e) {
			System.err.println("Error during IG affiche: " + e.getMessage());
			e.printStackTrace();
		}

		if (out != System.out) {
			out.close();
		}
	}

	public void allocateRegisters(){
		int K = 4; // Number of physical registers (EAX, EBX, ECX, EDX)
		System.out.println("[Coloring Graph] K=" + K);
		int[] preColored = getPrecoloredTemporaries();

		System.out.print("Precolored: [ ");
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
		System.out.println("Running ColorGraph.color()...");
		try {
			colorGraph.color(); // Run the coloring algorithm: simplify, spill, select
		} catch (Exception e) {
			System.err.println("*** Exception during ColorGraph.color(): " + e.getMessage());
			e.printStackTrace();
			System.out.println("[Applying Colors] - SKIPPED due to coloring error.");
			return; // Don't attempt to apply colors if coloring failed
		}

		System.out.println("Coloring results (vertex: color):");
		colorGraph.affiche();

		System.out.println("[Applying Colors]");
		int spillCount = 0;
		for(int i=0; i<regNb; i++){
			List<NasmRegister> regList = int2Regs.get(i);

			if(regList != null && !regList.isEmpty()){ // If this virtual register exists
				NasmRegister firstReg = regList.get(0); // Get one instance to check precoloring

				if (firstReg.color == Nasm.REG_UNK) { // Only color if not pre-colored
					int assignedColorIndex = colorGraph.color[i];
					if(assignedColorIndex != NOCOLOR){
						int physicalReg = -1;
						if(assignedColorIndex == 0) physicalReg = Nasm.REG_EAX;
						else if(assignedColorIndex == 1) physicalReg = Nasm.REG_EBX;
						else if(assignedColorIndex == 2) physicalReg = Nasm.REG_ECX;
						else if(assignedColorIndex == 3) physicalReg = Nasm.REG_EDX;
						else System.err.println("Error: Invalid color index assigned: " + assignedColorIndex + " for register @" + i);

						if(physicalReg != -1){
							for(NasmRegister regInstance : regList){
								regInstance.colorRegister(physicalReg);
							}
						}
					} else {
						spillCount++;
						System.err.println("Spill required for register @" + i + " (Node "+ (int2Node[i]!=null ? int2Node[i] : "null") + ") - Assigning default EAX");
						for(NasmRegister regInstance : regList){
							regInstance.colorRegister(Nasm.REG_EAX);
						}
					}
				}
			}
		}
		System.out.println("[Finished Applying Colors] Spills reported: " + spillCount);
	}
}
