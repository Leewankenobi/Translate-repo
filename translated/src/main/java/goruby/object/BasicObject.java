package goruby.object;

/** Represents a BasicObject in Ruby (Go field `_ int` only forced uniqueness; Java objects are distinct anyway). */
// go: object.basicObject
final class BasicObject implements RubyObject {
    // go: object.basicObject.Inspect
    @Override
    public String inspect() {
        System.out.println("(Object doesn't support #inspect)");
        return "";
    }

    // go: object.basicObject.Type
    @Override
    public Type type() {
        return Type.BASIC_OBJECT_OBJ;
    }

    // go: object.basicObject.Class
    @Override
    public RubyClass class_() {
        return Objects.basicObjectClass;
    }
}
