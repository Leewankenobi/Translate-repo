package object;

// go: object.StandardError
public final class StandardError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.StandardError.Type
    public String type() {
        throw new Error("TODO: object.StandardError.Type");
    }

    // go: object.StandardError.Inspect
    public String inspect() {
        throw new Error("TODO: object.StandardError.Inspect");
    }

    // go: object.StandardError.Error
    public String error() {
        throw new Error("TODO: object.StandardError.Error");
    }

    // go: object.StandardError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.StandardError.setErrorMessage");
    }

    // go: object.StandardError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.StandardError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
