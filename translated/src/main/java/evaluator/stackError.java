package evaluator;

/** Pointer struct implementing {@code error}: unchecked exception with identity semantics. */
// go: evaluator.stackError
final class stackError extends RuntimeException {
    Throwable underlyingError;
    ast.Node node;
    ast.Node root;
    go.token.File file;

    // go: evaluator.stackError.Cause
    public Throwable cause() {
        throw new Error("TODO: evaluator.stackError.Cause");
    }

    // go: evaluator.stackError.Error
    public String error() {
        throw new Error("TODO: evaluator.stackError.Error");
    }

    // go: evaluator.stackError.buildStack
    void buildStack() {
        throw new Error("TODO: evaluator.stackError.buildStack");
    }

    /** Go prints an error through Error. */
    @Override
    public String toString() {
        return error();
    }
}
