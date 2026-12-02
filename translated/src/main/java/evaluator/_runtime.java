package evaluator;

import java.util.List;

// go: evaluator._runtime
final class _runtime implements runtime {
    go.token.File currentFile;
    executionContext currentContext;
    List<executionContext> stack;

    // go: evaluator._runtime.addFile
    @Override
    public void addFile(go.token.File file) {
        throw new Error("TODO: evaluator._runtime.addFile");
    }

    // go: evaluator._runtime.pushToStack
    @Override
    public void pushToStack(String name, int position) {
        throw new Error("TODO: evaluator._runtime.pushToStack");
    }

    // go: evaluator._runtime.popFromStack
    @Override
    public void popFromStack() {
        throw new Error("TODO: evaluator._runtime.popFromStack");
    }

    // go: evaluator._runtime.String
    @Override
    public String string() {
        throw new Error("TODO: evaluator._runtime.String");
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
