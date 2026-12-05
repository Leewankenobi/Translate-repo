package lexer;

import java.util.concurrent.ArrayBlockingQueue;
import token.TokenPackage;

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
        Lexer l = new Lexer();
        l.input = input;
        l.state = LexerPackage::startLexer;
        l.tokens = new ArrayBlockingQueue<>(2); // Two token sufficient.
        return l;
    }

    // go: lexer.startLexer
    static StateFn startLexer(Lexer l) {
        int r = l.next();
        if (isWhitespace(r)) {
            l.ignore();
            return LexerPackage::startLexer;
        }
        switch (r) {
            case '$':
                return LexerPackage::lexGlobal;
            case '\n':
                l.emit(TokenPackage.NEWLINE);
                return LexerPackage::startLexer;
            case '\'':
                return LexerPackage::lexSingleQuoteString;
            case '"':
                return LexerPackage::lexString;
            case ':': {
                int p = l.peek();
                if (p == ':') {
                    l.next();
                    l.emit(TokenPackage.SCOPE);
                    return LexerPackage::startLexer;
                }
                if (isWhitespace(p)) {
                    l.emit(TokenPackage.COLON);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.SYMBEG);
                return LexerPackage::startLexer;
            }
            case '.':
                l.emit(TokenPackage.DOT);
                return LexerPackage::startLexer;
            case '=':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.EQ);
                } else if (l.peek() == '>') {
                    l.next();
                    l.emit(TokenPackage.HASHROCKET);
                } else {
                    l.emit(TokenPackage.ASSIGN);
                }
                return LexerPackage::startLexer;
            case '+':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.ADDASSIGN);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.PLUS);
                return LexerPackage::startLexer;
            case '-':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.SUBASSIGN);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.MINUS);
                return LexerPackage::startLexer;
            case '!':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.NOTEQ);
                } else {
                    l.emit(TokenPackage.BANG);
                }
                return LexerPackage::startLexer;
            case '?': {
                int p = l.peek();
                if (isWhitespace(p)) {
                    l.emit(TokenPackage.QMARK);
                    return LexerPackage::startLexer;
                }
                if (isExpressionDelimiter(p)) {
                    System.out.printf("warning: invalid character syntax; use ?%c\n", r);
                    l.ignore();
                    return l.errorf("unexpected '?'");
                }
                return LexerPackage::lexCharacterLiteral;
            }
            case '/':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.DIVASSIGN);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.SLASH);
                return LexerPackage::startLexer;
            case '*':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.MULASSIGN);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.ASTERISK);
                return LexerPackage::startLexer;
            case '%':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.MODASSIGN);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.MODULO);
                return LexerPackage::startLexer;
            case '&': {
                int p = l.peek();
                if (p == '&') {
                    l.next();
                    l.emit(TokenPackage.LOGICALAND);
                    return LexerPackage::startLexer;
                }
                p = l.peek();
                if (isLetter(p)) {
                    l.emit(TokenPackage.CAPTURE);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.AND);
                return LexerPackage::startLexer;
            }
            case '<':
                if (l.peek() == '=') {
                    l.next();
                    if (l.peek() == '>') {
                        l.next();
                        l.emit(TokenPackage.SPACESHIP);
                        return LexerPackage::startLexer;
                    }
                    l.emit(TokenPackage.LTE);
                    return LexerPackage::startLexer;
                }
                if (l.peek() == '<') {
                    l.next();
                    l.emit(TokenPackage.LSHIFT);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.LT);
                return LexerPackage::startLexer;
            case '>':
                if (l.peek() == '=') {
                    l.next();
                    l.emit(TokenPackage.GTE);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.GT);
                return LexerPackage::startLexer;
            case '(':
                l.emit(TokenPackage.LPAREN);
                return LexerPackage::startLexer;
            case ')':
                l.emit(TokenPackage.RPAREN);
                return LexerPackage::startLexer;
            case '{':
                l.emit(TokenPackage.LBRACE);
                return LexerPackage::startLexer;
            case '}':
                l.emit(TokenPackage.RBRACE);
                return LexerPackage::startLexer;
            case '[':
                l.emit(TokenPackage.LBRACKET);
                return LexerPackage::startLexer;
            case ']':
                l.emit(TokenPackage.RBRACKET);
                return LexerPackage::startLexer;
            case ',':
                l.emit(TokenPackage.COMMA);
                return LexerPackage::startLexer;
            case ';':
                l.emit(TokenPackage.SEMICOLON);
                return LexerPackage::startLexer;
            case EOF:
                l.emit(TokenPackage.EOF);
                return LexerPackage::startLexer;
            case '#':
                return LexerPackage::commentLexer;
            case '|': {
                if (l.lastToken.type() == TokenPackage.DO || l.lastToken.type() == TokenPackage.LBRACE) {
                    l.emit(TokenPackage.PIPE);
                    return LexerPackage::startLexer;
                }
                int p = l.peek();
                if (p == '|') {
                    l.next();
                    l.emit(TokenPackage.LOGICALOR);
                    return LexerPackage::startLexer;
                }
                l.emit(TokenPackage.PIPE);
                return LexerPackage::startLexer;
            }
            case '@':
                l.emit(TokenPackage.AT);
                return LexerPackage::startLexer;
            default:
                if (isDigit(r)) {
                    return LexerPackage::lexDigit;
                } else if (isLetter(r)) {
                    return LexerPackage::lexIdentifier;
                } else {
                    return l.errorf("Illegal character: '%c'", r);
                }
        }
    }

    // go: lexer.lexIdentifier
    static StateFn lexIdentifier(Lexer l) {
        int r = l.next();
        while (true) {
            // Go unicode.IsSpace: ASCII/Latin-1 spaces plus Unicode White_Space (Zs, Zl, Zp)
            boolean space = (r >= 9 && r <= 13) || r == 0x85 || Character.isSpaceChar(r);
            if (space || OPERATOR_CHARACTERS.indexOf(r) >= 0 || r == EOF) {
                if (r == '?' || r == '!') {
                    l.next();
                    break;
                }
                break;
            }
            r = l.next();
        }
        l.backup();
        String literal = l.input.substring(l.start, l.pos);
        l.emit(TokenPackage.lookupIdent(literal));
        return LexerPackage::startLexer;
    }

    // go: lexer.lexDigit
    static StateFn lexDigit(Lexer l) {
        int r = l.next();
        while (isDigitOrUnderscore(r)) {
            r = l.next();
        }
        l.backup();
        l.emit(TokenPackage.INT);
        return LexerPackage::startLexer;
    }

    // go: lexer.lexSingleQuoteString
    static StateFn lexSingleQuoteString(Lexer l) {
        l.ignore();
        int r = l.next();

        while (r != '\'') {
            r = l.next();
        }
        l.backup();
        l.emit(TokenPackage.STRING);
        l.next();
        l.ignore();
        return LexerPackage::startLexer;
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
        l.emit(TokenPackage.STRING);
        return LexerPackage::startLexer;
    }

    // go: lexer.lexString
    static StateFn lexString(Lexer l) {
        l.ignore();
        int r = l.next();

        while (r != '"') {
            r = l.next();
        }
        l.backup();
        l.emit(TokenPackage.STRING);
        l.next();
        l.ignore();
        return LexerPackage::startLexer;
    }

    // go: lexer.lexGlobal
    static StateFn lexGlobal(Lexer l) {
        int r = l.next();

        if (r == '.') {
            return l.errorf("Illegal character: '%c'", r);
        }

        if (isExpressionDelimiter(r)) {
            return l.errorf("Illegal character: '%c'", r);
        }

        if (isWhitespace(r)) {
            return l.errorf("Illegal character: '%c'", r);
        }

        while (!isWhitespace(r) && !isExpressionDelimiter(r) && r != '.' && r != ',') {
            r = l.next();
        }
        l.backup();
        l.emit(TokenPackage.GLOBAL);
        return LexerPackage::startLexer;
    }

    // go: lexer.commentLexer
    static StateFn commentLexer(Lexer l) {
        l.emit(TokenPackage.HASH);
        int r = l.next();

        while (r != '\n' && r != EOF) {
            r = l.next();
        }
        l.backup();
        l.emit(TokenPackage.STRING);
        return LexerPackage::startLexer;
    }

    // go: lexer.isWhitespace
    static boolean isWhitespace(int r) {
        // Go unicode.IsSpace: ASCII/Latin-1 spaces plus Unicode White_Space (Zs, Zl, Zp)
        boolean space = (r >= 9 && r <= 13) || r == 0x85 || Character.isSpaceChar(r);
        return space && r != '\n';
    }

    // go: lexer.isLetter
    static boolean isLetter(int r) {
        return 'a' <= r && r <= 'z' || 'A' <= r && r <= 'Z' || r == '_';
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
        return r == '\n' || r == ';' || r == EOF;
    }
}
