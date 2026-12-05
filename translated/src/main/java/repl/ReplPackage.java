package repl;

import interpreter.InterpreterPackage;
import object.SyntaxError;
import parser.ParserPackage;

public final class ReplPackage {
    private ReplPackage() {}

    // go: repl.promptTemplate
    static final String PROMPT_TEMPLATE = "girb:%03d> ";

    // go: repl.New
    public static Repl new_(Input input, java.io.Writer output, Prompt prompt) {
        repl_ r = new repl_();
        r.input = input;
        r.output = output;
        r.prompt = prompt;
        bufferedInterpreter buffered = new bufferedInterpreter();
        buffered.interpreter = InterpreterPackage.new_();
        r.interpreter = buffered;
        return r;
    }

    // go: repl.isEOFError
    static boolean isEOFError(Throwable err) {
        if (!(err instanceof SyntaxError syntaxError)) {
            return false;
        }
        return ParserPackage.isEOFError(syntaxError.underlyingError());
    }
}
