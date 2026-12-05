package object;

// go: object.classInstance
final class classInstance implements RubyObject {
    RubyClassObject class_;

    // go: object.classInstance.Inspect
    public String inspect() {
        return "#<" + class_.inspect() + ":0x" + Long.toHexString(System.identityHashCode(this)) + ">";
    }

    // go: object.classInstance.Class
    public RubyClass class_() {
        return class_;
    }

    // go: object.classInstance.Type
    public String type() {
        return ObjectPackage.CLASS_INSTANCE_OBJ;
    }
}
