package lexer;

import java.util.concurrent.BlockingQueue;
import token.Token;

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
        throw new Error("TODO: lexer.Lexer.NextToken");
    }

    // go: lexer.Lexer.HasNext
    public boolean hasNext() {
        throw new Error("TODO: lexer.Lexer.HasNext");
    }

    // go: lexer.Lexer.emit
    void emit(int t) {
        throw new Error("TODO: lexer.Lexer.emit");
    }

    // go: lexer.Lexer.next
    int next() {
        throw new Error("TODO: lexer.Lexer.next");
    }

    // go: lexer.Lexer.ignore
    void ignore() {
        throw new Error("TODO: lexer.Lexer.ignore");
    }

    // go: lexer.Lexer.backup
    void backup() {
        throw new Error("TODO: lexer.Lexer.backup");
    }

    // go: lexer.Lexer.peek
    int peek() {
        throw new Error("TODO: lexer.Lexer.peek");
    }

    // go: lexer.Lexer.errorf
    StateFn errorf(String format, Object... args) {
        throw new Error("TODO: lexer.Lexer.errorf");
    }
}
