package object;

/** Go func type {@code func(RubyClassObject, ...RubyObject) (RubyObject, error)} (role: class instance builder). */
@FunctionalInterface
interface BuilderFunc {
    RubyObject invoke(RubyClassObject c, RubyObject... args);
}
