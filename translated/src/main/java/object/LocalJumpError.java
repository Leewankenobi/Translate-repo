package object;

// go: object.LocalJumpError
public final class LocalJumpError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.LocalJumpError.Type
    public String type() {
        throw new Error("TODO: object.LocalJumpError.Type");
    }

    // go: object.LocalJumpError.Inspect
    public String inspect() {
        throw new Error("TODO: object.LocalJumpError.Inspect");
    }

    // go: object.LocalJumpError.Error
    public String error() {
        throw new Error("TODO: object.LocalJumpError.Error");
    }

    // go: object.LocalJumpError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.LocalJumpError.setErrorMessage");
    }

    // go: object.LocalJumpError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.LocalJumpError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
