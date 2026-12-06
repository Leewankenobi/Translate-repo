package goruby.object;

// go: object.nilObject
final class NilObject implements RubyObject {
    // go: object.nilObject.Inspect
    @Override
    public String inspect() {
        return "nil";
    }

    // go: object.nilObject.Type
    @Override
    public Type type() {
        return Type.NIL_OBJ;
    }

    // go: object.nilObject.Class
    @Override
    public RubyClass class_() {
        return Objects.nilClass;
    }
}
