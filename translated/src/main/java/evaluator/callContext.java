package evaluator;

/** Pointer struct embedding {@code object.CallContext}. */
// go: evaluator.callContext
final class callContext implements object.CallContext {
    /** Embedded field. */
    public object.CallContext callContext;

    /** Promoted from the embedded CallContext. */
    @Override
    public object.Environment env() {
        return callContext.env();
    }

    /** Promoted from the embedded CallContext. */
    @Override
    public object.RubyObject receiver() {
        return callContext.receiver();
    }

    // go: evaluator.callContext.Eval
    @Override
    public object.RubyObject eval(ast.Node node, object.Environment env) {
        throw new Error("TODO: evaluator.callContext.Eval");
    }
}
