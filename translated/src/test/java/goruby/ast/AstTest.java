package goruby.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import goruby.token.Token;
import goruby.token.Tokens;
import goruby.token.Type;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AstTest {

    // Structural deep equality (Go reflect.DeepEqual): fields compared recursively,
    // nil == null, identical references equal; independent of the code under test.
    static boolean deepEqual(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass() != b.getClass()) return false;
        if (a instanceof String || a instanceof Number || a instanceof Boolean
                || a instanceof Character || a instanceof Enum || a instanceof Token) {
            return a.equals(b);
        }
        if (a instanceof List<?> la) {
            List<?> lb = (List<?>) b;
            if (la.size() != lb.size()) return false;
            for (int i = 0; i < la.size(); i++) {
                if (!deepEqual(la.get(i), lb.get(i))) return false;
            }
            return true;
        }
        try {
            for (Field f : a.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                if (!deepEqual(f.get(a), f.get(b))) return false;
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        return true;
    }

    private static IntegerLiteral intLit(long v) {
        IntegerLiteral l = new IntegerLiteral();
        l.value = v;
        return l;
    }

    private static IntegerLiteral intLit(long v, Token t) {
        IntegerLiteral l = intLit(v);
        l.token = t;
        return l;
    }

    private static Identifier ident(String v) {
        Identifier i = new Identifier();
        i.value = v;
        return i;
    }

    private static Assignment assign(Expression l, Expression r) {
        Assignment a = new Assignment();
        a.left = l;
        a.right = r;
        return a;
    }

    private static ExpressionStatement exprStmt(Expression e) {
        ExpressionStatement s = new ExpressionStatement();
        s.expression = e;
        return s;
    }

    private static InfixExpression infix(Token t, Expression l, String op, Expression r) {
        InfixExpression i = new InfixExpression();
        if (t != null) i.token = t;
        i.left = l;
        i.operator = op;
        i.right = r;
        return i;
    }

    private static Program program(Statement... stmts) {
        Program p = new Program();
        for (Statement s : stmts) p.statements.add(s);
        return p;
    }

    // go: ast.TestString
    @org.junit.jupiter.api.Order(1)
    @org.junit.jupiter.api.Test
    void testString() {
        Program program = program(exprStmt(assign(
                identTok("myVar"), identTok("anotherVar"))));
        assertEquals("myVar = anotherVar", program.toString());
    }

    private static Identifier identTok(String v) {
        Identifier i = new Identifier();
        i.token = new Token(Type.IDENT, v, 0);
        i.value = v;
        return i;
    }

    static Stream<Arguments> equalCases() {
        IntegerLiteral intLiteralPointer = intLit(89);
        return Stream.of(
                Arguments.of("pointer equal", intLiteralPointer, intLiteralPointer, true),
                Arguments.of("literal value equal", intLit(17), intLit(17), true),
                Arguments.of("literal value with same tokens equal",
                        intLit(17, Tokens.newToken(Type.INT, "17", 32)),
                        intLit(17, Tokens.newToken(Type.INT, "17", 32)), true),
                Arguments.of("literal value with different tokens equal",
                        intLit(17, Tokens.newToken(Type.INT, "17", 32)),
                        intLit(17, Tokens.newToken(Type.INT, "17", 68)), true),
                Arguments.of("complex ast value equal",
                        infix(null, intLit(17), "+", intLit(42)),
                        infix(null, intLit(17), "+", intLit(42)), true),
                Arguments.of("complex ast value not equal",
                        infix(null, intLit(17), "+", intLit(42)),
                        infix(null, intLit(22), "-", intLit(54)), false),
                Arguments.of("complex ast value with different Tokens equal",
                        infix(Tokens.newToken(Type.PLUS, "+", 77), intLit(17), "+", intLit(42)),
                        infix(Tokens.newToken(Type.PLUS, "+", 999), intLit(17), "+", intLit(42)), true),
                Arguments.of("different ast nodes with same stringification do not equal",
                        exprStmt(infix(Tokens.newToken(Type.PLUS, "+", 77), intLit(17), "+", intLit(42))),
                        infix(Tokens.newToken(Type.PLUS, "+", 999), intLit(17), "+", intLit(42)), false),
                Arguments.of("same ast nodes with same stringification but different content do not equal",
                        block(
                                exprStmt(infix(Tokens.newToken(Type.PLUS, "+", 77), intLit(17), "+", intLit(42))),
                                null,
                                exprStmt(intLit(2))),
                        block(
                                exprStmt(infix(Tokens.newToken(Type.PLUS, "+", 77), intLit(17), "+", intLit(42))),
                                exprStmt(intLit(2))),
                        false));
    }

    private static BlockStatement block(Statement... stmts) {
        BlockStatement b = new BlockStatement();
        for (Statement s : stmts) b.statements.add(s);
        return b;
    }

    // go: ast.Test_Equal
    @org.junit.jupiter.api.Order(2)
    @ParameterizedTest(name = "{0}")
    @MethodSource("equalCases")
    void testEqual(String desc, Node x, Node y, boolean equal) {
        boolean ok = Asts.equal(x, y);
        assertEquals(equal, ok, "Expected Equal to return " + equal + ", got " + ok);
    }

    // go: ast.Test_Parent
    @org.junit.jupiter.api.Order(3)
    @org.junit.jupiter.api.Test
    void testParent() {
        { // parent found
            Assignment child = assign(ident("x"), intLit(2));
            ExpressionStatement parent = exprStmt(child);
            Program root = program(exprStmt(intLit(3)), parent);

            Optional<Node> p = Asts.parent(root, child);

            assertTrue(p.isPresent(), "Expected child not to be contained within root");
            assertTrue(deepEqual(parent, p.get()), "Expected parent to equal " + parent + " got " + p.get());
        }
        { // parent is root
            Program root = program(exprStmt(intLit(3)));

            Optional<Node> p = Asts.parent(root, root);

            assertFalse(p.isPresent(), "Expected bool to return false");
        }
        { // child not found
            Program root = program(
                    exprStmt(intLit(3)),
                    exprStmt(assign(ident("x"), intLit(2))));

            Optional<Node> p = Asts.parent(root, intLit(3));

            assertFalse(p.isPresent(), "Expected child to be contained within root, was not");
        }
    }

    // go: ast.Test_Path
    @org.junit.jupiter.api.Order(4)
    @org.junit.jupiter.api.Test
    void testPath() {
        { // child found
            Assignment child = assign(ident("x"), intLit(2));
            Program root = program(exprStmt(intLit(3)), exprStmt(child));

            Optional<LinkedList<Node>> path = Asts.path(root, child);

            assertTrue(path.isPresent(), "Expected child to be contained within root, was not");

            LinkedList<Node> expected = new LinkedList<>();
            expected.add(root);
            expected.add(root.statements.get(1));
            expected.add(child);

            assertTrue(deepEqual(expected, path.get()), "Expected AST path to equal " + expected + " got " + path.get());
        }
        { // child not found
            Program root = program(
                    exprStmt(intLit(3)),
                    exprStmt(assign(ident("x"), intLit(2))));

            Optional<LinkedList<Node>> path = Asts.path(root, intLit(3));

            assertFalse(path.isPresent(), "Expected child not to be contained within root");
        }
    }

    // go: ast.Test_treeToList
    @org.junit.jupiter.api.Order(5)
    @org.junit.jupiter.api.Test
    void testTreeToList() {
        Program root = program(
                exprStmt(intLit(3)),
                exprStmt(assign(ident("x"), intLit(2))));

        LinkedList<Node> actual = Asts.treeToLinkedList(root);

        List<Node> expected = new LinkedList<>();
        expected.add(root);
        expected.add(exprStmt(intLit(3)));
        expected.add(intLit(3));
        expected.add(exprStmt(assign(ident("x"), intLit(2))));
        expected.add(assign(ident("x"), intLit(2)));
        expected.add(ident("x"));
        expected.add(intLit(2));

        assertTrue(deepEqual(expected, actual), "Expected list to equal " + expected + " got " + actual);
    }

    // go: ast.Test_Contains
    @org.junit.jupiter.api.Order(6)
    @org.junit.jupiter.api.Test
    void testContains() {
        { // found
            IntegerLiteral needle = intLit(1);
            ExpressionStatement statement = exprStmt(needle);

            assertTrue(Asts.contains(statement, needle), "Expected node to be within statement, was not");
        }
        { // not the same pointer
            IntegerLiteral needle = intLit(1);
            ExpressionStatement statement = exprStmt(needle);

            assertFalse(Asts.contains(statement, intLit(1)), "Expected node not to be within statement");
        }
        { // not found
            IntegerLiteral needle = intLit(3);
            StringLiteral s = new StringLiteral();
            s.value = "bar";
            ExpressionStatement statement = exprStmt(assign(ident("foo"), s));

            assertFalse(Asts.contains(statement, needle), "Expected node not to be within statement");
        }
    }
}
