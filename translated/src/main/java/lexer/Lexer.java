package lexer;

import java.util.concurrent.BlockingQueue;
import token.Token;
import token.TokenPackage;

/** Pointer struct: mutable class with identity semantics. */
// go: lexer.Lexer
public final class Lexer {
    String input = ""; // the string being scanned.
    StateFn state = null; // the next lexing function to enter
    int pos = 0; // current position in the input.
    int start = 0; // start position of this item.
    int width = 0; // width of last rune read from input.
    BlockingQueue<Token> tokens = null; // channel of scanned tokens.
    Token lastToken = new Token(0, "", 0); // lastToken stores the last token emitted by the lexer

    // go: lexer.Lexer.NextToken
    public Token nextToken() {
        while (true) {
            Token item = tokens.poll();
            if (item != null) {
                return item;
            }
            if (state == null) {
                // closed channel (state is nil once the scan has ended) and no items left
                throw new RuntimeException("No items left");
            }
            state = state.invoke(this);
            // state == null: the scan has ended; the channel is "closed" implicitly
        }
    }

    // go: lexer.Lexer.HasNext
    public boolean hasNext() {
        return state != null;
    }

    // go: lexer.Lexer.emit
    void emit(int t) {
        Token tok = TokenPackage.newToken(t, input.substring(start, pos), start);
        lastToken = tok;
        tokens.add(tok);
        start = pos;
    }

    // go: lexer.Lexer.next
    int next() {
        if (pos >= input.length()) {
            width = 0;
            return LexerPackage.EOF;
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
        tokens.add(TokenPackage.newToken(TokenPackage.ILLEGAL, String.format(format, args), start));
        return null;
    }
}
