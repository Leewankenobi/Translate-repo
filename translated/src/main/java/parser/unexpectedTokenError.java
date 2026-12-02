package parser;

import java.util.List;

// go: parser.unexpectedTokenError
final class unexpectedTokenError extends RuntimeException {
    public go.token.Position pos = new go.token.Position();
    List<Integer> expectedTokens = null;
    int actualToken = 0;

    // go: parser.unexpectedTokenError.Error
    public String error() {
        throw new Error("TODO: parser.unexpectedTokenError.Error");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
