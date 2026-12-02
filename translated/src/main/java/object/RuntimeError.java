package object;

// go: object.RuntimeError
public final class RuntimeError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.RuntimeError.Type
    public String type() {
        throw new Error("TODO: object.RuntimeError.Type");
    }

    // go: object.RuntimeError.Inspect
    public String inspect() {
        throw new Error("TODO: object.RuntimeError.Inspect");
    }

    // go: object.RuntimeError.Error
    public String error() {
        throw new Error("TODO: object.RuntimeError.Error");
    }

    // go: object.RuntimeError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.RuntimeError.setErrorMessage");
    }

    // go: object.RuntimeError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.RuntimeError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
