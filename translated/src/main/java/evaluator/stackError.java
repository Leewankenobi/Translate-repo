package evaluator;

import ast.AstPackage;
import java.util.LinkedList;
import java.util.Optional;

/** Pointer struct implementing {@code error}: unchecked exception with identity semantics. */
// go: evaluator.stackError
final class stackError extends RuntimeException {
    Throwable underlyingError;
    ast.Node node;
    ast.Node root;
    go.token.File file;

    // go: evaluator.stackError.Cause
    public Throwable cause() {
        return underlyingError;
    }

    // go: evaluator.stackError.Error
    public String error() {
        // Go's underlyingError.Error(): every error type's toString() returns its error() text.
        return underlyingError.toString();
    }

    // go: evaluator.stackError.buildStack
    void buildStack() {
        Optional<LinkedList<ast.Node>> path = AstPackage.path(root, node);
        if (path.isEmpty()) {
            return;
        }
        for (ast.Node n : path.get()) {
            go.token.Position pos = file.position(n.pos());
            System.out.println(pos.string());
            System.out.println("Node: " + n);
            // ast.Print(nil, n)
        }
    }

    /** Go prints an error through Error. */
    @Override
    public String toString() {
        return error();
    }
}
