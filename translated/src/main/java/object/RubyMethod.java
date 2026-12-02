package object;

/** RubyMethod defines a Ruby method. */
// go: object.RubyMethod
public interface RubyMethod {
    RubyObject call(CallContext context, RubyObject... args);

    int visibility();
}
