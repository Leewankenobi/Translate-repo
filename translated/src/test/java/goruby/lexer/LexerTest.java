package goruby.lexer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import goruby.token.Token;
import goruby.token.Type;
import org.junit.jupiter.api.Test;

class LexerTest {

    // go: lexer.TestLexerNextToken
    @org.junit.jupiter.api.Order(1)
    @Test
    void testLexerNextToken() {
        String input =
            "five = 5\n" +
            "while x < y do\n" +
            "\tx += x\n" +
            "end\n" +
            "seven,\n" +
            "# just comment\n" +
            "fifty = 5_0\n" +
            "ten = 10\n" +
            "?-\n" +
            "?\\n\n" +
            "? foo : bar\n" +
            "\n" +
            "def add(x, y)\n" +
            "\tx + y\n" +
            "end\n" +
            "|\n" +
            "||\n" +
            "\n" +
            "result = add(five, ten)\n" +
            "!-/*%5;\n" +
            "+= -= *= /= %=\n" +
            "5 < 10 > 5\n" +
            "return\n" +
            "if 5 < 10 then\n" +
            "\ttrue\n" +
            "else\n" +
            "\tfalse\n" +
            "end\n" +
            "\n" +
            "begin\n" +
            "rescue\n" +
            "end\n" +
            "\n" +
            "10 == 10\n" +
            "10 != 9\n" +
            "10 <= 9\n" +
            "10 >= 9\n" +
            "10 <=> 9\n" +
            "10 << 9\n" +
            "\"\"\n" +
            "\"foobar\"\n" +
            "'foobar'\n" +
            "\"foo bar\"\n" +
            "'foo bar'\n" +
            ":sym\n" +
            ":\"sym\"\n" +
            ":'sym'\n" +
            ".\n" +
            "&foo\n" +
            "&\n" +
            "&&\n" +
            ":dotAfter.\n" +
            "\n" +
            "def nil?\n" +
            "end\n" +
            "\n" +
            "def run!\n" +
            "end\n" +
            "[1, 2]\n" +
            "nil\n" +
            "self\n" +
            "Ten = 10\n" +
            "module Abc\n" +
            "end\n" +
            "class Abc\n" +
            "end\n" +
            "add { |x| x }\n" +
            "add do |x|\n" +
            "end\n" +
            "yield\n" +
            "while\n" +
            "A::B\n" +
            "=>\n" +
            "__FILE__\n" +
            "@\n" +
            "$foo,\n" +
            "$foo;\n" +
            "$Foo\n" +
            "$dotAfter.\n" +
            "$@\n" +
            "$a";

        Object[][] tests = {
            {Type.IDENT, "five"},
            {Type.ASSIGN, "="},
            {Type.INT, "5"},
            {Type.NEWLINE, "\n"},
            {Type.WHILE, "while"},
            {Type.IDENT, "x"},
            {Type.LT, "<"},
            {Type.IDENT, "y"},
            {Type.DO, "do"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "x"},
            {Type.ADDASSIGN, "+="},
            {Type.IDENT, "x"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "seven"},
            {Type.COMMA, ","},
            {Type.NEWLINE, "\n"},
            {Type.HASH, "#"},
            {Type.STRING, " just comment"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "fifty"},
            {Type.ASSIGN, "="},
            {Type.INT, "5_0"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "ten"},
            {Type.ASSIGN, "="},
            {Type.INT, "10"},
            {Type.NEWLINE, "\n"},
            {Type.STRING, "-"},
            {Type.NEWLINE, "\n"},
            {Type.STRING, "\\n"},
            {Type.NEWLINE, "\n"},
            {Type.QMARK, "?"},
            {Type.IDENT, "foo"},
            {Type.COLON, ":"},
            {Type.IDENT, "bar"},
            {Type.NEWLINE, "\n"},
            {Type.NEWLINE, "\n"},
            {Type.DEF, "def"},
            {Type.IDENT, "add"},
            {Type.LPAREN, "("},
            {Type.IDENT, "x"},
            {Type.COMMA, ","},
            {Type.IDENT, "y"},
            {Type.RPAREN, ")"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "x"},
            {Type.PLUS, "+"},
            {Type.IDENT, "y"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.PIPE, "|"},
            {Type.NEWLINE, "\n"},
            {Type.LOGICALOR, "||"},
            {Type.NEWLINE, "\n"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "result"},
            {Type.ASSIGN, "="},
            {Type.IDENT, "add"},
            {Type.LPAREN, "("},
            {Type.IDENT, "five"},
            {Type.COMMA, ","},
            {Type.IDENT, "ten"},
            {Type.RPAREN, ")"},
            {Type.NEWLINE, "\n"},
            {Type.BANG, "!"},
            {Type.MINUS, "-"},
            {Type.SLASH, "/"},
            {Type.ASTERISK, "*"},
            {Type.MODULO, "%"},
            {Type.INT, "5"},
            {Type.SEMICOLON, ";"},
            {Type.NEWLINE, "\n"},
            {Type.ADDASSIGN, "+="},
            {Type.SUBASSIGN, "-="},
            {Type.MULASSIGN, "*="},
            {Type.DIVASSIGN, "/="},
            {Type.MODASSIGN, "%="},
            {Type.NEWLINE, "\n"},
            {Type.INT, "5"},
            {Type.LT, "<"},
            {Type.INT, "10"},
            {Type.GT, ">"},
            {Type.INT, "5"},
            {Type.NEWLINE, "\n"},
            {Type.RETURN, "return"},
            {Type.NEWLINE, "\n"},
            {Type.IF, "if"},
            {Type.INT, "5"},
            {Type.LT, "<"},
            {Type.INT, "10"},
            {Type.THEN, "then"},
            {Type.NEWLINE, "\n"},
            {Type.TRUE, "true"},
            {Type.NEWLINE, "\n"},
            {Type.ELSE, "else"},
            {Type.NEWLINE, "\n"},
            {Type.FALSE, "false"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.NEWLINE, "\n"},
            {Type.BEGIN, "begin"},
            {Type.NEWLINE, "\n"},
            {Type.RESCUE, "rescue"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.NEWLINE, "\n"},
            {Type.INT, "10"},
            {Type.EQ, "=="},
            {Type.INT, "10"},
            {Type.NEWLINE, "\n"},
            {Type.INT, "10"},
            {Type.NOTEQ, "!="},
            {Type.INT, "9"},
            {Type.NEWLINE, "\n"},
            {Type.INT, "10"},
            {Type.LTE, "<="},
            {Type.INT, "9"},
            {Type.NEWLINE, "\n"},
            {Type.INT, "10"},
            {Type.GTE, ">="},
            {Type.INT, "9"},
            {Type.NEWLINE, "\n"},
            {Type.INT, "10"},
            {Type.SPACESHIP, "<=>"},
            {Type.INT, "9"},
            {Type.NEWLINE, "\n"},
            {Type.INT, "10"},
            {Type.LSHIFT, "<<"},
            {Type.INT, "9"},
            {Type.NEWLINE, "\n"},
            {Type.STRING, ""},
            {Type.NEWLINE, "\n"},
            {Type.STRING, "foobar"},
            {Type.NEWLINE, "\n"},
            {Type.STRING, "foobar"},
            {Type.NEWLINE, "\n"},
            {Type.STRING, "foo bar"},
            {Type.NEWLINE, "\n"},
            {Type.STRING, "foo bar"},
            {Type.NEWLINE, "\n"},
            {Type.SYMBEG, ":"},
            {Type.IDENT, "sym"},
            {Type.NEWLINE, "\n"},
            {Type.SYMBEG, ":"},
            {Type.STRING, "sym"},
            {Type.NEWLINE, "\n"},
            {Type.SYMBEG, ":"},
            {Type.STRING, "sym"},
            {Type.NEWLINE, "\n"},
            {Type.DOT, "."},
            {Type.NEWLINE, "\n"},
            {Type.CAPTURE, "&"},
            {Type.IDENT, "foo"},
            {Type.NEWLINE, "\n"},
            {Type.AND, "&"},
            {Type.NEWLINE, "\n"},
            {Type.LOGICALAND, "&&"},
            {Type.NEWLINE, "\n"},
            {Type.SYMBEG, ":"},
            {Type.IDENT, "dotAfter"},
            {Type.DOT, "."},
            {Type.NEWLINE, "\n"},
            {Type.NEWLINE, "\n"},
            {Type.DEF, "def"},
            {Type.IDENT, "nil?"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.NEWLINE, "\n"},
            {Type.DEF, "def"},
            {Type.IDENT, "run!"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.LBRACKET, "["},
            {Type.INT, "1"},
            {Type.COMMA, ","},
            {Type.INT, "2"},
            {Type.RBRACKET, "]"},
            {Type.NEWLINE, "\n"},
            {Type.NIL, "nil"},
            {Type.NEWLINE, "\n"},
            {Type.SELF, "self"},
            {Type.NEWLINE, "\n"},
            {Type.CONST, "Ten"},
            {Type.ASSIGN, "="},
            {Type.INT, "10"},
            {Type.NEWLINE, "\n"},
            {Type.MODULE, "module"},
            {Type.CONST, "Abc"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.CLASS, "class"},
            {Type.CONST, "Abc"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "add"},
            {Type.LBRACE, "{"},
            {Type.PIPE, "|"},
            {Type.IDENT, "x"},
            {Type.PIPE, "|"},
            {Type.IDENT, "x"},
            {Type.RBRACE, "}"},
            {Type.NEWLINE, "\n"},
            {Type.IDENT, "add"},
            {Type.DO, "do"},
            {Type.PIPE, "|"},
            {Type.IDENT, "x"},
            {Type.PIPE, "|"},
            {Type.NEWLINE, "\n"},
            {Type.END, "end"},
            {Type.NEWLINE, "\n"},
            {Type.YIELD, "yield"},
            {Type.NEWLINE, "\n"},
            {Type.WHILE, "while"},
            {Type.NEWLINE, "\n"},
            {Type.CONST, "A"},
            {Type.SCOPE, "::"},
            {Type.CONST, "B"},
            {Type.NEWLINE, "\n"},
            {Type.HASHROCKET, "=>"},
            {Type.NEWLINE, "\n"},
            {Type.KEYWORD__FILE__, "__FILE__"},
            {Type.NEWLINE, "\n"},
            {Type.AT, "@"},
            {Type.NEWLINE, "\n"},
            {Type.GLOBAL, "$foo"},
            {Type.COMMA, ","},
            {Type.NEWLINE, "\n"},
            {Type.GLOBAL, "$foo"},
            {Type.SEMICOLON, ";"},
            {Type.NEWLINE, "\n"},
            {Type.GLOBAL, "$Foo"},
            {Type.NEWLINE, "\n"},
            {Type.GLOBAL, "$dotAfter"},
            {Type.DOT, "."},
            {Type.NEWLINE, "\n"},
            {Type.GLOBAL, "$@"},
            {Type.NEWLINE, "\n"},
            {Type.GLOBAL, "$a"},
            {Type.EOF, ""},
        };

        Lexer lexer = Lexers.new_(input);

        for (int pos = 0; pos < tests.length; pos++) {
            Type expectedType = (Type) tests[pos][0];
            String expectedLiteral = (String) tests[pos][1];
            assertTrue(lexer.hasNext(), "Unexpected EOF at " + lexer.pos);
            Token token = lexer.nextToken();
            assertEquals(expectedType, token.type(),
                "Expected token with type " + expectedType + " at position " + pos + ", got type " + token.type());
            assertEquals(expectedLiteral, token.literal(),
                "Expected token with literal \"" + expectedLiteral + "\" at position " + pos + ", got literal \"" + token.literal() + "\"");
        }
    }
}
