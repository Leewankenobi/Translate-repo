package parser;

import ast.Expression;
import ast.Program;
import java.util.List;
import java.util.Map;

/** Package-level declarations of Go package parser. */
public final class ParserPackage {
    private ParserPackage() {}

    // go: parser._#parser/error.go:13
    private static Throwable _blank13 = null;

    // go: parser._#parser/error.go:16
    private static Throwable _blank16 = null;

    // go: parser.NewErrors
    public static Errors newErrors(String context, Throwable... errors) {
        Errors e = new Errors();
        e.context = context;
        e.errors = new java.util.ArrayList<>(java.util.Arrays.asList(errors));
        return e;
    }

    // go: parser.IsEOFError
    public static boolean isEOFError(Throwable err) {
        if (err instanceof Errors errors) {
            for (Throwable e : errors.errors) {
                if (isEOFError(e)) {
                    return true;
                }
            }
        }

        Throwable cause = err;
        while (cause != null && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (!(cause instanceof unexpectedTokenError tokenErr)) {
            return false;
        }
        return tokenErr.actualToken == token.TokenPackage.EOF;
    }

    // go: parser.IsEOFInsteadOfNewlineError
    public static boolean isEOFInsteadOfNewlineError(Throwable err) {
        if (!isEOFError(err)) {
            return false;
        }

        if (err instanceof Errors errors) {
            for (Throwable e : errors.errors) {
                if (isEOFInsteadOfNewlineError(e)) {
                    return true;
                }
            }
        }

        Throwable cause = err;
        while (cause != null && cause.getCause() != null) {
            cause = cause.getCause();
        }
        unexpectedTokenError tokenErr = (unexpectedTokenError) cause;

        for (int expectedToken : tokenErr.expectedTokens) {
            if (expectedToken == token.TokenPackage.NEWLINE) {
                return true;
            }
        }

        return false;
    }

    // go: parser.readSource
    static byte[] readSource(String filename, Object src) {
        if (src != null) {
            try {
                if (src instanceof String s) {
                    return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                } else if (src instanceof byte[] b) {
                    return b;
                } else if (src instanceof java.io.ByteArrayOutputStream buf) {
                    // is already available in []byte form
                    return buf.toByteArray();
                } else if (src instanceof java.io.InputStream in) {
                    return in.readAllBytes();
                } else if (src instanceof java.io.Reader r) {
                    java.io.StringWriter w = new java.io.StringWriter();
                    r.transferTo(w);
                    return w.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                }
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            throw new RuntimeException("invalid source");
        }
        try {
            return java.nio.file.Files.readAllBytes(java.nio.file.Path.of(filename));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    // go: parser.ParseComments
    public static final int PARSE_COMMENTS = 1 << 0; // parse comments and add them to AST

    // go: parser.Trace
    public static final int TRACE = 1 << 1; // print a trace of parsed productions

    // go: parser.AllErrors
    public static final int ALL_ERRORS = 1 << 2; // report all errors (not just the first 10 on different lines)

    // go: parser.parseModes
    static Map<String, Integer> parseModes = Map.of(
            "ParseComments", PARSE_COMMENTS,
            "Trace", TRACE,
            "AllErrors", ALL_ERRORS);

    // go: parser.ParseFile
    public static Program parseFile(go.token.FileSet fset, String filename, Object src, int mode) {
        if (fset == null) {
            throw new IllegalStateException("parser.ParseFile: no token.FileSet provided (fset == nil)");
        }

        // get source
        byte[] text = readSource(filename, src);

        parser p = new parser();
        p.init(fset, filename, text, mode);

        return p.parseProgram();
    }

    // go: parser.ParseExprFrom
    public static Expression parseExprFrom(go.token.FileSet fset, String filename, Object src, int mode) {
        if (fset == null) {
            throw new IllegalStateException("parser.ParseExprFrom: no token.FileSet provided (fset == nil)");
        }

        // get source
        byte[] text = readSource(filename, src);

        parser p = new parser();
        p.init(fset, filename, text, mode);

        Program program = p.parseProgram();

        if (program.statements == null || program.statements.isEmpty()) {
            throw new RuntimeException("source did not contain any expressions to parse");
        }

        for (ast.Statement stmt : program.statements) {
            if (stmt instanceof ast.ExpressionStatement exprStmt) {
                return exprStmt.expression;
            }
        }

        throw new RuntimeException("source only contains statements");
    }

    // go: parser.ParseExpr
    public static Expression parseExpr(String x) {
        return parseExprFrom(new go.token.FileSet(), "", x.getBytes(java.nio.charset.StandardCharsets.UTF_8), 0);
    }

    /** Blank iota placeholder: keeps the iota chain starting at 0. */
    // go: parser._#parser/parser.go:17
    private static final int _blank17 = 0;

    // go: parser.precLowest
    static final int PREC_LOWEST = _blank17 + 1;

    // go: parser.precBlockDo
    static final int PREC_BLOCK_DO = PREC_LOWEST + 1;

    // go: parser.precBlockBraces
    static final int PREC_BLOCK_BRACES = PREC_BLOCK_DO + 1;

    // go: parser.precIfUnless
    static final int PREC_IF_UNLESS = PREC_BLOCK_BRACES + 1;

    // go: parser.precAssignment
    static final int PREC_ASSIGNMENT = PREC_IF_UNLESS + 1;

    // go: parser.precTenary
    static final int PREC_TENARY = PREC_ASSIGNMENT + 1;

    // go: parser.precLogicalOr
    static final int PREC_LOGICAL_OR = PREC_TENARY + 1;

    // go: parser.precLogicalAnd
    static final int PREC_LOGICAL_AND = PREC_LOGICAL_OR + 1;

    // go: parser.precEquals
    static final int PREC_EQUALS = PREC_LOGICAL_AND + 1;

    // go: parser.precLessGreater
    static final int PREC_LESS_GREATER = PREC_EQUALS + 1;

    // go: parser.precOr
    static final int PREC_OR = PREC_LESS_GREATER + 1;

    // go: parser.precAnd
    static final int PREC_AND = PREC_OR + 1;

    // go: parser.precShift
    static final int PREC_SHIFT = PREC_AND + 1;

    // go: parser.precSum
    static final int PREC_SUM = PREC_SHIFT + 1;

    // go: parser.precProduct
    static final int PREC_PRODUCT = PREC_SUM + 1;

    // go: parser.precPrefix
    static final int PREC_PREFIX = PREC_PRODUCT + 1;

    // go: parser.precCallArg
    static final int PREC_CALL_ARG = PREC_PREFIX + 1;

    // go: parser.precCall
    static final int PREC_CALL = PREC_CALL_ARG + 1;

    // go: parser.precIndex
    static final int PREC_INDEX = PREC_CALL + 1;

    // go: parser.precScope
    static final int PREC_SCOPE = PREC_INDEX + 1;

    // go: parser.precCapture
    static final int PREC_CAPTURE = PREC_SCOPE + 1;

    // go: parser.precSymbol
    static final int PREC_SYMBOL = PREC_CAPTURE + 1;

    // go: parser.precHighest
    static final int PREC_HIGHEST = PREC_SYMBOL + 1;

    // go: parser.precedences
    static Map<Integer, Integer> precedences = Map.ofEntries(
            Map.entry(token.TokenPackage.IF, PREC_IF_UNLESS),
            Map.entry(token.TokenPackage.UNLESS, PREC_IF_UNLESS),
            Map.entry(token.TokenPackage.EQ, PREC_EQUALS),
            Map.entry(token.TokenPackage.NOTEQ, PREC_EQUALS),
            Map.entry(token.TokenPackage.SPACESHIP, PREC_EQUALS),
            Map.entry(token.TokenPackage.LSHIFT, PREC_SHIFT),
            Map.entry(token.TokenPackage.QMARK, PREC_TENARY),
            Map.entry(token.TokenPackage.COLON, PREC_TENARY),
            Map.entry(token.TokenPackage.LT, PREC_LESS_GREATER),
            Map.entry(token.TokenPackage.GT, PREC_LESS_GREATER),
            Map.entry(token.TokenPackage.LTE, PREC_LESS_GREATER),
            Map.entry(token.TokenPackage.GTE, PREC_LESS_GREATER),
            Map.entry(token.TokenPackage.PLUS, PREC_SUM),
            Map.entry(token.TokenPackage.MINUS, PREC_SUM),
            Map.entry(token.TokenPackage.SLASH, PREC_PRODUCT),
            Map.entry(token.TokenPackage.ASTERISK, PREC_PRODUCT),
            Map.entry(token.TokenPackage.MODULO, PREC_PRODUCT),
            Map.entry(token.TokenPackage.ASSIGN, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.ADDASSIGN, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.SUBASSIGN, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.MULASSIGN, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.DIVASSIGN, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.MODASSIGN, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.COMMA, PREC_ASSIGNMENT),
            Map.entry(token.TokenPackage.LPAREN, PREC_CALL),
            Map.entry(token.TokenPackage.DOT, PREC_CALL),
            Map.entry(token.TokenPackage.IDENT, PREC_CALL_ARG),
            Map.entry(token.TokenPackage.CONST, PREC_CALL_ARG),
            Map.entry(token.TokenPackage.GLOBAL, PREC_CALL_ARG),
            Map.entry(token.TokenPackage.INT, PREC_CALL_ARG),
            Map.entry(token.TokenPackage.STRING, PREC_CALL_ARG),
            Map.entry(token.TokenPackage.SELF, PREC_CALL_ARG),
            Map.entry(token.TokenPackage.LBRACKET, PREC_INDEX),
            Map.entry(token.TokenPackage.LBRACE, PREC_BLOCK_BRACES),
            Map.entry(token.TokenPackage.DO, PREC_BLOCK_DO),
            Map.entry(token.TokenPackage.SCOPE, PREC_SCOPE),
            Map.entry(token.TokenPackage.SYMBEG, PREC_SYMBOL),
            Map.entry(token.TokenPackage.THEN, PREC_HIGHEST),
            Map.entry(token.TokenPackage.NEWLINE, PREC_HIGHEST),
            Map.entry(token.TokenPackage.PIPE, PREC_OR),
            Map.entry(token.TokenPackage.AND, PREC_AND),
            Map.entry(token.TokenPackage.LOGICALOR, PREC_LOGICAL_OR),
            Map.entry(token.TokenPackage.LOGICALAND, PREC_LOGICAL_AND),
            Map.entry(token.TokenPackage.CAPTURE, PREC_CAPTURE));

    // go: parser.tokensNotPossibleInCallArgs
    static List<Integer> tokensNotPossibleInCallArgs = List.of(
            token.TokenPackage.ASSIGN,
            token.TokenPackage.LT,
            token.TokenPackage.LTE,
            token.TokenPackage.GT,
            token.TokenPackage.GTE,
            token.TokenPackage.SPACESHIP,
            token.TokenPackage.LSHIFT,
            token.TokenPackage.EQ,
            token.TokenPackage.NOTEQ,
            token.TokenPackage.IF,
            token.TokenPackage.UNLESS,
            token.TokenPackage.COLON,
            token.TokenPackage.RBRACKET,
            token.TokenPackage.COMMA);

    // go: parser.defaultExpressionTerminators
    static List<Integer> defaultExpressionTerminators = List.of(token.TokenPackage.SEMICOLON, token.TokenPackage.NEWLINE);

    // go: parser.integerLiteralReplacer
    static java.util.function.UnaryOperator<String> integerLiteralReplacer = buildIntegerLiteralReplacer();

    private static java.util.function.UnaryOperator<String> buildIntegerLiteralReplacer() {
        return s -> s.replace("_", "");
    }

    // go: parser.trace
    static parser trace(parser p, String msg) {
        p.printTrace(msg, "(");
        p.indent++;
        return p;
    }

    // go: parser.un
    static void un(parser p) {
        p.indent--;
        p.printTrace(")");
    }

    // go: parser.precedenceForToken
    static int precedenceForToken(int t) {
        return precedences.getOrDefault(t, PREC_LOWEST);
    }
}
