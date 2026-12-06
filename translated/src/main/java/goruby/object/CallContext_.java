package goruby.object;

// go: object.callContext
final class CallContext_ implements CallContext {
    Environment env;
    java.util.function.BiFunction<goruby.ast.Node, Environment, RubyObject> eval;
    RubyObject receiver;

    // go: object.callContext.Env
    @Override
    public Environment env() {
        return env;
    }

    // go: object.callContext.Eval
    @Override
    public RubyObject eval(goruby.ast.Node node, Environment env) {
        return eval.apply(node, env);
    }

    // go: object.callContext.Receiver
    @Override
    public RubyObject receiver() {
        return receiver;
    }
}
