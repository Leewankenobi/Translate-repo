package parser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.StringJoiner;
import token.Type;

/** Go named slice type {@code []token.Type} with methods: list subclass. */
// go: parser.tokens
final class tokens extends ArrayList<Integer> {
    tokens() {}

    tokens(Collection<Integer> c) {
        super(c);
    }

    // go: parser.tokens.String
    public String string() {
        if (size() == 1) {
            return Type.string(get(0));
        }
        StringJoiner s = new StringJoiner(" ", "[", "]");
        for (int tok : this) {
            s.add(Type.string(tok));
        }
        return s.toString();
    }

    @Override
    public String toString() {
        return string();
    }
}
