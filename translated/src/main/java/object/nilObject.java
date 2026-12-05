package object;

// go: object.nilObject
final class nilObject implements RubyObject {

    // go: object.nilObject.Inspect
    public String inspect() {
        return "nil";
    }

    // go: object.nilObject.Type
    public String type() {
        return ObjectPackage.NIL_OBJ;
    }

    // go: object.nilObject.Class
    public RubyClass class_() {
        return ObjectPackage.nilClass;
    }
}
