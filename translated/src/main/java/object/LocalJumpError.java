package object;

// go: object.LocalJumpError
public final class LocalJumpError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.LocalJumpError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.LocalJumpError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.LocalJumpError.Error
    public String error() {
        return message;
    }

    // go: object.LocalJumpError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.LocalJumpError.Class
    public RubyClass class_() {
        return ObjectPackage.notImplementedErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
