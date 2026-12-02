package ast;

import java.io.Writer;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Package-level declarations of Go package ast. */
public final class AstPackage {
    private AstPackage() {}

    // go: ast.IsLiteral
    public static boolean isLiteral(Node n) {
        throw new Error("TODO: ast.IsLiteral");
    }

    // go: ast.Equal
    public static boolean equal(Node a, Node b) {
        throw new Error("TODO: ast.Equal");
    }

    // go: ast.compareTrees
    static boolean compareTrees(Node a, Node b) {
        throw new Error("TODO: ast.compareTrees");
    }

    // go: ast.compare
    static boolean compare(Node... nodes) {
        throw new Error("TODO: ast.compare");
    }

    // go: ast.NotNilFilter
    public static boolean notNilFilter(String ignored, Object v) {
        throw new Error("TODO: ast.NotNilFilter");
    }

    // go: ast.Fprint
    public static void fprint(Writer w, Object x, FieldFilter f) {
        throw new Error("TODO: ast.Fprint");
    }

    // go: ast.Print
    public static void print(Object x) {
        throw new Error("TODO: ast.Print");
    }

    // go: ast.Parent
    public static Optional<Node> parent(Node root, Node child) {
        throw new Error("TODO: ast.Parent");
    }

    // go: ast.Path
    public static Optional<LinkedList<Node>> path(Node root, Node child) {
        throw new Error("TODO: ast.Path");
    }

    // go: ast.treeToLinkedList
    static LinkedList<Node> treeToLinkedList(Node node) {
        throw new Error("TODO: ast.treeToLinkedList");
    }

    // go: ast.Contains
    public static boolean contains(Node root, Node child) {
        throw new Error("TODO: ast.Contains");
    }

    // go: ast.WalkEmit
    public static Iterator<Node> walkEmit(Node root) {
        throw new Error("TODO: ast.WalkEmit");
    }

    // go: ast.walkParameterList
    static void walkParameterList(Visitor v, List<FunctionParameter> list) {
        throw new Error("TODO: ast.walkParameterList");
    }

    // go: ast.walkIdentifierList
    static void walkIdentifierList(Visitor v, List<Identifier> list) {
        throw new Error("TODO: ast.walkIdentifierList");
    }

    // go: ast.walkExprList
    static void walkExprList(Visitor v, List<Expression> list) {
        throw new Error("TODO: ast.walkExprList");
    }

    // go: ast.walkStmtList
    static void walkStmtList(Visitor v, List<Statement> list) {
        throw new Error("TODO: ast.walkStmtList");
    }

    // go: ast.Walk
    public static void walk(Visitor v, Node node) {
        throw new Error("TODO: ast.Walk");
    }

    // go: ast.Inspect
    public static void inspect(Node node, Predicate<Node> f) {
        throw new Error("TODO: ast.Inspect");
    }

    // go: ast.encloseInParensIfNeeded
    static String encloseInParensIfNeeded(Expression expr) {
        throw new Error("TODO: ast.encloseInParensIfNeeded");
    }
}
