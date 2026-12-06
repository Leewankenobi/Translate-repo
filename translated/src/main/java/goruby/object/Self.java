package goruby.object;

/** The value associated to `self`; wraps the object acting as self. */
// go: object.Self
public final class Self implements RubyObject {
    /** Embedded RubyObject (Go field `RubyObject`). */
    public RubyObject rubyObject;
    public Proc block;
    public String name = "";

    // go: object.Self.Type
    @Override
    public Type type() {
        return Type.SELF;
    }

    // go: object.Self.Inspect
    @Override
    public String inspect() {
        return name;
    }

    // Promoted method of the embedded RubyObject (no Go id; plain delegation).
    @Override
    public RubyClass class_() {
        return rubyObject.class_();
    }
}
