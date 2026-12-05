package object;

// go: object.method
final class method implements RubyMethod {
    int visibility;
    MethodFunc fn;

    // go: object.method.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        return fn.invoke(context, args);
    }

    // go: object.method.Visibility
    public int visibility() {
        return visibility;
    }
}
