package evaluator;

// go: evaluator.executionContext
final class executionContext {
    go.token.File file;
    frame frame = new frame("", new go.token.Position());

    // go: evaluator.executionContext.addStackFrame
    void addStackFrame(String name, int position) {
        throw new Error("TODO: evaluator.executionContext.addStackFrame");
    }

    // go: evaluator.executionContext.String
    public String string() {
        throw new Error("TODO: evaluator.executionContext.String");
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
