mkdir -p out
javac src/*.java visualization/*.java -d out

# Run
java -cp out AdaptiveHuffman
