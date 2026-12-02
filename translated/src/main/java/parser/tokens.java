package parser;

import java.util.ArrayList;
import java.util.Collection;

/** Go named slice type {@code []token.Type} with methods: list subclass. */
// go: parser.tokens
final class tokens extends ArrayList<Integer> {
    tokens() {}

    tokens(Collection<Integer> c) {
        super(c);
    }

    // go: parser.tokens.String
    public String string() {
        throw new Error("TODO: parser.tokens.String");
    }

    @Override
    public String toString() {
        return string();
    }
}
