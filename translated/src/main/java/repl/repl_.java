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
        prompt_ p = new prompt_();
        prompt.setPrompt(p.prompt());
        while (true) {
            // Read a line
            String line;
            try {
                line = input.readline();
            } catch (java.io.UncheckedIOException err) {
                // io.EOF: the repl exits normally. Any other read error is returned (thrown here).
                if (err.getCause() instanceof java.io.EOFException) {
                    break;
                }
                throw err;
            }

            interpreter.interpretLine(line, output);
            prompt.setPrompt(p.prompt());
        }
    }
}
