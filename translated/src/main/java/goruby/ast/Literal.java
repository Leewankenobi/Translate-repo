package goruby.ast;

/** Unexported in Go (`literal`): marks literal nodes. */
// go: ast.literal
interface Literal extends Node {
    void literalNode();
}
