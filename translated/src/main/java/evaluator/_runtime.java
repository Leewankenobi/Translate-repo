package evaluator;

import java.util.ArrayList;
import java.util.List;

// go: evaluator._runtime
final class _runtime implements runtime {
    go.token.File currentFile;
    executionContext currentContext;
    List<executionContext> stack;

    // go: evaluator._runtime.addFile
    @Override
    public void addFile(go.token.File file) {
        currentFile = file;
        if (stack == null || stack.isEmpty()) {
            executionContext ctx = new executionContext();
            ctx.file = file;
            try {
                ctx.addStackFrame("<main>", 1);
            } catch (RuntimeException e) {
                // Go discards the error of addStackFrame here; the frame stays unset.
            }
            currentContext = ctx;
            if (stack == null) {
                stack = new ArrayList<>(); // Go's nil slice: append works on it
            }
            stack.add(ctx);
        }
    }

    // go: evaluator._runtime.pushToStack
    @Override
    public void pushToStack(String name, int position) {
        executionContext ctx = new executionContext();
        ctx.file = currentFile;
        try {
            ctx.addStackFrame(name, position);
        } catch (RuntimeException e) {
            // Go discards the error of addStackFrame here; the frame stays unset.
        }
        currentContext = ctx;
        if (stack == null) {
            stack = new ArrayList<>(); // Go's nil slice: append works on it
        }
        stack.add(ctx);
    }

    // go: evaluator._runtime.popFromStack
    @Override
    public void popFromStack() {
        stack.remove(stack.size() - 1);
        currentContext = stack.get(stack.size() - 1);
    }

    // go: evaluator._runtime.String
    @Override
    public String string() {
        StringBuilder out = new StringBuilder();
        if (stack != null) {
            for (executionContext ctx : stack) {
                out.append(ctx.string()).append('\n');
            }
        }
        return out.toString();
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
