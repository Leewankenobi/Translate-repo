package object;

// go: object.NotImplementedError
public final class NotImplementedError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.NotImplementedError.Type
    public String type() {
        throw new Error("TODO: object.NotImplementedError.Type");
    }

    // go: object.NotImplementedError.Inspect
    public String inspect() {
        throw new Error("TODO: object.NotImplementedError.Inspect");
    }

    // go: object.NotImplementedError.Error
    public String error() {
        throw new Error("TODO: object.NotImplementedError.Error");
    }

    // go: object.NotImplementedError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.NotImplementedError.setErrorMessage");
    }

    // go: object.NotImplementedError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.NotImplementedError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
