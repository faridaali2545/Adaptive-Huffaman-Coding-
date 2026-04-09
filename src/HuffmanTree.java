import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HuffmanTree.java
 * Manages the Adaptive Huffman tree using the FGK algorithm.
 *
 * Sibling Property: nodes listed in non-decreasing weight order, each
 * adjacent to its sibling. Equal-weight nodes ordered by order number
 * (higher order = closer to root in the listing).
 *
 * Order numbering when NYT is split:
 *   new internal node  -> inherits NYT's order
 *   new symbol leaf    -> NYT.order - 1
 *   new NYT            -> NYT.order - 2
 */
public class HuffmanTree {

    private static final int MAX_ORDER = 512;

    private Node root;
    private Node nytNode;

    private final Map<Character, Node> symbolTable = new HashMap<>();

    public HuffmanTree() {
        nytNode = new Node(MAX_ORDER, true);
        root    = nytNode;
    }

    // ── Query ─────────────────────────────────────────────────────────

    public boolean contains(char c)  { return symbolTable.containsKey(c); }
    public Node    getRoot()         { return root; }
    public String  getNYTCode()      { return nytNode.getCode(); }

    public String getCode(char c) {
        Node n = symbolTable.get(c);
        if (n == null) throw new IllegalArgumentException("Symbol not in tree: " + c);
        return n.getCode();
    }

    // ── Core FGK update ───────────────────────────────────────────────

    public void update(char c) {
        Node current;

        if (!contains(c)) {
            // Split NYT: replace it with an internal node
            Node internal = new Node(nytNode.order);
            internal.parent = nytNode.parent;

            if (nytNode.parent != null) {
                if (nytNode.parent.left == nytNode) nytNode.parent.left  = internal;
                else                                nytNode.parent.right = internal;
            } else {
                root = internal;
            }

            Node newLeaf  = new Node(c, 0, nytNode.order - 1);
            nytNode.order = nytNode.order - 2;

            internal.left  = nytNode;
            internal.right = newLeaf;
            nytNode.parent = internal;
            newLeaf.parent = internal;

            symbolTable.put(c, newLeaf);
            current = newLeaf;
        } else {
            current = symbolTable.get(c);
        }

        incrementAndRebalance(current);
    }

    private void incrementAndRebalance(Node node) {
        while (node != null) {
            Node leader = findBlockLeader(node);
            if (leader != node && leader != node.parent) {
                swapNodes(node, leader);
                // After swapping DATA, 'node' object still exists at the same
                // structural position but now holds leader's old data.
                // We want to continue from leader's old position (now holding
                // node's old data), which is still the 'leader' object.
                node = leader;
            }
            node.count++;
            node = node.parent;
        }
    }

    private Node findBlockLeader(Node node) {
        Node leader = node;
        for (Node n : getAllNodes()) {
            if (n.count == node.count && n.order > leader.order && n != node.parent)
                leader = n;
        }
        return leader;
    }

    /**
     * Swaps two nodes by exchanging their DATA (symbol, isNYT, count, children, order)
     * while keeping the structural pointers (parent) fixed.
     *
     * This is the correct FGK approach because:
     *  - The symbolTable maps char -> Node object reference.
     *  - If we move node objects around in the tree instead of swapping data,
     *    the symbolTable entries and nytNode reference go stale.
     *  - By swapping data in place, all external references (symbolTable, nytNode)
     *    continue to point at the correct node objects automatically.
     */
    private void swapNodes(Node a, Node b) {
        if (a == b) return;

        // Swap order numbers (belong to the tree position, not the node's data)
        int tmpOrder = a.order;
        a.order = b.order;
        b.order = tmpOrder;

        // Swap node identity data
        char    tmpSymbol = a.symbol;  a.symbol = b.symbol;  b.symbol = tmpSymbol;
        boolean tmpNYT    = a.isNYT;   a.isNYT  = b.isNYT;   b.isNYT  = tmpNYT;
        int     tmpCount  = a.count;   a.count  = b.count;   b.count  = tmpCount;

        // Swap children (each node's subtree travels with its data)
        Node tmpLeft  = a.left;   a.left  = b.left;   b.left  = tmpLeft;
        Node tmpRight = a.right;  a.right = b.right;  b.right = tmpRight;

        // Fix children's parent pointers to reflect new ownership
        if (a.left  != null) a.left.parent  = a;
        if (a.right != null) a.right.parent = a;
        if (b.left  != null) b.left.parent  = b;
        if (b.right != null) b.right.parent = b;

        // Update symbolTable and nytNode to point at the correct node objects
        // (since we swapped data, the object that NOW holds a symbol is the
        //  one external references must point to)
        if (!a.isNYT && a.isLeaf()) symbolTable.put(a.symbol, a);
        if (!b.isNYT && b.isLeaf()) symbolTable.put(b.symbol, b);
        if (a.isNYT) nytNode = a;
        if (b.isNYT) nytNode = b;
    }

    // ── Traversal ────────────────────────────────────────────────────

    public List<Node> getAllNodes() {
        List<Node> list = new ArrayList<>();
        collect(root, list);
        return list;
    }

    private void collect(Node n, List<Node> list) {
        if (n == null) return;
        list.add(n);
        collect(n.left, list);
        collect(n.right, list);
    }

    // ── Console display ───────────────────────────────────────────────

    public String toDisplayString() {
        StringBuilder sb = new StringBuilder();
        sb.append("The tree contain mainly the following nodes:\n");

        List<Node> nodes = getAllNodes();
        nodes.sort((x, y) -> Integer.compare(y.order, x.order));

        for (Node n : nodes) {
            if (!n.isLeaf()) continue;

            String code = n.getCode().isEmpty() ? "\"\"" : n.getCode();

            if (n.isNYT) {
                sb.append(String.format(
                        "NYT node with code %s and count %d%n", code, n.count));
            } else {
                String disp = n.symbol == ' '  ? "SPACE"
                            : n.symbol == '\n' ? "\\n"
                            : String.valueOf(n.symbol);
                sb.append(String.format(
                        "symbol '%s' with code %s and count %d%n",
                        disp, code, n.count));
            }
        }
        return sb.toString();
    }
}