package goruby.evaluator;

// go: evaluator.frame
record Frame(String context, goruby.gotoken.Position position) {
    // go: evaluator.frame.String
    @Override
    public String toString() {
        return String.format("%s:in `%s'", position, context);
    }
}
