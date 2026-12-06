package goruby.parser;

import goruby.token.Type;
import java.util.ArrayList;
import java.util.stream.Collectors;

// go: parser.tokens
final class Tokens extends ArrayList<Type> {

    // go: parser.tokens.String
    @Override
    public String toString() {
        if (size() == 1) {
            return get(0).toString();
        }
        // Go's %s on a []token.Type: "[" + each String() separated by spaces + "]"
        return stream().map(Type::toString).collect(Collectors.joining(" ", "[", "]"));
    }
}
