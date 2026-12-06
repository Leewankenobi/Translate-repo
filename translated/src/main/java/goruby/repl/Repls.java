package goruby.repl;

import goruby.interpreter.Interpreters;
import goruby.object.SyntaxError;
import goruby.parser.Parsers;
import java.io.Writer;

public final class Repls {
    private Repls() {}

    /** Returns a repl. */
    // go: repl.New
    public static Repl new_(Input input, Writer output, Prompt prompt) {
        Repl_ r = new Repl_();
        r.input = input;
        r.output = output;
        r.prompt = prompt;
        BufferedInterpreter interpreter = new BufferedInterpreter();
        interpreter.interpreter = Interpreters.new_();
        r.interpreter = interpreter;
        return r;
    }

    // go: repl.isEOFError
    static boolean isEOFError(Throwable err) {
        if (!(err instanceof SyntaxError syntaxError)) {
            return false;
        }
        return Parsers.isEOFError(syntaxError.underlyingError());
    }

    // go: repl.promptTemplate
    static final String promptTemplate = "girb:%03d> ";
}
