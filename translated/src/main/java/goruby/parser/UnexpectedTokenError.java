package goruby.parser;

import goruby.gotoken.Position;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: parser.unexpectedTokenError
final class UnexpectedTokenError extends RuntimeException {
    public Position pos = new Position();
    List<Type> expectedTokens = new ArrayList<>();
    Type actualToken = Type.ILLEGAL;

    // go: parser.unexpectedTokenError.Error
    @Override
    public String getMessage() {
        Tokens expecting = new Tokens();
        expecting.addAll(expectedTokens);
        String msg = "unexpected " + actualToken + ", expecting " + expecting;
        if (!pos.filename.isEmpty() || pos.line > 0) {
            // Position.String() of go/token, inlined: filename, then line[:column] if valid
            String where = pos.filename;
            if (pos.line > 0) {
                if (!where.isEmpty()) {
                    where += ":";
                }
                where += pos.line;
                if (pos.column != 0) {
                    where += ":" + pos.column;
                }
            }
            return where + ": " + msg;
        }
        return msg;
    }
}
