package repl;

// go: repl.Input
public interface Input {
    /** Returns the next line of input; end of input is an UncheckedIOException caused by EOFException. */
    String readline();
}
