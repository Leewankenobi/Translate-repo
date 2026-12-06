package goruby.object;

/** Represents an Object in Ruby (Go field `_ int` only forced uniqueness). */
// go: object.Object
public final class Object_ implements RubyObject {
    // go: object.Object.Inspect
    @Override
    public String inspect() {
        return "";
    }

    // go: object.Object.Type
    @Override
    public Type type() {
        return Type.OBJECT_OBJ;
    }

    // go: object.Object.Class
    @Override
    public RubyClass class_() {
        return Objects.objectClass;
    }
}
