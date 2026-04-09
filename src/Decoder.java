import java.io.FileWriter;
import java.io.IOException;

public class Decoder {

    private final HuffmanTree tree;
    private int charCount;

    public Decoder() {
        this.tree = new HuffmanTree();
        this.charCount = 0;
    }

    public HuffmanTree getTree() {
        return tree;
    }

    public String decode(String bits, String outputFilePath) throws IOException {
        charCount = 0;
        StringBuilder decoded = new StringBuilder();
        int pos = 0;

        while (pos < bits.length()) {
            char decodedChar;

            // Case 1: tree only contains the initial NYT node
            if (tree.getRoot().isNYT && tree.getRoot().isLeaf()) {
                if (pos + 8 > bits.length()) {
                    throw new IllegalArgumentException(
                        "Invalid bitstream: incomplete 8-bit ASCII code at position " + pos
                    );
                }

                decodedChar = (char) Integer.parseInt(bits.substring(pos, pos + 8), 2);
                pos += 8;
            } else {
                // Traverse the current Huffman tree until reaching a leaf
                Node current = tree.getRoot();

                while (!current.isLeaf()) {
                    if (pos >= bits.length()) {
                        throw new IllegalArgumentException(
                            "Invalid bitstream: stream ended while traversing the Huffman tree."
                        );
                    }

                    char bit = bits.charAt(pos++);
                    if (bit == '0') {
                        current = current.left;
                    } else if (bit == '1') {
                        current = current.right;
                    } else {
                        throw new IllegalArgumentException(
                            "Invalid bitstream: found non-binary character '" + bit + "' at position " + (pos - 1)
                        );
                    }

                    if (current == null) {
                        throw new IllegalArgumentException(
                            "Invalid bitstream: traversal reached a null node at position " + pos
                        );
                    }
                }

                // If leaf is NYT, read next 8 bits as a new symbol
                if (current.isNYT) {
                    if (pos + 8 > bits.length()) {
                        throw new IllegalArgumentException(
                            "Invalid bitstream: incomplete 8-bit ASCII code after NYT at position " + pos
                        );
                    }

                    decodedChar = (char) Integer.parseInt(bits.substring(pos, pos + 8), 2);
                    pos += 8;
                } else {
                    decodedChar = current.symbol;
                }
            }

            decoded.append(decodedChar);
            charCount++;

            tree.update(decodedChar);

            System.out.printf(
                "After decoding character No %d, the decompressed stream is '%s'%n",
                charCount,
                decoded
            );
            System.out.print(tree.toDisplayString());
            System.out.println();
        }

        writeFile(decoded.toString(), outputFilePath);
        return decoded.toString();
    }

    private void writeFile(String content, String path) throws IOException {
        try (FileWriter fw = new FileWriter(path)) {
            fw.write(content);
        }
    }
}