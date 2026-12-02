package evaluator;

/** Value struct: record. */
// go: evaluator.frame
record frame(String context, go.token.Position position) {

    // go: evaluator.frame.String
    public String string() {
        throw new Error("TODO: evaluator.frame.String");
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
