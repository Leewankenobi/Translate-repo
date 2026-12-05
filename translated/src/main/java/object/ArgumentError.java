package object;

// go: object.ArgumentError
public final class ArgumentError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.ArgumentError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.ArgumentError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.ArgumentError.Error
    public String error() {
        return message;
    }

    // go: object.ArgumentError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.ArgumentError.Class
    public RubyClass class_() {
        return ObjectPackage.argumentErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
