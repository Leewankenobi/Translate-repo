package repl;

public final class ReplPackage {
    private ReplPackage() {}

    // go: repl.promptTemplate
    static final String PROMPT_TEMPLATE = "girb:%03d> ";

    // go: repl.New
    public static Repl new_(Input input, java.io.Writer output, Prompt prompt) {
        throw new Error("TODO: repl.New");
    }

    // go: repl.isEOFError
    static boolean isEOFError(Throwable err) {
        throw new Error("TODO: repl.isEOFError");
    }
}
