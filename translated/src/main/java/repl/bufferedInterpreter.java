package repl;

// go: repl.bufferedInterpreter
final class bufferedInterpreter {
    interpreter.Interpreter interpreter;
    String buffer = "";
    int linecount;

    // go: repl.bufferedInterpreter.interpretLine
    void interpretLine(String line, java.io.Writer out) {
        // fmt.Fprintf ignores write errors in Go; here a failed write is surfaced as an unchecked exception.
        java.util.function.Consumer<String> write = text -> {
            try {
                out.write(text);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        };
        buffer += line;
        object.RubyObject evaluated;
        try {
            evaluated = interpreter.interpret("(irb)", preserveLineCount(buffer));
        } catch (RuntimeException err) {
            if (ReplPackage.isEOFError(err)) {
                buffer += "\n";
                return;
            }
            // errors.Cause(err).Error(): innermost cause, printed through its toString() (Error text).
            Throwable cause = err;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            write.accept(cause + "\n");
            buffer = "";
            return;
        }

        if (evaluated != null) {
            write.accept("=> " + evaluated.inspect() + "\n");
        }
        buffer = "";
    }

    // go: repl.bufferedInterpreter.preserveLineCount
    String preserveLineCount(String input) {
        return "\n".repeat(linecount) + input;
    }

    // go: repl.bufferedInterpreter.getLines
    void getLines(String input) {
        // limit -1 keeps trailing empty strings, like Go's strings.Split.
        linecount = linecount + input.split("\n", -1).length;
    }
}
