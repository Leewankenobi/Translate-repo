package ast;

import token.Token;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// go: ast.HashLiteral
public final class HashLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Token rbrace = new Token(0, "", 0);
    public Map<Expression, Expression> map;

    // go: ast.HashLiteral.expressionNode
    public void expressionNode() {
    }

    // go: ast.HashLiteral.literalNode
    public void literalNode() {
    }

    // go: ast.HashLiteral.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.HashLiteral.End
    public int end() {
        return rbrace.pos();
    }

    // go: ast.HashLiteral.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.HashLiteral.String
    public String string() {
        List<String> elements = new ArrayList<>();
        if (map != null) {
            for (Map.Entry<Expression, Expression> entry : map.entrySet()) {
                // Go's %q: strconv.Quote-style double-quoted string
                elements.add(quoteGo(entry.getKey().string()) + " => " + quoteGo(entry.getValue().string()));
            }
        }
        return "{" + String.join(", ", elements) + "}";
    }

    /** Go's %q on a string (strconv.Quote, ASCII control characters escaped). */
    private static String quoteGo(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\u0007' -> sb.append("\\a");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\u000b' -> sb.append("\\v");
                default -> {
                    if (c < 0x20 || c == 0x7f) {
                        sb.append(String.format("\\x%02x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
