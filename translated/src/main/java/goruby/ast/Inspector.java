package goruby.ast;

import java.util.function.Predicate;

/** Unexported in Go (`inspector`): Visitor adapter used by Inspect. */
// go: ast.inspector
record Inspector(Predicate<Node> f) implements Visitor {
    // go: ast.inspector.Visit
    @Override
    public Visitor visit(Node node) {
        return f.test(node) ? this : null;
    }
}
