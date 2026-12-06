package goruby.evaluator;

import java.util.ArrayList;
import java.util.List;

// go: evaluator._runtime
final class _Runtime implements Runtime_ {
    goruby.gotoken.File currentFile;
    ExecutionContext currentContext;
    List<ExecutionContext> stack = new ArrayList<>();

    // go: evaluator._runtime.addFile
    @Override
    public void addFile(goruby.gotoken.File file) {
        currentFile = file;
        if (stack.isEmpty()) {
            ExecutionContext ctx = new ExecutionContext();
            ctx.file = file;
            try {
                ctx.addStackFrame("<main>", 1);
            } catch (IllegalStateException ignored) {
                // Go discards the error returned by addStackFrame; the frame stays zero-valued.
            }
            currentContext = ctx;
            stack.add(ctx);
        }
    }

    // go: evaluator._runtime.pushToStack
    @Override
    public void pushToStack(String name, int position) {
        ExecutionContext ctx = new ExecutionContext();
        ctx.file = currentFile;
        try {
            ctx.addStackFrame(name, position);
        } catch (IllegalStateException ignored) {
            // Go discards the error returned by addStackFrame; the frame stays zero-valued.
        }
        currentContext = ctx;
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
    public String toString() {
        StringBuilder out = new StringBuilder();
        for (ExecutionContext ctx : stack) {
            out.append(ctx.toString()).append("\n");
        }
        return out.toString();
    }
}
