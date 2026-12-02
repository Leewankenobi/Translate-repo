package ast;

import java.util.List;

// go: ast.Program
public final class Program implements Node {
    int pos = 0;
    public go.token.File file;
    public List<Statement> statements;

    // go: ast.Program.Pos
    public int pos() {
        throw new Error("TODO: ast.Program.Pos");
    }

    // go: ast.Program.End
    public int end() {
        throw new Error("TODO: ast.Program.End");
    }

    // go: ast.Program.String
    public String string() {
        throw new Error("TODO: ast.Program.String");
    }

    // go: ast.Program.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Program.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
