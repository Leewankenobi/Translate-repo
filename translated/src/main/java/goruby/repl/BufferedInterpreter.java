package goruby.repl;

import goruby.object.RubyObject;
import java.io.IOException;
import java.io.Writer;

/** Provides a buffered evaluator. */
// go: repl.bufferedInterpreter
final class BufferedInterpreter {
    goruby.interpreter.Interpreter interpreter;
    String buffer = "";
    int linecount = 0;

    /** Evaluates the next line from the input and writes the results to out. */
    // go: repl.bufferedInterpreter.interpretLine
    void interpretLine(String line, Writer out) throws IOException {
        buffer += line;
        RubyObject evaluated;
        try {
            evaluated = interpreter.interpret("(irb)", preserveLineCount(buffer));
        } catch (IOException | RuntimeException err) {
            // Stub errors (UnsupportedOperationException) are not Go errors; let them surface.
            if (err instanceof UnsupportedOperationException) {
                throw err;
            }
            if (Repls.isEOFError(err)) {
                buffer += "\n";
                return;
            }
            Throwable cause = err;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            out.write(cause.getMessage() + "\n");
            buffer = "";
            return;
        }

        if (evaluated != null) {
            out.write("=> " + evaluated.inspect() + "\n");
        }
        buffer = "";
    }

    // go: repl.bufferedInterpreter.preserveLineCount
    String preserveLineCount(String input) {
        return "\n".repeat(linecount) + input;
    }

    // go: repl.bufferedInterpreter.getLines
    void getLines(String input) {
        linecount = linecount + input.split("\n", -1).length;
    }
}
