import java.io.FileWriter;
import java.io.IOException;

public class Encoder {

    private final HuffmanTree   tree;
    private final StringBuilder stream;
    private int charCount;
    private int originalBits;
    private int compressedBits;

    public Encoder() {
        tree  = new HuffmanTree();
        stream = new StringBuilder();
    }

    public HuffmanTree getTree()            { return tree; }
    public String      getEncodedStream()   { return stream.toString(); }
    public int         getOriginalBits()    { return originalBits; }
    public int         getCompressedBits()  { return compressedBits; }
    public int         getOriginalBytes()   { return originalBits / 8; }
    public int         getCompressedBytes() { return (compressedBits + 7) / 8; }
    public double      getCompressionRatio(){ return originalBits == 0 ? 0.0
                                               : compressedBits * 100.0 / originalBits; }

    public String encode(String text, String outputFilePath) throws IOException {
        stream.setLength(0);
        charCount = originalBits = compressedBits = 0;

        for (char c : text.toCharArray()) {
            originalBits += 8;
            encodeCharacter(c);
        }

        try (FileWriter fw = new FileWriter(outputFilePath)) {
            fw.write(stream.toString());
        }
        return stream.toString();
    }

    private void encodeCharacter(char c) {
        charCount++;

        String bits = !tree.contains(c)
                ? tree.getNYTCode() + toBinary8(c)   // new symbol
                : tree.getCode(c);                   // known symbol

        stream.append(bits);
        compressedBits += bits.length();

        tree.update(c);

        System.out.printf(
            "After encoding character No %d, the compressed stream is '%s'%n",
            charCount, stream.toString());
        System.out.print(tree.toDisplayString());
        System.out.println();
    }

    public static String toBinary8(char c) {
        String b = Integer.toBinaryString(c);
        while (b.length() < 8) b = "0" + b;
        return b;
    }
}
