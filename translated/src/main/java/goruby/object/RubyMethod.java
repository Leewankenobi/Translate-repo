package goruby.object;

/** Defines a Ruby method. */
// go: object.RubyMethod
public interface RubyMethod {
    RubyObject call(CallContext context, RubyObject... args);

    MethodVisibility visibility();
}
