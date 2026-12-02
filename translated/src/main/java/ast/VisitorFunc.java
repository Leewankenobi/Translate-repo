package ast;

import java.util.function.Function;

/** Go named func type with methods: a class wrapping the function in {@code f}. */
// go: ast.VisitorFunc
public final class VisitorFunc implements Visitor {
    final Function<Node, Visitor> f;

    public VisitorFunc(Function<Node, Visitor> f) {
        this.f = f;
    }

    // go: ast.VisitorFunc.Visit
    @Override
    public Visitor visit(Node n) {
        throw new Error("TODO: ast.VisitorFunc.Visit");
    }
}
