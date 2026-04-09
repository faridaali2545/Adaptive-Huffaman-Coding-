import java.io.IOException;
import java.util.Scanner;

public class AdaptiveHuffmanTest {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Choose operation:");
        System.out.println("1. Encode");
        System.out.println("2. Decode");
        System.out.print("Enter choice (1 or 2): ");

        String choice = scanner.nextLine().trim();

        try {
            if (choice.equals("1")) {
                runEncode(scanner);
            } else if (choice.equals("2")) {
                runDecode(scanner);
            } else {
                System.out.println("Invalid choice.");
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }

        scanner.close();
    }

    private static void runEncode(Scanner scanner) throws IOException {
        System.out.print("Enter plain text to encode: ");
        String input = scanner.nextLine();

        Encoder encoder = new Encoder();
        String encoded = encoder.encode(input, "encoded_output.txt");

        System.out.println("\n========== ENCODING RESULT ==========");
        System.out.println("Original text      : " + input);
        System.out.println("Encoded bitstream  : " + encoded);
        System.out.println("Original size      : " + encoder.getOriginalBits() + " bits (" 
                + encoder.getOriginalBytes() + " bytes)");
        System.out.println("Compressed size    : " + encoder.getCompressedBits() + " bits (" 
                + encoder.getCompressedBytes() + " bytes)");
        System.out.printf("Compression ratio  : %.2f%%%n", encoder.getCompressionRatio());
        System.out.println("Saved to file      : encoded_output.txt");
    }

    private static void runDecode(Scanner scanner) throws IOException {
        System.out.print("Enter bitstream to decode: ");
        String bitstream = scanner.nextLine().trim();

        Decoder decoder = new Decoder();
        String decoded = decoder.decode(bitstream, "decoded_output.txt");

        System.out.println("\n========== DECODING RESULT ==========");
        System.out.println("Encoded bitstream  : " + bitstream);
        System.out.println("Decoded text       : " + decoded);
        System.out.println("Saved to file      : decoded_output.txt");
    }
}