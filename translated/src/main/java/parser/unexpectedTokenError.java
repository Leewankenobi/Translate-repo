package parser;

import java.util.List;
import token.Type;

// go: parser.unexpectedTokenError
final class unexpectedTokenError extends RuntimeException {
    public go.token.Position pos = new go.token.Position();
    List<Integer> expectedTokens = null;
    int actualToken = 0;

    // go: parser.unexpectedTokenError.Error
    public String error() {
        String msg = "unexpected " + Type.string(actualToken)
            + ", expecting " + new tokens(expectedTokens == null ? List.of() : expectedTokens).string();
        if (!pos.filename.isEmpty() || pos.isValid()) {
            return pos.string() + ": " + msg;
        }
        return msg;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
