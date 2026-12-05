package evaluator;

// go: evaluator.executionContext
final class executionContext {
    go.token.File file;
    frame frame = new frame("", new go.token.Position());

    // go: evaluator.executionContext.addStackFrame
    void addStackFrame(String name, int position) {
        go.token.Position epos = file.position(position);
        if (epos.filename.isEmpty() || !epos.isValid()) {
            throw new RuntimeException("Error finding context within file \"" + file.name().replace("\\", "\\\\").replace("\"", "\\\"") + "\"");
        }
        frame = new frame(name, epos);
    }

    // go: evaluator.executionContext.String
    public String string() {
        return frame.string() + "\n";
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
