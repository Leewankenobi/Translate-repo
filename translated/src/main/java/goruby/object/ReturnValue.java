package goruby.object;

/** Wrapper object for a return statement; only used within the interpreter evaluation. */
// go: object.ReturnValue
public final class ReturnValue implements RubyObject {
    public RubyObject value;

    // go: object.ReturnValue.Type
    @Override
    public Type type() {
        return Type.RETURN_VALUE_OBJ;
    }

    // go: object.ReturnValue.Inspect
    @Override
    public String inspect() {
        return value.inspect();
    }

    // go: object.ReturnValue.Class
    @Override
    public RubyClass class_() {
        return value.class_();
    }
}
