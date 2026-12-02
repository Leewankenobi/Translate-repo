package object;

/** ReturnValue represents a wrapper object for a return statement. It is no real Ruby object and only used within the interpreter evaluation. */
// go: object.ReturnValue
public final class ReturnValue implements RubyObject {
    public RubyObject value;

    // go: object.ReturnValue.Type
    public String type() {
        throw new Error("TODO: object.ReturnValue.Type");
    }

    // go: object.ReturnValue.Inspect
    public String inspect() {
        throw new Error("TODO: object.ReturnValue.Inspect");
    }

    // go: object.ReturnValue.Class
    public RubyClass class_() {
        throw new Error("TODO: object.ReturnValue.Class");
    }
}
