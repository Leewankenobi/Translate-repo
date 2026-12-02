package object;

// go: object.NameError
public final class NameError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.NameError.Type
    public String type() {
        throw new Error("TODO: object.NameError.Type");
    }

    // go: object.NameError.Inspect
    public String inspect() {
        throw new Error("TODO: object.NameError.Inspect");
    }

    // go: object.NameError.Error
    public String error() {
        throw new Error("TODO: object.NameError.Error");
    }

    // go: object.NameError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.NameError.setErrorMessage");
    }

    // go: object.NameError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.NameError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
