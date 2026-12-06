package goruby.object;

// go: object.method
final class Method implements RubyMethod {
    MethodVisibility visibility = MethodVisibility.PUBLIC_METHOD;
    Objects.MethodFn fn;

    // go: object.method.Call
    @Override
    public RubyObject call(CallContext context, RubyObject... args) {
        return fn.apply(context, args);
    }

    // go: object.method.Visibility
    @Override
    public MethodVisibility visibility() {
        return visibility;
    }
}
