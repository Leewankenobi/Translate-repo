package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// go: ast.HashLiteral
public final class HashLiteral implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token rbrace = new Token(Type.ILLEGAL, "", 0);
    public Map<Expression, Expression> map = new LinkedHashMap<>();

    // go: ast.HashLiteral.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.HashLiteral.literalNode
    @Override
    public void literalNode() {}

    // go: ast.HashLiteral.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.HashLiteral.End
    @Override
    public int end() {
        return rbrace.pos();
    }

    // go: ast.HashLiteral.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.HashLiteral.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        List<String> elements = new ArrayList<>();
        for (Map.Entry<Expression, Expression> e : map.entrySet()) {
            elements.add(quote(e.getKey().toString()) + " => " + quote(e.getValue().toString()));
        }
        out.append("{");
        out.append(String.join(", ", elements));
        out.append("}");
        return out.toString();
    }

    // Go fmt %q on a string (strconv.Quote-style escaping)
    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case 0x07 -> sb.append("\\a");
                case 0x0B -> sb.append("\\v");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        sb.append(String.format("\\x%02x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
