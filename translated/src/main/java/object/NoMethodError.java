package object;

// go: object.NoMethodError
public final class NoMethodError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.NoMethodError.Type
    public String type() {
        throw new Error("TODO: object.NoMethodError.Type");
    }

    // go: object.NoMethodError.Inspect
    public String inspect() {
        throw new Error("TODO: object.NoMethodError.Inspect");
    }

    // go: object.NoMethodError.Error
    public String error() {
        throw new Error("TODO: object.NoMethodError.Error");
    }

    // go: object.NoMethodError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.NoMethodError.setErrorMessage");
    }

    // go: object.NoMethodError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.NoMethodError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
