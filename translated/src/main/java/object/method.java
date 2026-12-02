package object;

// go: object.method
final class method implements RubyMethod {
    int visibility;
    MethodFunc fn;

    // go: object.method.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.method.Call");
    }

    // go: object.method.Visibility
    public int visibility() {
        throw new Error("TODO: object.method.Visibility");
    }
}
