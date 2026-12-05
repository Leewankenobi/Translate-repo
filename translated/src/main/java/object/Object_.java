package object;

// go: object.Object
public final class Object_ implements RubyObject {
    // Go blank uniqueness field omitted: Java objects are always distinct.

    // go: object.Object.Inspect
    public String inspect() {
        return "";
    }

    // go: object.Object.Type
    public String type() {
        return ObjectPackage.OBJECT_OBJ;
    }

    // go: object.Object.Class
    public RubyClass class_() {
        return ObjectPackage.objectClass;
    }
}
