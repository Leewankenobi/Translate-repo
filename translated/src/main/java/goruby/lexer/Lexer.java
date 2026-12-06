package goruby.lexer;

import goruby.token.Token;
import goruby.token.Tokens;
import goruby.token.Type;
import java.util.ArrayDeque;

/** Lexer is the engine to process input and emit Tokens. */
// go: lexer.Lexer
public final class Lexer {
    String input = ""; // the string being scanned.
    StateFn state = null; // the next lexing function to enter
    int pos = 0; // current position in the input.
    int start = 0; // start position of this item.
    int width = 0; // width of last rune read from input.
    ArrayDeque<Token> tokens = null; // queue of scanned tokens (Go: channel).
    boolean tokensClosed = false; // Go: close(tokens) was called.
    Token lastToken = new Token(Type.ILLEGAL, "", 0); // last token emitted

    // go: lexer.Lexer.NextToken
    public Token nextToken() {
        while (true) {
            // select { case item, ok := <-l.tokens: ... default: ... }
            if (!tokens.isEmpty()) {
                return tokens.pollFirst();
            }
            if (tokensClosed) {
                // receive from a closed, drained channel: ok == false
                throw new IllegalStateException("No items left");
            }
            state = state.apply(this);
            if (state == null) {
                tokensClosed = true; // close(l.tokens)
            }
        }
    }

    // go: lexer.Lexer.HasNext
    public boolean hasNext() {
        return state != null;
    }

    // go: lexer.Lexer.emit
    void emit(Type t) {
        Token token = Tokens.newToken(t, input.substring(start, pos), start);
        lastToken = token;
        tokens.addLast(token);
        start = pos;
    }

    // go: lexer.Lexer.next
    int next() {
        if (pos >= input.length()) {
            width = 0;
            return Lexers.eof;
        }
        int r = input.codePointAt(pos);
        width = Character.charCount(r);
        pos += width;
        return r;
    }

    // go: lexer.Lexer.ignore
    void ignore() {
        start = pos;
    }

    // go: lexer.Lexer.backup
    void backup() {
        pos -= width;
    }

    // go: lexer.Lexer.peek
    int peek() {
        int r = next();
        backup();
        return r;
    }

    // go: lexer.Lexer.errorf
    StateFn errorf(String format, Object... args) {
        tokens.addLast(Tokens.newToken(Type.ILLEGAL, String.format(format, args), start));
        return null;
    }
}
