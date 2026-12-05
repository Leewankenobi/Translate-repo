package object;

/** ReturnValue represents a wrapper object for a return statement. It is no real Ruby object and only used within the interpreter evaluation. */
// go: object.ReturnValue
public final class ReturnValue implements RubyObject {
    public RubyObject value;

    // go: object.ReturnValue.Type
    public String type() {
        return ObjectPackage.RETURN_VALUE_OBJ;
    }

    // go: object.ReturnValue.Inspect
    public String inspect() {
        return value.inspect();
    }

    // go: object.ReturnValue.Class
    public RubyClass class_() {
        return value.class_();
    }
}
