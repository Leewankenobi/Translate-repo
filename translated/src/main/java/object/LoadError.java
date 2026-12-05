package object;

// go: object.LoadError
public final class LoadError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.LoadError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.LoadError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.LoadError.Error
    public String error() {
        return message;
    }

    // go: object.LoadError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.LoadError.Class
    public RubyClass class_() {
        return ObjectPackage.loadErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
