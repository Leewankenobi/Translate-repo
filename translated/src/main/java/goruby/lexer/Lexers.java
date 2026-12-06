package goruby.lexer;

import goruby.token.Tokens;
import goruby.token.Type;
import java.util.ArrayDeque;

/** Package-level functions and variables of Go package lexer. */
public final class Lexers {
    private Lexers() {}

    // go: lexer.eof
    static final int eof = -1;

    /** LexStartFn represents the entrypoint the Lexer uses to start processing the input. */
    // go: lexer.LexStartFn
    public static StateFn lexStartFn = Lexers::startLexer;

    // go: lexer.operatorCharacters
    static final String operatorCharacters = "+-!*/%&<>=,;#.:(){}[]|@?$";

    /** New returns a Lexer instance ready to process the given input. */
    // go: lexer.New
    public static Lexer new_(String input) {
        Lexer l = new Lexer();
        l.input = input;
        l.state = Lexers::startLexer;
        l.tokens = new ArrayDeque<>(); // Two tokens sufficient (buffer size ignored).
        return l;
    }

    // go: lexer.startLexer
    static StateFn startLexer(Lexer l) {
        int r = l.next();
        if (isWhitespace(r)) {
            l.ignore();
            return Lexers::startLexer;
        }
        switch (r) {
            case '$':
                return Lexers::lexGlobal;
            case '\n':
                l.emit(Type.NEWLINE);
                return Lexers::startLexer;
            case '\'':
                return Lexers::lexSingleQuoteString;
            case '"':
                return Lexers::lexString;
            case ':': {
                int p = l.peek();
                if (p == ':') {
                    l.next();
                    l.emit(Type.SCOPE);
                    return Lexers::startLexer;
                }
                if (isWhitespace(p)) {
                    l.emit(Type.COLON);
                    return Lexers::startLexer;
                }
                l.emit(Type.SYMBEG);
                return Lexers::startLexer;
            }
            case '.':
                l.emit(Type.DOT);
                return Lexers::startLexer;
            case '=':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.EQ);
                } else if (l.peek() == '>') {
                    l.next();
                    l.emit(Type.HASHROCKET);
                } else {
                    l.emit(Type.ASSIGN);
                }
                return Lexers::startLexer;
            case '+':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.ADDASSIGN);
                    return Lexers::startLexer;
                }
                l.emit(Type.PLUS);
                return Lexers::startLexer;
            case '-':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.SUBASSIGN);
                    return Lexers::startLexer;
                }
                l.emit(Type.MINUS);
                return Lexers::startLexer;
            case '!':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.NOTEQ);
                } else {
                    l.emit(Type.BANG);
                }
                return Lexers::startLexer;
            case '?': {
                int p = l.peek();
                if (isWhitespace(p)) {
                    l.emit(Type.QMARK);
                    return Lexers::startLexer;
                }
                if (isExpressionDelimiter(p)) {
                    System.out.printf("warning: invalid character syntax; use ?%c\n", r);
                    l.ignore();
                    return l.errorf("unexpected '?'");
                }
                return Lexers::lexCharacterLiteral;
            }
            case '/':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.DIVASSIGN);
                    return Lexers::startLexer;
                }
                l.emit(Type.SLASH);
                return Lexers::startLexer;
            case '*':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.MULASSIGN);
                    return Lexers::startLexer;
                }
                l.emit(Type.ASTERISK);
                return Lexers::startLexer;
            case '%':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.MODASSIGN);
                    return Lexers::startLexer;
                }
                l.emit(Type.MODULO);
                return Lexers::startLexer;
            case '&':
                if (l.peek() == '&') {
                    l.next();
                    l.emit(Type.LOGICALAND);
                    return Lexers::startLexer;
                }
                if (isLetter(l.peek())) {
                    l.emit(Type.CAPTURE);
                    return Lexers::startLexer;
                }
                l.emit(Type.AND);
                return Lexers::startLexer;
            case '<':
                if (l.peek() == '=') {
                    l.next();
                    if (l.peek() == '>') {
                        l.next();
                        l.emit(Type.SPACESHIP);
                        return Lexers::startLexer;
                    }
                    l.emit(Type.LTE);
                    return Lexers::startLexer;
                }
                if (l.peek() == '<') {
                    l.next();
                    l.emit(Type.LSHIFT);
                    return Lexers::startLexer;
                }
                l.emit(Type.LT);
                return Lexers::startLexer;
            case '>':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(Type.GTE);
                    return Lexers::startLexer;
                }
                l.emit(Type.GT);
                return Lexers::startLexer;
            case '(':
                l.emit(Type.LPAREN);
                return Lexers::startLexer;
            case ')':
                l.emit(Type.RPAREN);
                return Lexers::startLexer;
            case '{':
                l.emit(Type.LBRACE);
                return Lexers::startLexer;
            case '}':
                l.emit(Type.RBRACE);
                return Lexers::startLexer;
            case '[':
                l.emit(Type.LBRACKET);
                return Lexers::startLexer;
            case ']':
                l.emit(Type.RBRACKET);
                return Lexers::startLexer;
            case ',':
                l.emit(Type.COMMA);
                return Lexers::startLexer;
            case ';':
                l.emit(Type.SEMICOLON);
                return Lexers::startLexer;
            case eof:
                l.emit(Type.EOF);
                return Lexers::startLexer;
            case '#':
                return Lexers::commentLexer;
            case '|':
                if (l.lastToken.type() == Type.DO || l.lastToken.type() == Type.LBRACE) {
                    l.emit(Type.PIPE);
                    return Lexers::startLexer;
                }
                if (l.peek() == '|') {
                    l.next();
                    l.emit(Type.LOGICALOR);
                    return Lexers::startLexer;
                }
                l.emit(Type.PIPE);
                return Lexers::startLexer;
            case '@':
                l.emit(Type.AT);
                return Lexers::startLexer;
            default:
                if (isDigit(r)) {
                    return Lexers::lexDigit;
                } else if (isLetter(r)) {
                    return Lexers::lexIdentifier;
                } else {
                    return l.errorf("Illegal character: '%c'", r);
                }
        }
    }

    // go: lexer.lexIdentifier
    static StateFn lexIdentifier(Lexer l) {
        String legalIdentifierCharacters = "?!";
        int r = l.next();
        while (true) {
            if (isWhitespace(r) || r == '\n' || operatorCharacters.indexOf(r) >= 0 || r == eof) {
                if (legalIdentifierCharacters.indexOf(r) >= 0) {
                    l.next();
                    break;
                }
                break;
            }
            r = l.next();
        }
        l.backup();
        String literal = l.input.substring(l.start, l.pos);
        l.emit(Tokens.lookupIdent(literal));
        return Lexers::startLexer;
    }

    // go: lexer.lexDigit
    static StateFn lexDigit(Lexer l) {
        int r = l.next();
        while (isDigitOrUnderscore(r)) {
            r = l.next();
        }
        l.backup();
        l.emit(Type.INT);
        return Lexers::startLexer;
    }

    // go: lexer.lexSingleQuoteString
    static StateFn lexSingleQuoteString(Lexer l) {
        l.ignore();
        int r = l.next();

        while (r != '\'') {
            r = l.next();
        }
        l.backup();
        l.emit(Type.STRING);
        l.next();
        l.ignore();
        return Lexers::startLexer;
    }

    // go: lexer.lexCharacterLiteral
    static StateFn lexCharacterLiteral(Lexer l) {
        l.ignore();
        int r = l.next();
        if (isWhitespace(r) && r != '\t' && r != 0x0B && r != '\f' && r != '\r') {
            return l.errorf("invalid character syntax; use ?\\s");
        }
        if (r == '\\') {
            l.next();
        }
        int p = l.peek();
        if (!isWhitespace(p) && !isExpressionDelimiter(p)) {
            return l.errorf("unexpected '?'");
        }
        l.emit(Type.STRING);
        return Lexers::startLexer;
    }

    // go: lexer.lexString
    static StateFn lexString(Lexer l) {
        l.ignore();
        int r = l.next();

        while (r != '"') {
            r = l.next();
        }
        l.backup();
        l.emit(Type.STRING);
        l.next();
        l.ignore();
        return Lexers::startLexer;
    }

    // go: lexer.lexGlobal
    static StateFn lexGlobal(Lexer l) {
        int r = l.next();
        // Go prints the replacement character for the invalid rune eof.
        int shown = r < 0 ? 0xFFFD : r;

        if (r == '.') {
            return l.errorf("Illegal character: '%c'", shown);
        }

        if (isExpressionDelimiter(r)) {
            return l.errorf("Illegal character: '%c'", shown);
        }

        if (isWhitespace(r)) {
            return l.errorf("Illegal character: '%c'", shown);
        }

        while (!isWhitespace(r) && !isExpressionDelimiter(r) && r != '.' && r != ',') {
            r = l.next();
        }
        l.backup();
        l.emit(Type.GLOBAL);
        return Lexers::startLexer;
    }

    // go: lexer.commentLexer
    static StateFn commentLexer(Lexer l) {
        l.emit(Type.HASH);
        int r = l.next();

        while (r != '\n' && r != eof) {
            r = l.next();
        }
        l.backup();
        l.emit(Type.STRING);
        return Lexers::startLexer;
    }

    // go: lexer.isWhitespace
    static boolean isWhitespace(int r) {
        // unicode.IsSpace: \t \n \v \f \r, space, U+0085, U+00A0 and category Z spaces.
        boolean space = (r >= 0x09 && r <= 0x0D) || r == 0x85 || (r >= 0 && Character.isSpaceChar(r));
        return space && r != '\n';
    }

    // go: lexer.isLetter
    static boolean isLetter(int r) {
        return ('a' <= r && r <= 'z') || ('A' <= r && r <= 'Z') || r == '_';
    }

    // go: lexer.isDigit
    static boolean isDigit(int r) {
        return '0' <= r && r <= '9';
    }

    // go: lexer.isDigitOrUnderscore
    static boolean isDigitOrUnderscore(int r) {
        return isDigit(r) || r == '_';
    }

    // go: lexer.isExpressionDelimiter
    static boolean isExpressionDelimiter(int r) {
        return r == '\n' || r == ';' || r == eof;
    }
}
