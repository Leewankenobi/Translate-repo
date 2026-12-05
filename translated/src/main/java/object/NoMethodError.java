package object;

// go: object.NoMethodError
public final class NoMethodError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.NoMethodError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.NoMethodError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.NoMethodError.Error
    public String error() {
        return message;
    }

    // go: object.NoMethodError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.NoMethodError.Class
    public RubyClass class_() {
        return ObjectPackage.noMethodErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
