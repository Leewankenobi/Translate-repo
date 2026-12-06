package goruby.ast;

/** Represents a node within the AST. All node types implement Node. */
// go: ast.Node
public interface Node {
    /** Position of first character belonging to the node. */
    int pos();

    /** Position of first character immediately after the node. */
    int end();

    /** The literal of the node. */
    String tokenLiteral();

    /** A string representation of the node. */
    @Override
    String toString();
}
