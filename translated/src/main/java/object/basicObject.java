package object;

/** basicObject represents a basicObject object in Ruby. (Go blank uniqueness field omitted: Java objects are always distinct.) */
// go: object.basicObject
final class basicObject implements RubyObject {

    // go: object.basicObject.Inspect
    public String inspect() {
        System.out.println("(Object doesn't support #inspect)");
        return "";
    }

    // go: object.basicObject.Type
    public String type() {
        return ObjectPackage.BASIC_OBJECT_OBJ;
    }

    // go: object.basicObject.Class
    public RubyClass class_() {
        return ObjectPackage.basicObjectClass;
    }
}
