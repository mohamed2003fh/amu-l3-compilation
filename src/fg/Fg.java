package fg;
import nasm.*;
import util.graph.*;
import java.util.*;
import java.io.*;

public class Fg implements NasmVisitor <Void> {
    public Nasm nasm;
    public Graph graph;
    Map< NasmInst, Node> inst2Node;
    Map< Node, NasmInst> node2Inst;
    Map< String, NasmInst> label2Inst;

    public Fg(Nasm nasm){
        this.nasm = nasm;
        this.inst2Node = new HashMap< NasmInst, Node>();
        this.node2Inst = new HashMap< Node, NasmInst>();
        this.label2Inst = new HashMap< String, NasmInst>();
        this.graph = new Graph();
        // Call buildGraph automatically upon construction
        buildGraph();
    }

    /**
     * Builds the flow graph from the Nasm instructions.
     * Step 1: Creates nodes for each instruction and populates maps.
     * Step 2: Creates edges based on instruction flow (sequential, jumps, ret).
     */
    public void buildGraph() {
        // Step 1: Create nodes and populate maps (Only for actual NasmInst objects)
        for (Object item : nasm.sectionText) { // Iterate through the list as Objects
            if (item instanceof NasmInst) { // Check if the item is a NasmInst
                NasmInst inst = (NasmInst) item; // Cast to NasmInst
                Node node = graph.newNode();
                inst2Node.put(inst, node);
                node2Inst.put(node, inst);
                if (inst.label != null && inst.label instanceof NasmLabel) {
                    label2Inst.put(inst.label.toString(), inst);
                }
            }
            // Ignore items that are not NasmInst (like NasmPseudoInst)
        }

        // Step 2: Create edges (Only between NasmInst objects)
        for (int i = 0; i < nasm.sectionText.size(); i++) {
            Object currentItem = nasm.sectionText.get(i);

            // Skip non-NasmInst items
            if (!(currentItem instanceof NasmInst)) {
                continue;
            }
            NasmInst currentInst = (NasmInst) currentItem; // Cast to NasmInst

            // Retrieve the node (guaranteed to exist from Step 1)
            Node currentNode = inst2Node.get(currentInst);
            if (currentNode == null) continue; // Defensive check

            // Find the next actual NasmInst, skipping others
            NasmInst nextInst = null;
            Node nextNode = null;
            for (int j = i + 1; j < nasm.sectionText.size(); j++) {
                Object potentialNextItem = nasm.sectionText.get(j);
                if (potentialNextItem instanceof NasmInst) { // Find the next NasmInst
                    nextInst = (NasmInst) potentialNextItem; // Cast
                    nextNode = inst2Node.get(nextInst); // Get its node
                    break; // Found the next NasmInst
                }
            }

            // Handle different NasmInst types for successors
            // These instanceof checks are now valid as currentInst is a NasmInst
            if (currentInst instanceof NasmJmp) {
                // Unconditional Jump (Target in 'address' field)
                if (currentInst.address != null && currentInst.address instanceof NasmLabel) {
                    NasmInst targetInst = label2Inst.get(currentInst.address.toString());
                    if (targetInst != null) {
                        Node targetNode = inst2Node.get(targetInst);
                        if (targetNode != null) {
                            graph.addEdge(currentNode, targetNode);
                        }
                    } else {
                        System.err.println("Warning: Jump target label not found: " + currentInst.address.toString());
                    }
                }
            } else if (currentInst instanceof NasmJe || currentInst instanceof NasmJne ||
                    currentInst instanceof NasmJl || currentInst instanceof NasmJle ||
                    currentInst instanceof NasmJg || currentInst instanceof NasmJge) {
                // Conditional Jump (Target in 'address' field)

                // 1. Edge to next instruction (if exists)
                if (nextNode != null) {
                    graph.addEdge(currentNode, nextNode);
                }

                // 2. Edge to target label instruction (if exists)
                if (currentInst.address != null && currentInst.address instanceof NasmLabel) {
                    NasmInst targetInst = label2Inst.get(currentInst.address.toString());
                    if (targetInst != null) {
                        Node targetNode = inst2Node.get(targetInst);
                        if(targetNode != null) {
                            // Avoid adding duplicate edge if next instruction is the target
                            if (nextNode == null || !targetNode.equals(nextNode)){
                                graph.addEdge(currentNode, targetNode);
                            }
                        }
                    } else {
                        System.err.println("Warning: Conditional jump target label not found: " + currentInst.address.toString());
                    }
                }
            } else if (currentInst instanceof NasmRet || currentInst instanceof NasmInt) {
                // Return or Interrupt instruction - no successor within this graph's main flow
            } else {
                // Default case (mov, add, sub, cmp, push, pop, call, etc.)
                // Add edge to next instruction (if exists)
                if (nextNode != null) {
                    graph.addEdge(currentNode, nextNode);
                }
            }
        }
    }


    public void affiche(String baseFileName){
        String fileName;
        PrintStream out = System.out;

        if (baseFileName != null){
            try {
                // baseFileName = baseFileName; // This line is redundant
                fileName = baseFileName + ".fg";
                out = new PrintStream(fileName);
            } catch (IOException e) {
                System.err.println("Error opening file " + baseFileName + ".fg: " + e.getMessage());
                // Optionally return or throw exception if file cannot be opened
                return;
            }
        }

        // Iterate using the node map to ensure we only process nodes we created
        for(Node n : node2Inst.keySet()){
            NasmInst nasmInst = node2Inst.get(n);
            out.print(n + " : ( ");
            NodeList successors = n.succ(); // Get successors directly from the node
            for(NodeList q = successors; q != null; q = q.tail) {
                if (q.head != null) { // Check if head is not null
                    out.print(q.head.toString());
                    out.print(" ");
                }
            }
            out.println(")	" + nasmInst);
        }

        // Close the stream if it's not System.out
        if (out != System.out) {
            out.close();
        }
    }

    // --- Visitor methods (kept as stubs for now) ---
    public Void visit(NasmAdd inst){return null;}
    public Void visit(NasmCall inst){return null;}
    public Void visit(NasmDiv inst){return null;}
    public Void visit(NasmJe inst){return null;}
    public Void visit(NasmJle inst){return null;}
    public Void visit(NasmJne inst){return null;}
    public Void visit(NasmMul inst){return null;}
    public Void visit(NasmOr inst){return null;}
    public Void visit(NasmCmp inst){return null;}
    public Void visit(NasmInst inst){/* Generic visit, could be used if others not implemented */ return null;}
    public Void visit(NasmJge inst){return null;}
    public Void visit(NasmJl inst){return null;}
    public Void visit(NasmNot inst){return null;}
    public Void visit(NasmPop inst){return null;}
    public Void visit(NasmRet inst){return null;}
    public Void visit(NasmXor inst){return null;}
    public Void visit(NasmAnd inst){return null;}
    public Void visit(NasmJg inst){return null;}
    public Void visit(NasmJmp inst){return null;}
    public Void visit(NasmMov inst){return null;}
    public Void visit(NasmPush inst){return null;}
    public Void visit(NasmSub inst){return null;}
    public Void visit(NasmEmpty inst){return null;}
    public Void visit(NasmInt inst){return null;}

    // Visit methods for operands (likely not needed for flow graph)
    public Void visit(NasmAddress operand){return null;}
    public Void visit(NasmConstant operand){return null;}
    public Void visit(NasmLabel operand){return null;}
    public Void visit(NasmRegister operand){return null;}

    // Visit methods for pseudo-instructions (likely not needed for flow graph)
    public Void visit(NasmResb pseudoInst){return null;}
    public Void visit(NasmResw pseudoInst){return null;}
    public Void visit(NasmResd pseudoInst){return null;}
    public Void visit(NasmResq pseudoInst){return null;}
    public Void visit(NasmRest pseudoInst){return null;}

    // Visit methods for NasmExp operands (likely not needed for flow graph)
    public Void visit(NasmExpPlus exp){return null;}
    public Void visit(NasmExpMinus exp){return null;}
    public Void visit(NasmExpTimes exp){return null;}
    public Void visit(NasmExp exp){return null;}
}
