import javax.swing.SwingUtilities;

public class AdaptiveHuffman {

    public static void main(String[] args) {
        openVisualizer();
    }

    private static void openVisualizer() {
        SwingUtilities.invokeLater(
            () -> new HuffmanTreeVisualizer().setVisible(true));
    }
}
