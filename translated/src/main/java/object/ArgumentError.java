package object;

// go: object.ArgumentError
public final class ArgumentError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.ArgumentError.Type
    public String type() {
        throw new Error("TODO: object.ArgumentError.Type");
    }

    // go: object.ArgumentError.Inspect
    public String inspect() {
        throw new Error("TODO: object.ArgumentError.Inspect");
    }

    // go: object.ArgumentError.Error
    public String error() {
        throw new Error("TODO: object.ArgumentError.Error");
    }

    // go: object.ArgumentError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.ArgumentError.setErrorMessage");
    }

    // go: object.ArgumentError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.ArgumentError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
