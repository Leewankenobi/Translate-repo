package object;

// go: object.StandardError
public final class StandardError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.StandardError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.StandardError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.StandardError.Error
    public String error() {
        return message;
    }

    // go: object.StandardError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.StandardError.Class
    public RubyClass class_() {
        return ObjectPackage.standardErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
