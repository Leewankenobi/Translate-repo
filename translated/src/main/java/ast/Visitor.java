package ast;

/** Invoked by Walk for each node encountered; the returned visitor (null to stop) visits the children. */
// go: ast.Visitor
public interface Visitor {
    Visitor visit(Node node);
}
