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
        // Appel automatique de buildGraph lors de la construction
        buildGraph();
    }

    /**
     * Construit le graphe de flot à partir des instructions Nasm.
     * Étape 1 : Crée des nœuds pour chaque instruction et remplit les maps.
     * Étape 2 : Crée des arcs basés sur le flot d'instructions (séquentiel, sauts, ret).
     */
    public void buildGraph() {
        // Étape 1 : Créer des nœuds et remplir les maps (uniquement pour les objets NasmInst)
        for (Object item : nasm.sectionText) { // Itération à travers la liste en tant qu'Objects
            if (item instanceof NasmInst) { // Vérifier si l'élément est un NasmInst
                NasmInst inst = (NasmInst) item; // Conversion en NasmInst
                Node node = graph.newNode();
                inst2Node.put(inst, node);
                node2Inst.put(node, inst);
                if (inst.label != null && inst.label instanceof NasmLabel) {
                    label2Inst.put(inst.label.toString(), inst);
                }
            }
            // Ignorer les éléments qui ne sont pas NasmInst (comme NasmPseudoInst)
        }

        // Étape 2 : Créer des arcs (uniquement entre objets NasmInst)
        for (int i = 0; i < nasm.sectionText.size(); i++) {
            Object currentItem = nasm.sectionText.get(i);

            // Ignorer les éléments non-NasmInst
            if (!(currentItem instanceof NasmInst)) {
                continue;
            }
            NasmInst currentInst = (NasmInst) currentItem; // Conversion en NasmInst

            // Récupérer le nœud (garanti d'exister depuis l'Étape 1)
            Node currentNode = inst2Node.get(currentInst);
            if (currentNode == null) continue; // Vérification défensive

            // Trouver la prochaine instruction NasmInst effective, en ignorant les autres
            NasmInst nextInst = null;
            Node nextNode = null;
            for (int j = i + 1; j < nasm.sectionText.size(); j++) {
                Object potentialNextItem = nasm.sectionText.get(j);
                if (potentialNextItem instanceof NasmInst) { // Trouver le prochain NasmInst
                    nextInst = (NasmInst) potentialNextItem; // Conversion
                    nextNode = inst2Node.get(nextInst); // Obtenir son nœud
                    break; // Trouvé le prochain NasmInst
                }
            }

            // Traiter différents types de NasmInst pour les successeurs
            // Ces vérifications instanceof sont maintenant valides car currentInst est un NasmInst
            if (currentInst instanceof NasmJmp) {
                // Saut inconditionnel (cible dans le champ 'address')
                if (currentInst.address != null && currentInst.address instanceof NasmLabel) {
                    NasmInst targetInst = label2Inst.get(currentInst.address.toString());
                    if (targetInst != null) {
                        Node targetNode = inst2Node.get(targetInst);
                        if (targetNode != null) {
                            graph.addEdge(currentNode, targetNode);
                        }
                    } else {
                        System.err.println("Attention : Label cible de saut non trouvé : " + currentInst.address.toString());
                    }
                }
            } else if (currentInst instanceof NasmJe || currentInst instanceof NasmJne ||
                    currentInst instanceof NasmJl || currentInst instanceof NasmJle ||
                    currentInst instanceof NasmJg || currentInst instanceof NasmJge) {
                // Saut conditionnel (cible dans le champ 'address')

                // 1. Arc vers l'instruction suivante (si elle existe)
                if (nextNode != null) {
                    graph.addEdge(currentNode, nextNode);
                }

                // 2. Arc vers l'instruction cible du label (si elle existe)
                if (currentInst.address != null && currentInst.address instanceof NasmLabel) {
                    NasmInst targetInst = label2Inst.get(currentInst.address.toString());
                    if (targetInst != null) {
                        Node targetNode = inst2Node.get(targetInst);
                        if(targetNode != null) {
                            if (nextNode == null || !targetNode.equals(nextNode)){
                                graph.addEdge(currentNode, targetNode);
                            }
                        }
                    } else {
                        System.err.println("Attention : Label cible de saut conditionnel non trouvé : " + currentInst.address.toString());
                    }
                }
            } else if (currentInst instanceof NasmRet || currentInst instanceof NasmInt) {
                // Pas de successeur pour ret et int
            } else {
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
                // baseFileName = baseFileName; // Cette ligne est redondante
                fileName = baseFileName + ".fg";
                out = new PrintStream(fileName);
            } catch (IOException e) {
                System.err.println("Erreur lors de l'ouverture du fichier " + baseFileName + ".fg: " + e.getMessage());
                // Éventuellement retourner ou lancer une exception si le fichier ne peut pas être ouvert
                return;
            }
        }

        // Itérer en utilisant la map des nœuds pour s'assurer qu'on ne traite que les nœuds créés
        for(Node n : node2Inst.keySet()){
            NasmInst nasmInst = node2Inst.get(n);
            out.print(n + " : ( ");
            NodeList successors = n.succ(); // Obtenir les successeurs directement à partir du nœud
            for(NodeList q = successors; q != null; q = q.tail) {
                if (q.head != null) { // Vérifier si head n'est pas null
                    out.print(q.head.toString());
                    out.print(" ");
                }
            }
            out.println(")	" + nasmInst);
        }

        // Fermer le flux s'il ne s'agit pas de System.out
        if (out != System.out) {
            out.close();
        }
    }

    /**
     * Méthodes du visiteur NasmVisitor.
     * 
     * Ces méthodes sont des implémentations des méthodes de l'interface NasmVisitor,
     * mais ne sont pas utilisées dans cette classe car la construction du graphe
     * est réalisée avec l'approche instanceof dans la méthode buildGraph().
     * 
     * Selon les instructions du TP, la construction du graphe d'analyse peut être
     * faite soit avec le pattern visiteur, soit avec des instructions if utilisant
     * instanceof. Ici, nous avons choisi la deuxième approche.
     */
    
    // --- Instructions arithmétiques ---
    public Void visit(NasmAdd inst){return null;} // Addition
    public Void visit(NasmSub inst){return null;} // Soustraction
    public Void visit(NasmMul inst){return null;} // Multiplication
    public Void visit(NasmDiv inst){return null;} // Division
    
    // --- Instructions de comparaison et logiques ---
    public Void visit(NasmCmp inst){return null;} // Comparaison
    public Void visit(NasmAnd inst){return null;} // ET logique
    public Void visit(NasmOr inst){return null;}  // OU logique
    public Void visit(NasmNot inst){return null;} // NON logique
    public Void visit(NasmXor inst){return null;} // OU exclusif
    
    // --- Instructions de saut ---
    public Void visit(NasmJmp inst){return null;} // Saut inconditionnel
    public Void visit(NasmJe inst){return null;}  // Saut si égal
    public Void visit(NasmJne inst){return null;} // Saut si non égal
    public Void visit(NasmJl inst){return null;}  // Saut si inférieur
    public Void visit(NasmJle inst){return null;} // Saut si inférieur ou égal
    public Void visit(NasmJg inst){return null;}  // Saut si supérieur
    public Void visit(NasmJge inst){return null;} // Saut si supérieur ou égal
    
    // --- Instructions de manipulation de pile et appel ---
    public Void visit(NasmPush inst){return null;} // Empiler
    public Void visit(NasmPop inst){return null;}  // Dépiler
    public Void visit(NasmCall inst){return null;} // Appel de fonction
    public Void visit(NasmRet inst){return null;}  // Retour de fonction
    
    // --- Autres instructions ---
    public Void visit(NasmMov inst){return null;}  // Déplacement de données
    public Void visit(NasmInst inst){return null;} // Instruction générique
    public Void visit(NasmEmpty inst){return null;} // Instruction vide
    public Void visit(NasmInt inst){return null;}   // Interruption

    // --- Opérandes ---
    /**
     * Méthodes pour les opérandes.
     * Ces méthodes ne sont pas utilisées pour la construction du graphe d'analyse.
     */
    public Void visit(NasmAddress operand){return null;}
    public Void visit(NasmConstant operand){return null;}
    public Void visit(NasmLabel operand){return null;}
    public Void visit(NasmRegister operand){return null;}

    // --- Pseudo-instructions ---
    /**
     * Méthodes pour les pseudo-instructions.
     * Ces méthodes ne sont pas utilisées pour la construction du graphe d'analyse.
     */
    public Void visit(NasmResb pseudoInst){return null;} // Réserver octets
    public Void visit(NasmResw pseudoInst){return null;} // Réserver mots
    public Void visit(NasmResd pseudoInst){return null;} // Réserver double-mots
    public Void visit(NasmResq pseudoInst){return null;} // Réserver quad-words
    public Void visit(NasmRest pseudoInst){return null;} // Réserver octet-texte

    // --- Expressions ---
    /**
     * Méthodes pour les expressions NASM.
     * Ces méthodes ne sont pas utilisées pour la construction du graphe d'analyse.
     */
    public Void visit(NasmExpPlus exp){return null;}  // Expression d'addition
    public Void visit(NasmExpMinus exp){return null;} // Expression de soustraction
    public Void visit(NasmExpTimes exp){return null;} // Expression de multiplication
    public Void visit(NasmExp exp){return null;}      // Expression générique
}
