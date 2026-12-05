package ast;

import java.util.function.Predicate;

/** Go named func type with methods: a class wrapping the function in {@code f}. */
// go: ast.inspector
final class inspector implements Visitor {
    final Predicate<Node> f;

    inspector(Predicate<Node> f) {
        this.f = f;
    }

    // go: ast.inspector.Visit
    @Override
    public Visitor visit(Node node) {
        if (f.test(node)) {
            return this;
        }
        return null;
    }
}
