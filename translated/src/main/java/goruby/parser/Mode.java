package goruby.parser;

/**
 * A Mode value is a set of flags (or 0). They control the amount of source code parsed and other optional parser
 * functionality.
 */
// go: parser.Mode
public record Mode(int bits) {
    /** parse comments and add them to AST */
    // go: parser.ParseComments
    public static final Mode ParseComments = new Mode(1);
    /** print a trace of parsed productions */
    // go: parser.Trace
    public static final Mode Trace = new Mode(2);
    /** report all errors (not just the first 10 on different lines) */
    // go: parser.AllErrors
    public static final Mode AllErrors = new Mode(4);
}
