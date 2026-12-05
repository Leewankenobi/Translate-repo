package object;

// go: object.NotImplementedError
public final class NotImplementedError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.NotImplementedError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.NotImplementedError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.NotImplementedError.Error
    public String error() {
        return message;
    }

    // go: object.NotImplementedError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.NotImplementedError.Class
    public RubyClass class_() {
        return ObjectPackage.notImplementedErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
