package goruby.evaluator;

// go: evaluator.executionContext
final class ExecutionContext {
    goruby.gotoken.File file;
    Frame frame = new Frame("", new goruby.gotoken.Position());

    // go: evaluator.executionContext.addStackFrame
    void addStackFrame(String name, int position) {
        goruby.gotoken.Position epos = file.position(position);
        if (epos.filename.isEmpty() || !epos.isValid()) {
            throw new IllegalStateException("Error finding context within file \"" + file.name() + "\"");
        }
        frame = new Frame(name, epos);
    }

    // go: evaluator.executionContext.String
    @Override
    public String toString() {
        return frame.toString() + "\n";
    }
}
