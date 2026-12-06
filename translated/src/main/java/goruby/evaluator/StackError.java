package goruby.evaluator;

import goruby.ast.Asts;
import goruby.ast.Node;
import java.util.LinkedList;
import java.util.Optional;

// go: evaluator.stackError
final class StackError extends RuntimeException {
    Throwable underlyingError;
    Node node;
    Node root;
    goruby.gotoken.File file;

    // go: evaluator.stackError.Cause
    @Override
    public synchronized Throwable getCause() {
        return underlyingError;
    }

    // go: evaluator.stackError.Error
    @Override
    public String getMessage() {
        return underlyingError.getMessage();
    }

    // go: evaluator.stackError.buildStack
    void buildStack() {
        Optional<LinkedList<Node>> path = Asts.path(root, node);
        if (path.isEmpty()) {
            return;
        }
        for (Node n : path.get()) {
            goruby.gotoken.Position pos = file.position(n.pos());
            System.out.println(pos.toString());
            // Go's %#v (Go-syntax dump of the struct) has no Java equivalent; the node's toString is printed.
            System.out.println("Node: " + n);
        }
    }
}
