package goruby.ast;

import java.util.function.Function;

/** Adapter allowing ordinary functions to be used as Visitors. */
// go: ast.VisitorFunc
public record VisitorFunc(Function<Node, Visitor> f) implements Visitor {
    // go: ast.VisitorFunc.Visit
    @Override
    public Visitor visit(Node n) {
        return f.apply(n);
    }
}
