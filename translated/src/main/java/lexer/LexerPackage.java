package lexer;

/** Package-level declarations of Go package lexer. */
public final class LexerPackage {
    private LexerPackage() {}

    // go: lexer.eof
    static final int EOF = -1;

    // go: lexer.operatorCharacters
    static final String OPERATOR_CHARACTERS = "+-!*/%&<>=,;#.:(){}[]|@?$";

    /** The entrypoint the Lexer uses to start processing the input. */
    // go: lexer.LexStartFn
    public static StateFn lexStartFn = LexerPackage::startLexer;

    // go: lexer.New
    public static Lexer new_(String input) {
        throw new Error("TODO: lexer.New");
    }

    // go: lexer.startLexer
    static StateFn startLexer(Lexer l) {
        throw new Error("TODO: lexer.startLexer");
    }

    // go: lexer.lexIdentifier
    static StateFn lexIdentifier(Lexer l) {
        throw new Error("TODO: lexer.lexIdentifier");
    }

    // go: lexer.lexDigit
    static StateFn lexDigit(Lexer l) {
        throw new Error("TODO: lexer.lexDigit");
    }

    // go: lexer.lexSingleQuoteString
    static StateFn lexSingleQuoteString(Lexer l) {
        throw new Error("TODO: lexer.lexSingleQuoteString");
    }

    // go: lexer.lexCharacterLiteral
    static StateFn lexCharacterLiteral(Lexer l) {
        throw new Error("TODO: lexer.lexCharacterLiteral");
    }

    // go: lexer.lexString
    static StateFn lexString(Lexer l) {
        throw new Error("TODO: lexer.lexString");
    }

    // go: lexer.lexGlobal
    static StateFn lexGlobal(Lexer l) {
        throw new Error("TODO: lexer.lexGlobal");
    }

    // go: lexer.commentLexer
    static StateFn commentLexer(Lexer l) {
        throw new Error("TODO: lexer.commentLexer");
    }

    // go: lexer.isWhitespace
    static boolean isWhitespace(int r) {
        throw new Error("TODO: lexer.isWhitespace");
    }

    // go: lexer.isLetter
    static boolean isLetter(int r) {
        throw new Error("TODO: lexer.isLetter");
    }

    // go: lexer.isDigit
    static boolean isDigit(int r) {
        throw new Error("TODO: lexer.isDigit");
    }

    // go: lexer.isDigitOrUnderscore
    static boolean isDigitOrUnderscore(int r) {
        throw new Error("TODO: lexer.isDigitOrUnderscore");
    }

    // go: lexer.isExpressionDelimiter
    static boolean isExpressionDelimiter(int r) {
        throw new Error("TODO: lexer.isExpressionDelimiter");
    }
}
