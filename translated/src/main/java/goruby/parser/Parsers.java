package goruby.parser;

import goruby.ast.Expression;
import goruby.ast.ExpressionStatement;
import goruby.ast.Program;
import goruby.ast.Statement;
import goruby.gotoken.FileSet;
import goruby.token.Type;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/** Package-level functions and variables of Go package parser. */
public final class Parsers {
    private Parsers() {}

    // go: parser._#parser/error.go:13
    // (no counterpart: Go's `var _ error = &unexpectedTokenError{}` interface check; Java's `extends RuntimeException` enforces it)

    // go: parser._#parser/error.go:16
    // (no counterpart: Go's `var _ error = &Errors{}` interface check; Java's `extends RuntimeException` enforces it)

    /** NewErrors returns a composite Error object wrapping multiple errors into one. */
    // go: parser.NewErrors
    public static Errors newErrors(String context, Throwable... errors) {
        Errors e = new Errors();
        e.context = context;
        e.errors = new ArrayList<>(Arrays.asList(errors));
        return e;
    }

    private static Throwable cause(Throwable err) {
        while (err != null && err.getCause() != null) {
            err = err.getCause();
        }
        return err;
    }

    /** IsEOFError returns true if err represents an unexpectedTokenError with its actual token type set to token.EOF. */
    // go: parser.IsEOFError
    public static boolean isEOFError(Throwable err) {
        if (err instanceof Errors errors) {
            for (Throwable e : errors.errors) {
                if (isEOFError(e)) {
                    return true;
                }
            }
        }

        return cause(err) instanceof UnexpectedTokenError tokenErr && tokenErr.actualToken == Type.EOF;
    }

    /** IsEOFInsteadOfNewlineError: like IsEOFError and the expected token types include token.NEWLINE. */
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

        // Go's unchecked type assertion panics when the cause is not an unexpectedTokenError; the cast does the same
        UnexpectedTokenError tokenErr = (UnexpectedTokenError) cause(err);

        return tokenErr.expectedTokens.contains(Type.NEWLINE);
    }

    // go: parser.readSource
    static byte[] readSource(String filename, Object src) throws IOException {
        if (src != null) {
            if (src instanceof String s) {
                return s.getBytes(StandardCharsets.UTF_8);
            }
            if (src instanceof byte[] b) {
                return b;
            }
            if (src instanceof ByteArrayOutputStream buf) {
                // is a writer, but src is already available in byte[] form
                return buf.toByteArray();
            }
            if (src instanceof InputStream in) {
                return in.readAllBytes();
            }
            if (src instanceof Reader r) {
                StringWriter w = new StringWriter();
                r.transferTo(w);
                return w.toString().getBytes(StandardCharsets.UTF_8);
            }
            throw new IllegalStateException("invalid source");
        }
        return Files.readAllBytes(Path.of(filename));
    }

    // go: parser.parseModes
    static final Map<String, Mode> parseModes = Map.of(
            "ParseComments", Mode.ParseComments,
            "Trace", Mode.Trace,
            "AllErrors", Mode.AllErrors);

    /** ParseFile parses the source code of a single Ruby source file and returns the corresponding ast.Program node. */
    // go: parser.ParseFile
    public static Program parseFile(FileSet fset, String filename, Object src, Mode mode) throws IOException {
        if (fset == null) {
            throw new IllegalStateException("parser.ParseFile: no token.FileSet provided (fset == nil)");
        }

        // get source
        byte[] text = readSource(filename, src);

        Parser p = new Parser();
        p.init(fset, filename, text, mode);

        return p.parseProgram();
    }

    // go: parser.ParseExprFrom
    public static Expression parseExprFrom(FileSet fset, String filename, Object src, Mode mode) throws IOException {
        if (fset == null) {
            throw new IllegalStateException("parser.ParseExprFrom: no token.FileSet provided (fset == nil)");
        }

        // get source
        byte[] text = readSource(filename, src);

        Parser p = new Parser();
        p.init(fset, filename, text, mode);

        Program program = p.parseProgram();

        if (program.statements.isEmpty()) {
            throw new IllegalStateException("source did not contain any expressions to parse");
        }

        for (Statement stmt : program.statements) {
            if (stmt instanceof ExpressionStatement exprStmt) {
                return exprStmt.expression;
            }
        }

        throw new IllegalStateException("source only contains statements");
    }

    // go: parser.ParseExpr
    public static Expression parseExpr(String x) {
        try {
            return parseExprFrom(new FileSet(), "", x.getBytes(StandardCharsets.UTF_8), new Mode(0));
        } catch (IOException e) {
            // cannot happen: the source is an in-memory byte array
            throw new UncheckedIOException(e);
        }
    }

    // Possible precedence values (Go: iota starting with a blank `_` = 0)
    // go: parser._#parser/parser.go:17
    // (no counterpart: the blank constant only skips iota value 0)
    // go: parser.precLowest
    static final int precLowest = 1;
    // go: parser.precBlockDo
    static final int precBlockDo = 2;
    // go: parser.precBlockBraces
    static final int precBlockBraces = 3;
    // go: parser.precIfUnless
    static final int precIfUnless = 4;
    // go: parser.precAssignment
    static final int precAssignment = 5;
    // go: parser.precTenary
    static final int precTenary = 6;
    // go: parser.precLogicalOr
    static final int precLogicalOr = 7;
    // go: parser.precLogicalAnd
    static final int precLogicalAnd = 8;
    // go: parser.precEquals
    static final int precEquals = 9;
    // go: parser.precLessGreater
    static final int precLessGreater = 10;
    // go: parser.precOr
    static final int precOr = 11;
    // go: parser.precAnd
    static final int precAnd = 12;
    // go: parser.precShift
    static final int precShift = 13;
    // go: parser.precSum
    static final int precSum = 14;
    // go: parser.precProduct
    static final int precProduct = 15;
    // go: parser.precPrefix
    static final int precPrefix = 16;
    // go: parser.precCallArg
    static final int precCallArg = 17;
    // go: parser.precCall
    static final int precCall = 18;
    // go: parser.precIndex
    static final int precIndex = 19;
    // go: parser.precScope
    static final int precScope = 20;
    // go: parser.precCapture
    static final int precCapture = 21;
    // go: parser.precSymbol
    static final int precSymbol = 22;
    // go: parser.precHighest
    static final int precHighest = 23;

    // go: parser.precedences
    static final Map<Type, Integer> precedences = Map.ofEntries(
            Map.entry(Type.IF, precIfUnless),
            Map.entry(Type.UNLESS, precIfUnless),
            Map.entry(Type.EQ, precEquals),
            Map.entry(Type.NOTEQ, precEquals),
            Map.entry(Type.SPACESHIP, precEquals),
            Map.entry(Type.LSHIFT, precShift),
            Map.entry(Type.QMARK, precTenary),
            Map.entry(Type.COLON, precTenary),
            Map.entry(Type.LT, precLessGreater),
            Map.entry(Type.GT, precLessGreater),
            Map.entry(Type.LTE, precLessGreater),
            Map.entry(Type.GTE, precLessGreater),
            Map.entry(Type.PLUS, precSum),
            Map.entry(Type.MINUS, precSum),
            Map.entry(Type.SLASH, precProduct),
            Map.entry(Type.ASTERISK, precProduct),
            Map.entry(Type.MODULO, precProduct),
            Map.entry(Type.ASSIGN, precAssignment),
            Map.entry(Type.ADDASSIGN, precAssignment),
            Map.entry(Type.SUBASSIGN, precAssignment),
            Map.entry(Type.MULASSIGN, precAssignment),
            Map.entry(Type.DIVASSIGN, precAssignment),
            Map.entry(Type.MODASSIGN, precAssignment),
            Map.entry(Type.LPAREN, precCall),
            Map.entry(Type.DOT, precCall),
            Map.entry(Type.IDENT, precCallArg),
            Map.entry(Type.CONST, precCallArg),
            Map.entry(Type.GLOBAL, precCallArg),
            Map.entry(Type.INT, precCallArg),
            Map.entry(Type.STRING, precCallArg),
            Map.entry(Type.SELF, precCallArg),
            Map.entry(Type.LBRACKET, precIndex),
            Map.entry(Type.LBRACE, precBlockBraces),
            Map.entry(Type.DO, precBlockDo),
            Map.entry(Type.SCOPE, precScope),
            Map.entry(Type.SYMBEG, precSymbol),
            Map.entry(Type.COMMA, precAssignment),
            Map.entry(Type.THEN, precHighest),
            Map.entry(Type.NEWLINE, precHighest),
            Map.entry(Type.PIPE, precOr),
            Map.entry(Type.AND, precAnd),
            Map.entry(Type.LOGICALOR, precLogicalOr),
            Map.entry(Type.LOGICALAND, precLogicalAnd),
            Map.entry(Type.CAPTURE, precCapture));

    // go: parser.tokensNotPossibleInCallArgs
    static final List<Type> tokensNotPossibleInCallArgs = List.of(Type.ASSIGN, Type.LT, Type.LTE, Type.GT, Type.GTE, Type.SPACESHIP, Type.LSHIFT, Type.EQ, Type.NOTEQ, Type.IF, Type.UNLESS, Type.COLON, Type.RBRACKET, Type.COMMA);

    // go: parser.defaultExpressionTerminators
    static final List<Type> defaultExpressionTerminators = List.of(Type.SEMICOLON, Type.NEWLINE);

    // go: parser.integerLiteralReplacer
    static final Object integerLiteralReplacer = integerLiteralReplacerInit();

    private static Object integerLiteralReplacerInit() {
        // strings.NewReplacer("_", "") -> a function removing every underscore
        UnaryOperator<String> replacer = s -> s.replace("_", "");
        return replacer;
    }

    // go: parser.trace
    static Parser trace(Parser p, String msg) {
        p.printTrace(msg, "(");
        p.indent++;
        return p;
    }

    // Usage pattern: try { ... } finally { un(trace(p, "...")) }
    // go: parser.un
    static void un(Parser p) {
        p.indent--;
        p.printTrace(")");
    }

    // go: parser.precedenceForToken
    static int precedenceForToken(Type t) {
        return precedences.getOrDefault(t, precLowest);
    }
}
