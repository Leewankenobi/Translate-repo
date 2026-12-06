package goruby.object;

/** Represents a type of an object. Value type: equality by string, like Go. */
// go: object.Type
public record Type(String value) {
    // go: object.EIGENCLASS_OBJ
    public static final Type EIGENCLASS_OBJ = new Type("EIGENCLASS");

    // go: object.FUNCTION_OBJ
    public static final Type FUNCTION_OBJ = new Type("FUNCTION");

    // go: object.RETURN_VALUE_OBJ
    public static final Type RETURN_VALUE_OBJ = new Type("RETURN_VALUE");

    // go: object.BASIC_OBJECT_OBJ
    public static final Type BASIC_OBJECT_OBJ = new Type("BASIC_OBJECT");

    // go: object.OBJECT_OBJ
    public static final Type OBJECT_OBJ = new Type("OBJECT");

    // go: object.CLASS_OBJ
    public static final Type CLASS_OBJ = new Type("CLASS");

    // go: object.CLASS_INSTANCE_OBJ
    public static final Type CLASS_INSTANCE_OBJ = new Type("CLASS");

    // go: object.ARRAY_OBJ
    public static final Type ARRAY_OBJ = new Type("ARRAY");

    // go: object.HASH_OBJ
    public static final Type HASH_OBJ = new Type("HASH");

    // go: object.INTEGER_OBJ
    public static final Type INTEGER_OBJ = new Type("INTEGER");

    // go: object.STRING_OBJ
    public static final Type STRING_OBJ = new Type("STRING");

    // go: object.SYMBOL_OBJ
    public static final Type SYMBOL_OBJ = new Type("SYMBOL");

    // go: object.BOOLEAN_OBJ
    public static final Type BOOLEAN_OBJ = new Type("BOOLEAN");

    // go: object.NIL_OBJ
    public static final Type NIL_OBJ = new Type("NIL");

    // go: object.NIL_CLASS_OBJ
    public static final Type NIL_CLASS_OBJ = new Type("NIL_CLASS");

    // go: object.EXCEPTION_OBJ
    public static final Type EXCEPTION_OBJ = new Type("EXCEPTION");

    // go: object.MODULE_OBJ
    public static final Type MODULE_OBJ = new Type("MODULE");

    // go: object.SELF
    public static final Type SELF = new Type("SELF");

    @Override
    public String toString() {
        return value;
    }
}
