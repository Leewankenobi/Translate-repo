package object;

// go: object.NameError
public final class NameError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.NameError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.NameError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.NameError.Error
    public String error() {
        return message;
    }

    // go: object.NameError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.NameError.Class
    public RubyClass class_() {
        return ObjectPackage.nameErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
