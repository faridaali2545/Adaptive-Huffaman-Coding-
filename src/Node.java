public class Node {

    public char    symbol;
    public int     count;
    public boolean isNYT;
    public int     order;

    public Node left;
    public Node right;
    public Node parent;

    public Node(int order) {
        this.order = order;
    }

    /** NYT sentinel leaf. */
    public Node(int order, boolean isNYT) {
        this.order = order;
        this.isNYT = isNYT;
    }

    /** Symbol leaf with a given weight. */
    public Node(char symbol, int count, int order) {
        this.symbol = symbol;
        this.count  = count;
        this.order  = order;
    }

    public boolean isLeaf() { return left == null && right == null; }
    public boolean isRoot() { return parent == null; }

    public String getCode() {
        if (isRoot()) return "";
        StringBuilder sb = new StringBuilder();
        Node cur = this;
        while (!cur.isRoot()) {
            Node p = cur.parent;
            sb.append(p.left == cur ? '0' : '1');
            cur = p;
        }
        return sb.reverse().toString();
    }
}
