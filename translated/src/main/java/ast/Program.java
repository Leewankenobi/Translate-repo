package ast;

import java.util.List;

// go: ast.Program
public final class Program implements Node {
    int pos = 0;
    public go.token.File file;
    public List<Statement> statements;

    // go: ast.Program.Pos
    public int pos() {
        return pos;
    }

    // go: ast.Program.End
    public int end() {
        if (statements == null || statements.isEmpty()) {
            return pos;
        }
        return statements.get(statements.size() - 1).end();
    }

    // go: ast.Program.String
    public String string() {
        String[] stmts = new String[statements == null ? 0 : statements.size()];
        for (int i = 0; i < stmts.length; i++) {
            Statement s = statements.get(i);
            if (s != null) {
                stmts[i] = s.string();
            } else {
                stmts[i] = "";
            }
        }
        return String.join("\n", stmts);
    }

    // go: ast.Program.TokenLiteral
    public String tokenLiteral() {
        if (statements != null && !statements.isEmpty()) {
            return statements.get(0).tokenLiteral();
        }
        return "";
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
