package object;

/**
 * Self represents the value associated to {@code self}. It acts as a wrapper around the RubyObject and is just
 * meant to indicate that the given object is self in the given context.
 */
// go: object.Self
public final class Self implements RubyObject {
    public RubyObject rubyObject; // embedded RubyObject: the encapsuled object acting as self
    public Proc block; // the block given to the current execution binding
    public String name = ""; // The name of self in this context

    // go: object.Self.Type
    public String type() {
        throw new Error("TODO: object.Self.Type");
    }

    // go: object.Self.Inspect
    public String inspect() {
        throw new Error("TODO: object.Self.Inspect");
    }

    // Promoted method of the embedded RubyObject (no Go declaration of its own).
    @Override
    public RubyClass class_() {
        return rubyObject.class_();
    }
}
