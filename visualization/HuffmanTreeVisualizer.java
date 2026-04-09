import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

public class HuffmanTreeVisualizer extends JFrame {

    private static final Color COL_BG        = new Color(18,  24,  38);
    private static final Color COL_PANEL     = new Color(30,  41,  59);
    private static final Color COL_NYT       = new Color(59, 130, 246);
    private static final Color COL_LEAF      = new Color(16, 185, 129);
    private static final Color COL_INTERNAL  = new Color(100,116, 139);
    private static final Color COL_HIGHLIGHT = new Color(239, 68,  68);
    private static final Color COL_EDGE      = new Color(71,  85, 105);
    private static final Color COL_TEXT      = Color.WHITE;
    private static final Color COL_BIT_LABEL = new Color(148,163,184);
    private static final Color COL_ACCENT    = new Color(59, 130, 246);

    private static final int NODE_R  = 24;
    private static final int WIN_W   = 1200;
    private static final int WIN_H   = 750;

    private static final int TOP_MARGIN  = 70;
    private static final int SIDE_MARGIN = 80;
    private static final int MIN_HSPACE  = 110;
    private static final int MIN_VSPACE  = 100;

    private TreeCanvas    treeCanvas;
    private JTextArea     streamArea;
    private JLabel        statusLabel;
    private JLabel        stepLabel;
    private JButton       nextButton;
    private JButton       playButton;
    private JSlider       speedSlider;
    private JTextField    inputField;
    private JRadioButton  encodeRadio;
    private JRadioButton  decodeRadio;

    private JLabel statOriginalBitsLabel;
    private JLabel statCompressedBitsLabel;
    private JLabel statOriginalBytesLabel;
    private JLabel statCompressedBytesLabel;
    private JLabel statRatioLabel;
    private JLabel statSavingLabel;
    

    private List<Character> inputQueue  = new ArrayList<>();
    private int             queueIndex  = 0;
    private HuffmanTree     tree        = null;
    private String          streamSoFar = "";
    private Set<Node>       highlighted = new HashSet<>();

    private Timer   autoTimer = null;
    private boolean playing   = false;
    private boolean encodingMode = true;

    private HuffmanTree decodeTree   = null;
    private int         decodeBitPos = 0;
    private String      decodeBits   = "";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(
            () -> new HuffmanTreeVisualizer().setVisible(true));
    }

    public HuffmanTreeVisualizer() {
        setTitle("Adaptive Huffman Tree Visualizer");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(WIN_W, WIN_H);
        setLocationRelativeTo(null);
        setBackground(COL_BG);
        setLayout(new BorderLayout(0, 0));

        add(buildTopBar(),     BorderLayout.NORTH);
        treeCanvas = new TreeCanvas();
        add(treeCanvas,        BorderLayout.CENTER);
        add(buildRightPanel(), BorderLayout.EAST);
        add(buildStatusBar(),  BorderLayout.SOUTH);

        drawTree();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        bar.setBackground(COL_PANEL);
        bar.setBorder(new EmptyBorder(4, 8, 4, 8));

        encodeRadio = styledRadio("Encoding", true);
        decodeRadio = styledRadio("Decoding", false);
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(encodeRadio);
        modeGroup.add(decodeRadio);
        encodeRadio.addActionListener(e -> encodingMode = true);
        decodeRadio.addActionListener(e -> encodingMode = false);

        JLabel modeLabel  = styledLabel("Mode:", Font.BOLD, 12);
        JLabel inputLabel = styledLabel("Input text / bit-stream:", Font.PLAIN, 12);

        inputField = new JTextField(30);
        inputField.setBackground(new Color(15, 23, 42));
        inputField.setForeground(Color.WHITE);
        inputField.setCaretColor(Color.WHITE);
        inputField.setFont(new Font("Monospaced", Font.PLAIN, 13));
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COL_ACCENT, 1),
                new EmptyBorder(4, 8, 4, 8)));

        JButton fileButton  = styledButton("Load File", new Color(71, 85, 105));
        fileButton.addActionListener(e -> loadFromFile());

        JButton loadButton  = styledButton("Start", new Color(16, 185, 129));
        loadButton.addActionListener(e -> loadInput());

        JButton resetButton = styledButton("Reset", new Color(239, 68, 68));
        resetButton.addActionListener(e -> resetAll());

        bar.add(modeLabel);
        bar.add(encodeRadio);
        bar.add(decodeRadio);
        bar.add(Box.createHorizontalStrut(12));
        bar.add(inputLabel);
        bar.add(inputField);
        bar.add(fileButton);
        bar.add(loadButton);
        bar.add(resetButton);

        return bar;
    }

    private JPanel buildRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(COL_PANEL);
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        panel.setPreferredSize(new Dimension(270, 0));

        JLabel streamTitle = styledLabel("Bit Stream / Decoded Text", Font.BOLD, 11);

        streamArea = new JTextArea();
        streamArea.setEditable(false);
        streamArea.setLineWrap(true);
        streamArea.setWrapStyleWord(false);
        streamArea.setBackground(new Color(15, 23, 42));
        streamArea.setForeground(new Color(74, 222, 128));
        streamArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        streamArea.setBorder(new EmptyBorder(6, 6, 6, 6));

        JScrollPane scroll = new JScrollPane(streamArea);
        scroll.setBorder(BorderFactory.createLineBorder(COL_EDGE));
        scroll.setPreferredSize(new Dimension(250, 180));

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setBackground(COL_PANEL);
        bottom.add(buildControlPanel(), BorderLayout.NORTH);
        bottom.add(buildStatsPanel(),   BorderLayout.CENTER);   
        bottom.add(buildLegend(),       BorderLayout.SOUTH);

        panel.add(streamTitle, BorderLayout.NORTH);
        panel.add(scroll,      BorderLayout.CENTER);
        panel.add(bottom,      BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 2, 3));
        panel.setBackground(COL_PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COL_EDGE),
                new EmptyBorder(8, 8, 8, 8)));

        Color titleColor  = new Color(148, 163, 184);
        Color valueColor  = Color.WHITE;
        Color goodColor   = new Color(74, 222, 128);   
        Color warnColor   = new Color(251, 191,  36);  

        JLabel title = styledLabel("Compression Stats", Font.BOLD, 11);
        title.setForeground(new Color(203, 213, 225));
        panel.add(title);

        panel.add(buildStatRow("Original (bits):",     titleColor));
        statOriginalBitsLabel = buildStatValueLabel("—", valueColor);
        panel.add(statOriginalBitsLabel);

        panel.add(buildStatRow("Compressed (bits):",   titleColor));
        statCompressedBitsLabel = buildStatValueLabel("—", valueColor);
        panel.add(statCompressedBitsLabel);

        panel.add(buildStatRow("Original (bytes):",    titleColor));
        statOriginalBytesLabel = buildStatValueLabel("—", valueColor);
        panel.add(statOriginalBytesLabel);

        panel.add(buildStatRow("Compressed (bytes):",  titleColor));
        statCompressedBytesLabel = buildStatValueLabel("—", valueColor);
        panel.add(statCompressedBytesLabel);

        panel.add(buildStatRow("Ratio (compressed/original):", titleColor));
        statRatioLabel = buildStatValueLabel("—", valueColor);
        panel.add(statRatioLabel);

        panel.add(buildStatRow("Space saving:",        titleColor));
        statSavingLabel = buildStatValueLabel("—", goodColor);
        panel.add(statSavingLabel);

        return panel;
    }

    private JLabel buildStatRow(String text, Color color) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(color);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
        return lbl;
    }

    private JLabel buildStatValueLabel(String text, Color color) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(color);
        lbl.setFont(new Font("Monospaced", Font.BOLD, 11));
        return lbl;
    }


    private void updateStats() {
        int charsProcessed = queueIndex;

        if (charsProcessed == 0 || !encodingMode) {
            String dash = "—";
            statOriginalBitsLabel.setText(dash);
            statCompressedBitsLabel.setText(dash);
            statOriginalBytesLabel.setText(dash);
            statCompressedBytesLabel.setText(dash);
            statRatioLabel.setText(dash);
            statSavingLabel.setText(dash);
            statSavingLabel.setForeground(new Color(74, 222, 128));
            return;
        }

        int originalBits    = charsProcessed * 8;
        int compressedBits  = streamSoFar.length();   

        double originalBytes   = originalBits  / 8.0;
        double compressedBytes = compressedBits / 8.0;

        double ratio   = originalBits > 0
                         ? (double) compressedBits / originalBits
                         : 1.0;
        double saving  = (1.0 - ratio) * 100.0;

        statOriginalBitsLabel.setText(originalBits + " bits");
        statCompressedBitsLabel.setText(compressedBits + " bits");
        statOriginalBytesLabel.setText(String.format("%.2f B", originalBytes));
        statCompressedBytesLabel.setText(String.format("%.2f B", compressedBytes));
        statRatioLabel.setText(String.format("%.3f", ratio));

        if (saving > 0) {
            statSavingLabel.setText(String.format("%.1f%% saved", saving));
            statSavingLabel.setForeground(new Color(74, 222, 128));   
        } else if (saving == 0) {
            statSavingLabel.setText("0.0% (no change)");
            statSavingLabel.setForeground(new Color(148, 163, 184));  
        } else {
            statSavingLabel.setText(String.format("%.1f%% overhead", -saving));
            statSavingLabel.setForeground(new Color(251, 191, 36));   
        }
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 6));
        panel.setBackground(COL_PANEL);
        panel.setBorder(new EmptyBorder(10, 0, 10, 0));

        stepLabel = styledLabel("Step: 0 / 0", Font.BOLD, 12);
        stepLabel.setForeground(new Color(148, 163, 184));

        nextButton = styledButton("▶  Next Character", new Color(16, 185, 129));
        nextButton.setEnabled(false);
        nextButton.addActionListener(e -> stepNext());

        playButton = styledButton("⏵  Auto Play", new Color(99, 102, 241));
        playButton.setEnabled(false);
        playButton.addActionListener(e -> togglePlay());

        JLabel speedLabel = styledLabel("Speed (slow ◄──► fast):", Font.PLAIN, 11);
        speedLabel.setForeground(new Color(148, 163, 184));

        speedSlider = new JSlider(1, 10, 5);
        speedSlider.setBackground(COL_PANEL);
        speedSlider.setForeground(Color.WHITE);

        panel.add(stepLabel);
        panel.add(nextButton);
        panel.add(playButton);
        panel.add(speedLabel);
        panel.add(speedSlider);

        return panel;
    }

    private JPanel buildLegend() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 2, 4));
        panel.setBackground(COL_PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COL_EDGE),
                new EmptyBorder(8, 8, 8, 8)));
        panel.add(legendItem(COL_NYT,       "NYT node"));
        panel.add(legendItem(COL_LEAF,      "Symbol leaf"));
        panel.add(legendItem(COL_INTERNAL,  "Internal node"));
        panel.add(legendItem(COL_HIGHLIGHT, "New / updated"));
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        bar.setBackground(new Color(15, 23, 42));
        statusLabel = styledLabel(
                "Ready — load text and press Start", Font.PLAIN, 12);
        statusLabel.setForeground(new Color(148, 163, 184));
        bar.add(statusLabel);
        return bar;
    }

    private void loadFromFile() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Select input file");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String content = new String(
                    Files.readAllBytes(fc.getSelectedFile().toPath())).trim();
                inputField.setText(content);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this,
                    "Cannot read file: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadInput() {
        String raw = inputField.getText().trim();
        if (raw.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter some text first.",
                    "Empty input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!encodingMode && !raw.matches("[01]+")) {
            JOptionPane.showMessageDialog(this,
                    "Decoding mode expects a bit-stream (only 0s and 1s).\n"
                  + "Switch to Encoding mode for plain text.",
                    "Invalid input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        resetAll();
        for (char c : raw.toCharArray()) inputQueue.add(c);

        tree         = new HuffmanTree();
        decodeTree   = null;
        decodeBitPos = 0;
        decodeBits   = "";

        nextButton.setEnabled(true);
        playButton.setEnabled(true);
        updateStepLabel();
        updateStats();                                        
        statusLabel.setText("Loaded " + inputQueue.size()
                + (encodingMode ? " characters." : " bits.")
                + " Press Next or Auto Play.");
        drawTree();
    }

    private void resetAll() {
        stopPlay();
        inputQueue.clear();
        queueIndex   = 0;
        tree         = null;
        decodeTree   = null;
        decodeBitPos = 0;
        decodeBits   = "";
        streamSoFar  = "";
        highlighted.clear();
        streamArea.setText("");
        nextButton.setEnabled(false);
        playButton.setEnabled(false);
        statusLabel.setText("Ready — load text and press Start");
        updateStepLabel();
        updateStats();                                        
        drawTree();
    }

    private void stepNext() {
        if (tree == null || queueIndex >= inputQueue.size()) {
            stopPlay();
            nextButton.setEnabled(false);
            playButton.setEnabled(false);
            statusLabel.setText("Done — all characters processed.");
            return;
        }

        highlighted.clear();
        if (encodingMode) stepEncode();
        else stepDecode();

        updateStepLabel();
        updateStats();                                        
        drawTree();

        if (queueIndex >= inputQueue.size()) {
            stopPlay();
            nextButton.setEnabled(false);
            playButton.setEnabled(false);
            statusLabel.setText("Done — all characters processed.");
        }
    }

    private void stepEncode() {
        char c = inputQueue.get(queueIndex++);
        Set<Node> before = new HashSet<>(tree.getAllNodes());

        String bits = !tree.contains(c)
                ? tree.getNYTCode() + Encoder.toBinary8(c)
                : tree.getCode(c);

        tree.update(c);

        for (Node n : tree.getAllNodes()) {
            if (!before.contains(n)) highlighted.add(n);
        }
        for (Node n : tree.getAllNodes()) {
            if (n.isLeaf() && !n.isNYT && n.symbol == c) {
                highlighted.add(n);
                break;
            }
        }

        streamSoFar += bits;
        streamArea.setText(streamSoFar);
        streamArea.setCaretPosition(streamSoFar.length());

        String disp = c == ' ' ? "SPACE" : c == '\n' ? "\\n" : String.valueOf(c);
        statusLabel.setText(String.format(
                "Encoded char %d '%s'  →  bits added: %s", queueIndex, disp, bits));
    }

    private void stepDecode() {
        if (decodeTree == null) {
            decodeTree = new HuffmanTree();
            decodeBits = "";
            for (char b : inputQueue) decodeBits += b;
            decodeBitPos = 0;
        }

        tree = decodeTree;

        if (decodeBitPos >= decodeBits.length()) {
            queueIndex = inputQueue.size();
            return;
        }

        Set<Node> before = new HashSet<>(decodeTree.getAllNodes());
        char c;

        if (decodeTree.getRoot().isNYT && decodeTree.getRoot().isLeaf()) {
            if (decodeBitPos + 8 > decodeBits.length()) {
                queueIndex = inputQueue.size();
                return;
            }
            c = (char) Integer.parseInt(
                    decodeBits.substring(decodeBitPos, decodeBitPos + 8), 2);
            decodeBitPos += 8;
        } else {
            Node cur = decodeTree.getRoot();
            while (!cur.isLeaf()) {
                if (decodeBitPos >= decodeBits.length()) {
                    queueIndex = inputQueue.size();
                    return;
                }
                cur = decodeBits.charAt(decodeBitPos++) == '0'
                        ? cur.left : cur.right;
            }

            if (cur.isNYT) {
                if (decodeBitPos + 8 > decodeBits.length()) {
                    queueIndex = inputQueue.size();
                    return;
                }
                c = (char) Integer.parseInt(
                        decodeBits.substring(decodeBitPos, decodeBitPos + 8), 2);
                decodeBitPos += 8;
            } else {
                c = cur.symbol;
            }
        }

        decodeTree.update(c);
        queueIndex++;

        for (Node n : decodeTree.getAllNodes()) {
            if (!before.contains(n)) highlighted.add(n);
        }
        for (Node n : decodeTree.getAllNodes()) {
            if (n.isLeaf() && !n.isNYT && n.symbol == c) {
                highlighted.add(n);
                break;
            }
        }

        streamSoFar += c;
        streamArea.setText(streamSoFar);
        streamArea.setCaretPosition(streamSoFar.length());

        String disp = c == ' ' ? "SPACE" : c == '\n' ? "\\n" : String.valueOf(c);
        statusLabel.setText(String.format(
                "Decoded char %d  →  '%s'", queueIndex, disp));
    }

    private void togglePlay() {
        if (playing) stopPlay();
        else startPlay();
    }

    private void startPlay() {
        playing = true;
        playButton.setText("⏸  Pause");
        long delayMs = 1100L - (speedSlider.getValue() * 100L);
        autoTimer = new Timer(true);
        autoTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> stepNext());
            }
        }, 0, delayMs);
    }

    private void stopPlay() {
        playing = false;
        playButton.setText("⏵  Auto Play");
        if (autoTimer != null) {
            autoTimer.cancel();
            autoTimer = null;
        }
    }

    private void drawTree() {
        treeCanvas.repaint();
    }

    private void updateStepLabel() {
        stepLabel.setText("Step: " + queueIndex + " / " + inputQueue.size());
    }

    private class TreeCanvas extends JPanel {
        TreeCanvas() {
            setBackground(COL_BG);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (tree == null || tree.getRoot() == null) {
                drawIdle(g2);
                return;
            }

            Map<Node, Point> pos = new HashMap<>();
            layoutTreeTidily(tree.getRoot(), pos, getWidth(), getHeight());

            for (Map.Entry<Node, Point> e : pos.entrySet()) {
                Node n = e.getKey();
                if (n.parent != null && pos.containsKey(n.parent)) {
                    drawEdge(g2, pos.get(n.parent), e.getValue(),
                             n.parent.left == n ? "0" : "1");
                }
            }

            for (Map.Entry<Node, Point> e : pos.entrySet()) {
                drawNode(g2, e.getKey(), e.getValue());
            }
        }

        private void drawIdle(Graphics2D g2) {
            g2.setColor(new Color(71, 85, 105));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
            String msg = "Enter text above and press Start to begin";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg,
                (getWidth()  - fm.stringWidth(msg)) / 2,
                (getHeight() + fm.getAscent())       / 2);
        }

        private void drawEdge(Graphics2D g2, Point from, Point to, String bit) {
            g2.setColor(COL_EDGE);
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawLine(from.x, from.y, to.x, to.y);

            int mx = (from.x + to.x) / 2;
            int my = (from.y + to.y) / 2;

            g2.setColor(COL_BIT_LABEL);
            g2.setFont(new Font("Monospaced", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(bit, mx - fm.stringWidth(bit) / 2, my - 3);
        }

        private void drawNode(Graphics2D g2, Node n, Point p) {
            boolean hi = highlighted.contains(n);
            Color fill = hi          ? COL_HIGHLIGHT
                       : n.isNYT     ? COL_NYT
                       : n.isLeaf()  ? COL_LEAF
                       :               COL_INTERNAL;

            if (hi) {
                g2.setColor(new Color(fill.getRed(), fill.getGreen(),
                                      fill.getBlue(), 60));
                int gr = NODE_R + 8;
                g2.fillOval(p.x - gr, p.y - gr, gr * 2, gr * 2);
            }

            g2.setColor(fill);
            g2.fillOval(p.x - NODE_R, p.y - NODE_R, NODE_R * 2, NODE_R * 2);

            g2.setColor(hi ? Color.WHITE : new Color(255, 255, 255, 60));
            g2.setStroke(new BasicStroke(hi ? 2.2f : 1.2f));
            g2.drawOval(p.x - NODE_R, p.y - NODE_R, NODE_R * 2, NODE_R * 2);

            g2.setColor(COL_TEXT);
            FontMetrics fm;

            if (n.isNYT) {
                g2.setFont(new Font("Monospaced", Font.BOLD, 11));
                fm = g2.getFontMetrics();
                g2.drawString("NYT", p.x - fm.stringWidth("NYT") / 2, p.y - 1);

                g2.setFont(new Font("Monospaced", Font.PLAIN, 9));
                fm = g2.getFontMetrics();
                String bot = "w=" + n.count;
                g2.drawString(bot, p.x - fm.stringWidth(bot) / 2, p.y + 11);

            } else if (n.isLeaf()) {
                String sym = n.symbol == ' '  ? "SP"
                           : n.symbol == '\n' ? "NL"
                           : String.valueOf(n.symbol);

                g2.setFont(new Font("Monospaced", Font.BOLD, 13));
                fm = g2.getFontMetrics();
                g2.drawString(sym, p.x - fm.stringWidth(sym) / 2, p.y - 1);

                g2.setFont(new Font("Monospaced", Font.PLAIN, 9));
                fm = g2.getFontMetrics();
                String bot = "w=" + n.count;
                g2.drawString(bot, p.x - fm.stringWidth(bot) / 2, p.y + 11);

            } else {
                g2.setFont(new Font("Monospaced", Font.BOLD, 11));
                fm = g2.getFontMetrics();
                String lbl = "w=" + n.count;
                g2.drawString(lbl, p.x - fm.stringWidth(lbl) / 2, p.y + 4);
            }

            g2.setColor(new Color(200, 200, 200, 120));
            g2.setFont(new Font("Monospaced", Font.PLAIN, 7));
            g2.drawString("#" + n.order, p.x + NODE_R - 14, p.y - NODE_R + 9);
        }
    }

    private void layoutTreeTidily(Node root, Map<Node, Point> pos, int canvasW, int canvasH) {
        if (root == null) return;

        Map<Node, Integer> leafX = new HashMap<>();
        int leafCount = Math.max(1, countLeaves(root));
        int depth = Math.max(1, treeDepth(root));

        int usableW = Math.max(200, canvasW - 2 * SIDE_MARGIN);
        int usableH = Math.max(200, canvasH - 2 * TOP_MARGIN);

        int hSpace = Math.max(MIN_HSPACE, usableW / leafCount);
        int vSpace = Math.max(MIN_VSPACE, usableH / depth);

        int[] nextLeafX = {SIDE_MARGIN + hSpace / 2};

        assignLeafPositions(root, leafX, nextLeafX, hSpace);
        assignAllPositions(root, 0, leafX, pos, vSpace);
    }

    private void assignLeafPositions(Node node, Map<Node, Integer> leafX, int[] nextLeafX, int hSpace) {
        if (node == null) return;

        if (node.left == null && node.right == null) {
            leafX.put(node, nextLeafX[0]);
            nextLeafX[0] += hSpace;
            return;
        }

        assignLeafPositions(node.left, leafX, nextLeafX, hSpace);
        assignLeafPositions(node.right, leafX, nextLeafX, hSpace);
    }

    private int assignAllPositions(Node node, int depth, Map<Node, Integer> leafX,
                                   Map<Node, Point> pos, int vSpace) {
        if (node == null) return 0;

        int y = TOP_MARGIN + depth * vSpace;

        if (node.left == null && node.right == null) {
            int x = leafX.get(node);
            pos.put(node, new Point(x, y));
            return x;
        }

        int leftX;
        int rightX;

        if (node.left != null) {
            leftX = assignAllPositions(node.left, depth + 1, leafX, pos, vSpace);
        } else {
            leftX = assignAllPositions(node.right, depth + 1, leafX, pos, vSpace);
        }

        if (node.right != null) {
            rightX = assignAllPositions(node.right, depth + 1, leafX, pos, vSpace);
        } else {
            rightX = leftX;
        }

        int x = (leftX + rightX) / 2;
        pos.put(node, new Point(x, y));
        return x;
    }

    private int treeDepth(Node n) {
        if (n == null) return 0;
        return 1 + Math.max(treeDepth(n.left), treeDepth(n.right));
    }

    private int countLeaves(Node n) {
        if (n == null) return 0;
        if (n.left == null && n.right == null) return 1;
        return countLeaves(n.left) + countLeaves(n.right);
    }

    private JButton styledButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        return btn;
    }

    private JLabel styledLabel(String text, int style, int size) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(Color.WHITE);
        lbl.setFont(new Font("SansSerif", style, size));
        return lbl;
    }

    private JRadioButton styledRadio(String text, boolean selected) {
        JRadioButton rb = new JRadioButton(text, selected);
        rb.setBackground(COL_PANEL);
        rb.setForeground(Color.WHITE);
        rb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        rb.setFocusPainted(false);
        return rb;
    }

    private JPanel legendItem(Color color, String label) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setBackground(COL_PANEL);

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, 0, 14, 14);
            }
        };

        dot.setPreferredSize(new Dimension(14, 14));
        dot.setOpaque(false);

        JLabel lbl = styledLabel(label, Font.PLAIN, 11);
        lbl.setForeground(new Color(148, 163, 184));

        row.add(dot);
        row.add(lbl);
        return row;
    }
}