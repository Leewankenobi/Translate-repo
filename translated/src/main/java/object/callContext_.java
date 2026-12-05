package object;

import java.util.function.BiFunction;

// go: object.callContext
final class callContext_ implements CallContext {
    Environment env;
    BiFunction<ast.Node, Environment, RubyObject> eval;
    RubyObject receiver;

    // go: object.callContext.Env
    public Environment env() {
        return env;
    }

    // go: object.callContext.Eval
    public RubyObject eval(ast.Node node, Environment env) {
        return eval.apply(node, env);
    }

    // go: object.callContext.Receiver
    public RubyObject receiver() {
        return receiver;
    }
}
