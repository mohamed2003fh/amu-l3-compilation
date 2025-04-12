package fg;
import util.graph.*;
import nasm.*;
// import c3a.C3a; // No longer needed here
import util.intset.*;
import java.io.*;
import java.util.*;

public class FgSolution{
	int iterNum = 0;
	public Nasm nasm;
	Fg fg; // Flow graph
	public Map< NasmInst, IntSet> use;
	public Map< NasmInst, IntSet> def;
	public Map< NasmInst, IntSet> in;
	public Map< NasmInst, IntSet> out;
	private int setSize; // Store the size for IntSet

	// Constructor uses Nasm object for size
	public FgSolution(Nasm nasm, Fg fg){
		this.nasm = nasm;
		this.fg = fg;
		// Determine the size needed for IntSets based on the FINAL NASM temporary counter
		this.setSize = nasm.getTempCounter();

		this.use = new HashMap< NasmInst, IntSet>();
		this.def = new HashMap< NasmInst, IntSet>();
		this.in =  new HashMap< NasmInst, IntSet>();
		this.out = new HashMap< NasmInst, IntSet>();

		initializeUseDef();
		solve();
	}

	/**
	 * Initializes the use and def sets for each NasmInst.
	 */
	private void initializeUseDef() {
		for (Object item : nasm.sectionText) {
			if (!(item instanceof NasmInst)) continue; // Skip non-instructions

			NasmInst inst = (NasmInst) item;
			// Use the determined setSize
			IntSet useSet = new IntSet(this.setSize);
			IntSet defSet = new IntSet(this.setSize);

			// Check destination operand
			if (inst.destination != null && inst.destination instanceof NasmRegister) {
				NasmRegister destReg = (NasmRegister) inst.destination;
				if (destReg.isGeneralRegister()) {
					// Ensure register value is within bounds before adding
					if (destReg.val < this.setSize) {
						if (inst.destDef) {
							defSet.add(destReg.val);
						}
						if (inst.destUse) {
							useSet.add(destReg.val);
						}
					} else {
						System.err.println("Warning: Register index " + destReg.val + " out of bounds (size=" + this.setSize + ") in destination of: " + inst);
					}
				}
			}

			// Check source operand
			if (inst.source != null && inst.source instanceof NasmRegister) {
				NasmRegister srcReg = (NasmRegister) inst.source;
				if (srcReg.isGeneralRegister()) {
					// Ensure register value is within bounds before adding
					if (srcReg.val < this.setSize) {
						if (inst.srcDef) { // Should be rare for source, but check flags
							defSet.add(srcReg.val);
						}
						if (inst.srcUse) {
							useSet.add(srcReg.val);
						}
					} else {
						System.err.println("Warning: Register index " + srcReg.val + " out of bounds (size=" + this.setSize + ") in source of: " + inst);
					}
				}
			}

			// Check address operand for register usage within NasmExp
			if (inst.address != null && inst.address instanceof NasmAddress) {
				NasmAddress addr = (NasmAddress) inst.address;
				if (addr.val instanceof NasmExp) { // Check if the value is an NasmExp
					NasmExp addrExp = (NasmExp) addr.val;
					ArrayList<NasmRegister> regsInAddr = addrExp.getRegisters();
					for (NasmRegister reg : regsInAddr) {
						if (reg.isGeneralRegister()) {
							// Ensure register value is within bounds before adding
							if (reg.val < this.setSize) {
								useSet.add(reg.val); // Registers in address are always 'use'
							} else {
								System.err.println("Warning: Register index " + reg.val + " out of bounds (size=" + this.setSize + ") in address operand of: " + inst);
							}
						}
					}
				}
			}

			// Also check source operand if it's an NasmAddress (e.g., push [eax+r1])
			if (inst.source != null && inst.source instanceof NasmAddress) {
				NasmAddress addr = (NasmAddress) inst.source;
				if (addr.val instanceof NasmExp) { // Check if the value is an NasmExp
					NasmExp addrExp = (NasmExp) addr.val;
					ArrayList<NasmRegister> regsInAddr = addrExp.getRegisters();
					for (NasmRegister reg : regsInAddr) {
						if (reg.isGeneralRegister()) {
							// Ensure register value is within bounds before adding
							if (reg.val < this.setSize) {
								useSet.add(reg.val); // Registers in address are always 'use'
							} else {
								System.err.println("Warning: Register index " + reg.val + " out of bounds (size=" + this.setSize + ") in source address operand of: " + inst);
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
	 * Solves the dataflow equations iteratively to compute IN and OUT sets.
	 */
	private void solve() {
		// Initialize IN and OUT sets for all instruction nodes in the graph
		for(Node n : fg.node2Inst.keySet()){
			NasmInst inst = fg.node2Inst.get(n);
			// Use the determined setSize
			in.put(inst, new IntSet(this.setSize));
			out.put(inst, new IntSet(this.setSize));
		}

		boolean changed;
		do {
			changed = false;
			iterNum++;

			// Iterate over nodes in the graph
			for(Node n : fg.node2Inst.keySet()){
				NasmInst currentInst = fg.node2Inst.get(n);

				// Get current sets (guaranteed to exist from initialization)
				IntSet currentIn = in.get(currentInst);
				IntSet currentOut = out.get(currentInst);
				IntSet useSet = use.get(currentInst);
				IntSet defSet = def.get(currentInst);

				// Store old sets for comparison using the correct copy method
				IntSet oldIn = currentIn.copy();
				IntSet oldOut = currentOut.copy();

				// Calculate new OUT(n) = Union of IN(s) for all successors s
				// Use the determined setSize
				IntSet newOut = new IntSet(this.setSize);
				for (NodeList succNodes = n.succ(); succNodes != null; succNodes = succNodes.tail) {
					Node succNode = succNodes.head;
					if (succNode != null) {
						NasmInst succInst = fg.node2Inst.get(succNode);
						if (succInst != null && in.containsKey(succInst)) {
							// Use the correct union method (modifies newOut in place)
							newOut.union(in.get(succInst));
						}
					}
				}
				out.put(currentInst, newOut); // newOut now holds the union

				// Calculate new IN(n) = use(n) U (OUT(n) - def(n))
				// Use copy() and the correct minus() method
				IntSet tempOutMinusDef = newOut.copy().minus(defSet);
				// Use copy() and the correct union() method
				IntSet newIn = useSet.copy().union(tempOutMinusDef);
				in.put(currentInst, newIn);

				// Check if IN or OUT changed using the correct equal() method
				if (!newIn.equal(oldIn) || !newOut.equal(oldOut)) {
					changed = true;
				}
			}
		} while (changed);
	}

	public void affiche(String baseFileName){
		String fileName;
		PrintStream out = System.out;

		if (baseFileName != null){
			try {
				fileName = baseFileName + ".fgs";
				out = new PrintStream(fileName);
			} catch (IOException e) {
				System.err.println("Error opening file " + baseFileName + ".fgs : " + e.getMessage());
				return; // Stop if file cannot be opened
			}
		}

		out.println("iter num = " + iterNum);
		// Iterate using node2Inst map keys (nodes) for consistent order with solve()
		for(Node n : fg.node2Inst.keySet()){
			NasmInst nasmInst = fg.node2Inst.get(n);
			if (nasmInst != null) { // Check if instruction exists for the node
				// Ensure maps contain the key before accessing
				IntSet useVal = this.use.get(nasmInst);
				IntSet defVal = this.def.get(nasmInst);
				IntSet inVal = this.in.get(nasmInst);
				IntSet outVal = this.out.get(nasmInst);
				out.println("use = "+ useVal + "	 def = "+ defVal + "		in = " + inVal + "	 	out = " + outVal + "	 	" + n + " " + nasmInst);
			}
		}

		// Close the stream if it's not System.out
		if (out != System.out) {
			out.close();
		}
	}
}
