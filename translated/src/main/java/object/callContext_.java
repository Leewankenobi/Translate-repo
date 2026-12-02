package object;

import java.util.function.BiFunction;

// go: object.callContext
final class callContext_ implements CallContext {
    Environment env;
    BiFunction<ast.Node, Environment, RubyObject> eval;
    RubyObject receiver;

    // go: object.callContext.Env
    public Environment env() {
        throw new Error("TODO: object.callContext.Env");
    }

    // go: object.callContext.Eval
    public RubyObject eval(ast.Node node, Environment env) {
        throw new Error("TODO: object.callContext.Eval");
    }

    // go: object.callContext.Receiver
    public RubyObject receiver() {
        throw new Error("TODO: object.callContext.Receiver");
    }
}
