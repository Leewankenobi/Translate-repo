package object;

/** Go func type {@code func(CallContext, ...RubyObject) (RubyObject, error)} (role: body of a Ruby method). */
@FunctionalInterface
interface MethodFunc {
    RubyObject invoke(CallContext context, RubyObject... args);
}
