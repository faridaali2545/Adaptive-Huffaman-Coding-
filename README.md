# Adaptive Huffman Coding

A Java implementation of the **Adaptive Huffman Coding** algorithm for lossless data compression. Unlike static Huffman coding, this approach builds the Huffman tree dynamically as data is processed — no pre-pass over the input is needed.

## 📁 Project Structure
src/
├── AdaptiveHuffman.java   # Main entry point
├── Encoder.java           # Encodes input using adaptive Huffman
├── Decoder.java           # Decodes compressed data
├── HuffmanTree.java       # Dynamic Huffman tree logic
└── Node.java              # Tree node representation
test/
└── AdaptiveHuffmanTest.java  # Unit tests

## 🚀 How to Run

**Compile:**
```bash
javac -d out src/*.java
```

**Run:**
```bash
java -cp out AdaptiveHuffman
```

Or use the provided script:
```bash
bash compile_and_run.sh
```

## 🧠 How It Works

1. The encoder and decoder both start with an empty tree.
2. As each symbol is read, the tree is updated dynamically.
3. The **NYT (Not Yet Transmitted)** node handles new symbols.
4. The tree rebalances itself to maintain the sibling property after each update.

## 🛠️ Requirements

- Java 8 or higher
