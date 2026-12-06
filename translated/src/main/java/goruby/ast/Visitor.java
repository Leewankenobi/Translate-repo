package goruby.ast;

/** Visit is invoked for each node encountered by Walk. */
// go: ast.Visitor
public interface Visitor {
    Visitor visit(Node node);
}
