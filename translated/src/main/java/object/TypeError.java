package object;

// go: object.TypeError
public final class TypeError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.TypeError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.TypeError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.TypeError.Error
    public String error() {
        return message;
    }

    // go: object.TypeError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.TypeError.Class
    public RubyClass class_() {
        return ObjectPackage.typeErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
