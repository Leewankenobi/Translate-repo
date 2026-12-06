package goruby.ast;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// go: ast.Program
public final class Program implements Node {
    int pos = 0;
    public goruby.gotoken.File file;
    public List<Statement> statements = new ArrayList<>();

    // go: ast.Program.Pos
    @Override
    public int pos() {
        return pos;
    }

    // go: ast.Program.End
    @Override
    public int end() {
        if (statements.isEmpty()) {
            return pos;
        }
        return statements.get(statements.size() - 1).end();
    }

    // go: ast.Program.String
    @Override
    public String toString() {
        // A nil statement renders as an empty string, like the Go zero value.
        return statements.stream()
                .map(s -> s == null ? "" : s.toString())
                .collect(Collectors.joining("\n"));
    }

    // go: ast.Program.TokenLiteral
    @Override
    public String tokenLiteral() {
        if (!statements.isEmpty()) {
            return statements.get(0).tokenLiteral();
        }
        return "";
    }
}
