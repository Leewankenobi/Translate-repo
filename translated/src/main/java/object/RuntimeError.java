package object;

// go: object.RuntimeError
public final class RuntimeError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.RuntimeError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.RuntimeError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.RuntimeError.Error
    public String error() {
        return message;
    }

    // go: object.RuntimeError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.RuntimeError.Class
    public RubyClass class_() {
        return ObjectPackage.runtimeErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
