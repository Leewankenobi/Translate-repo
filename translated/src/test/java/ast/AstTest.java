package ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import token.Token;
import token.TokenPackage;

class AstTest {

    // ---- helpers (Go composite literals / reflect.DeepEqual) ----

    private static IntegerLiteral intLit(long v) {
        IntegerLiteral n = new IntegerLiteral();
        n.value = v;
        return n;
    }

    private static Identifier ident(String v) {
        Identifier n = new Identifier();
        n.value = v;
        return n;
    }

    private static StringLiteral strLit(String v) {
        StringLiteral n = new StringLiteral();
        n.value = v;
        return n;
    }

    private static Assignment assign(Expression l, Expression r) {
        Assignment n = new Assignment();
        n.left = l;
        n.right = r;
        return n;
    }

    private static ExpressionStatement exprStmt(Expression e) {
        ExpressionStatement n = new ExpressionStatement();
        n.expression = e;
        return n;
    }

    private static InfixExpression infix(Token t, Expression l, String op, Expression r) {
        InfixExpression n = new InfixExpression();
        n.token = t;
        n.left = l;
        n.operator = op;
        n.right = r;
        return n;
    }

    /** Statements list; accepts null elements like a Go slice of interfaces. */
    private static List<Statement> stmts(Statement... s) {
        return new ArrayList<>(Arrays.asList(s));
    }

    private static Program program(Statement... s) {
        Program p = new Program();
        p.statements = stmts(s);
        return p;
    }

    private static LinkedList<Node> list(Node... n) {
        return new LinkedList<>(Arrays.asList(n));
    }

    /** Go reflect.DeepEqual: structural comparison of nodes (pointer structs have no equals). */
    private static boolean deepEqual(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass() != b.getClass()) return false;
        if (a instanceof List<?> la) {
            List<?> lb = (List<?>) b;
            if (la.size() != lb.size()) return false;
            for (int i = 0; i < la.size(); i++) {
                if (!deepEqual(la.get(i), lb.get(i))) return false;
            }
            return true;
        }
        if (a instanceof Node) {
            try {
                for (Field f : a.getClass().getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    if (!deepEqual(f.get(a), f.get(b))) return false;
                }
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
            return true;
        }
        return a.equals(b);
    }

    private static void assertDeepEqual(Object expected, Object actual) {
        if (!deepEqual(expected, actual)) {
            fail("Expected\n" + expected + "\n\tgot\n" + actual);
        }
    }

    // ---- tests ----

    // go: ast.TestString
    @org.junit.jupiter.api.Order(1)
    @Test
    void TestString() {
        Identifier left = ident("myVar");
        left.token = new Token(TokenPackage.IDENT, "myVar", 0);
        Identifier right = ident("anotherVar");
        right.token = new Token(TokenPackage.IDENT, "anotherVar", 0);
        Program program = program(exprStmt(assign(left, right)));
        assertEquals("myVar = anotherVar", program.string());
    }

    private record EqualCase(String desc, Supplier<Node> x, Supplier<Node> y, boolean equal) {}

    // go: ast.Test_Equal
    @org.junit.jupiter.api.Order(2)
    @TestFactory
    Stream<DynamicTest> Test_Equal() {
        IntegerLiteral intLiteralPointer = intLit(89);
        List<EqualCase> cases = List.of(
            new EqualCase("pointer equal", () -> intLiteralPointer, () -> intLiteralPointer, true),
            new EqualCase("literal value equal", () -> intLit(17), () -> intLit(17), true),
            new EqualCase("literal value with same tokens equal",
                () -> {
                    IntegerLiteral n = intLit(17);
                    n.token = TokenPackage.newToken(TokenPackage.INT, "17", 32);
                    return n;
                },
                () -> {
                    IntegerLiteral n = intLit(17);
                    n.token = TokenPackage.newToken(TokenPackage.INT, "17", 32);
                    return n;
                },
                true),
            new EqualCase("literal value with different tokens equal",
                () -> {
                    IntegerLiteral n = intLit(17);
                    n.token = TokenPackage.newToken(TokenPackage.INT, "17", 32);
                    return n;
                },
                () -> {
                    IntegerLiteral n = intLit(17);
                    n.token = TokenPackage.newToken(TokenPackage.INT, "17", 68);
                    return n;
                },
                true),
            new EqualCase("complex ast value equal",
                () -> infix(new Token(0, "", 0), intLit(17), "+", intLit(42)),
                () -> infix(new Token(0, "", 0), intLit(17), "+", intLit(42)),
                true),
            new EqualCase("complex ast value not equal",
                () -> infix(new Token(0, "", 0), intLit(17), "+", intLit(42)),
                () -> infix(new Token(0, "", 0), intLit(22), "-", intLit(54)),
                false),
            new EqualCase("complex ast value with different Tokens equal",
                () -> infix(TokenPackage.newToken(TokenPackage.PLUS, "+", 77), intLit(17), "+", intLit(42)),
                () -> infix(TokenPackage.newToken(TokenPackage.PLUS, "+", 999), intLit(17), "+", intLit(42)),
                true),
            new EqualCase("different ast nodes with same stringification do not equal",
                () -> exprStmt(infix(TokenPackage.newToken(TokenPackage.PLUS, "+", 77), intLit(17), "+", intLit(42))),
                () -> infix(TokenPackage.newToken(TokenPackage.PLUS, "+", 999), intLit(17), "+", intLit(42)),
                false),
            new EqualCase("same ast nodes with same stringification but different content do not equal",
                () -> {
                    BlockStatement b = new BlockStatement();
                    b.statements = stmts(
                        exprStmt(infix(TokenPackage.newToken(TokenPackage.PLUS, "+", 77), intLit(17), "+", intLit(42))),
                        null,
                        exprStmt(intLit(2)));
                    return b;
                },
                () -> {
                    BlockStatement b = new BlockStatement();
                    b.statements = stmts(
                        exprStmt(infix(TokenPackage.newToken(TokenPackage.PLUS, "+", 77), intLit(17), "+", intLit(42))),
                        exprStmt(intLit(2)));
                    return b;
                },
                false));

        return cases.stream().map(tt -> dynamicTest(tt.desc(), () -> {
            boolean ok = AstPackage.equal(tt.x().get(), tt.y().get());
            assertEquals(tt.equal(), ok, "Expected Equal to return " + tt.equal() + ", got " + ok);
        }));
    }

    // go: ast.Test_Parent
    @org.junit.jupiter.api.Order(3)
    @TestFactory
    Stream<DynamicTest> Test_Parent() {
        return Stream.of(
            dynamicTest("parent found", () -> {
                Assignment child = assign(ident("x"), intLit(2));
                ExpressionStatement parent = exprStmt(child);
                Program root = program(exprStmt(intLit(3)), parent);

                Optional<Node> p = AstPackage.parent(root, child);

                assertTrue(p.isPresent(), "Expected child not to be contained within root");
                assertDeepEqual(parent, p.get());
            }),
            dynamicTest("parent is root", () -> {
                Program root = program(exprStmt(intLit(3)));

                Optional<Node> p = AstPackage.parent(root, root);

                assertTrue(p.isEmpty(), "Expected bool to return false");
            }),
            dynamicTest("child not found", () -> {
                Program root = program(
                    exprStmt(intLit(3)),
                    exprStmt(assign(ident("x"), intLit(2))));

                Optional<Node> p = AstPackage.parent(root, intLit(3));

                assertTrue(p.isEmpty(), "Expected child to be contained within root, was not");
            }));
    }

    // go: ast.Test_Path
    @org.junit.jupiter.api.Order(4)
    @TestFactory
    Stream<DynamicTest> Test_Path() {
        return Stream.of(
            dynamicTest("child found", () -> {
                Assignment child = assign(ident("x"), intLit(2));
                Program root = program(exprStmt(intLit(3)), exprStmt(child));

                Optional<LinkedList<Node>> path = AstPackage.path(root, child);

                assertTrue(path.isPresent(), "Expected child to be contained within root, was not");

                LinkedList<Node> expected = list(root, root.statements.get(1), child);
                assertDeepEqual(expected, path.get());
            }),
            dynamicTest("child not found", () -> {
                Program root = program(
                    exprStmt(intLit(3)),
                    exprStmt(assign(ident("x"), intLit(2))));

                Optional<LinkedList<Node>> path = AstPackage.path(root, intLit(3));

                assertTrue(path.isEmpty(), "Expected child not to be contained within root");
            }));
    }

    // go: ast.Test_treeToList
    @org.junit.jupiter.api.Order(5)
    @Test
    void Test_treeToList() {
        Program root = program(
            exprStmt(intLit(3)),
            exprStmt(assign(ident("x"), intLit(2))));

        LinkedList<Node> actual = AstPackage.treeToLinkedList(root);

        LinkedList<Node> expected = list(
            root,
            exprStmt(intLit(3)),
            intLit(3),
            exprStmt(assign(ident("x"), intLit(2))),
            assign(ident("x"), intLit(2)),
            ident("x"),
            intLit(2));

        assertDeepEqual(expected, actual);
    }

    // go: ast.Test_Contains
    @org.junit.jupiter.api.Order(6)
    @TestFactory
    Stream<DynamicTest> Test_Contains() {
        return Stream.of(
            dynamicTest("found", () -> {
                IntegerLiteral needle = intLit(1);
                ExpressionStatement statement = exprStmt(needle);

                boolean ok = AstPackage.contains(statement, needle);

                assertTrue(ok, "Expected node to be within statement, was not");
            }),
            dynamicTest("not the same pointer", () -> {
                IntegerLiteral needle = intLit(1);
                ExpressionStatement statement = exprStmt(needle);

                boolean ok = AstPackage.contains(statement, intLit(1));

                assertTrue(!ok, "Expected node not to be within statement");
            }),
            dynamicTest("not found", () -> {
                IntegerLiteral needle = intLit(3);
                ExpressionStatement statement = exprStmt(assign(ident("foo"), strLit("bar")));

                boolean ok = AstPackage.contains(statement, needle);

                assertTrue(!ok, "Expected node not to be within statement");
            }));
    }
}
