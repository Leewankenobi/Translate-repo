package object;

// go: object.ZeroDivisionError
public final class ZeroDivisionError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.ZeroDivisionError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.ZeroDivisionError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.ZeroDivisionError.Error
    public String error() {
        return message;
    }

    // go: object.ZeroDivisionError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.ZeroDivisionError.Class
    public RubyClass class_() {
        return ObjectPackage.zeroDivisionErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
