package goruby.evaluator;

import goruby.ast.Node;
import goruby.object.Environment;
import goruby.object.RubyObject;

// go: evaluator.callContext
final class CallContext implements goruby.object.CallContext {
    /** Embedded object.CallContext. */
    goruby.object.CallContext callContext;

    // promoted from the embedded object.CallContext
    @Override
    public Environment env() {
        return callContext.env();
    }

    // promoted from the embedded object.CallContext
    @Override
    public RubyObject receiver() {
        return callContext.receiver();
    }

    // go: evaluator.callContext.Eval
    @Override
    public RubyObject eval(Node node, Environment env) {
        return Evaluators.eval(node, env);
    }
}
