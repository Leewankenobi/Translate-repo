package repl;

// go: repl.repl
final class repl_ implements Repl {
    Input input;
    java.io.Writer output;
    Prompt prompt;
    bufferedInterpreter interpreter;

    // go: repl.repl.Start
    @Override
    public void start() {
        throw new Error("TODO: repl.repl.Start");
    }
}
