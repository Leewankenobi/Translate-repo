package object;

// go: object.ZeroDivisionError
public final class ZeroDivisionError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.ZeroDivisionError.Type
    public String type() {
        throw new Error("TODO: object.ZeroDivisionError.Type");
    }

    // go: object.ZeroDivisionError.Inspect
    public String inspect() {
        throw new Error("TODO: object.ZeroDivisionError.Inspect");
    }

    // go: object.ZeroDivisionError.Error
    public String error() {
        throw new Error("TODO: object.ZeroDivisionError.Error");
    }

    // go: object.ZeroDivisionError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.ZeroDivisionError.setErrorMessage");
    }

    // go: object.ZeroDivisionError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.ZeroDivisionError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
