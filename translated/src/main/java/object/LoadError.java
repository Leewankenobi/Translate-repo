package object;

// go: object.LoadError
public final class LoadError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.LoadError.Type
    public String type() {
        throw new Error("TODO: object.LoadError.Type");
    }

    // go: object.LoadError.Inspect
    public String inspect() {
        throw new Error("TODO: object.LoadError.Inspect");
    }

    // go: object.LoadError.Error
    public String error() {
        throw new Error("TODO: object.LoadError.Error");
    }

    // go: object.LoadError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.LoadError.setErrorMessage");
    }

    // go: object.LoadError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.LoadError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
