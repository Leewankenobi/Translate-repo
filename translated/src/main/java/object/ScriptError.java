package object;

// go: object.ScriptError
public final class ScriptError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.ScriptError.Type
    public String type() {
        throw new Error("TODO: object.ScriptError.Type");
    }

    // go: object.ScriptError.Inspect
    public String inspect() {
        throw new Error("TODO: object.ScriptError.Inspect");
    }

    // go: object.ScriptError.Error
    public String error() {
        throw new Error("TODO: object.ScriptError.Error");
    }

    // go: object.ScriptError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.ScriptError.setErrorMessage");
    }

    // go: object.ScriptError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.ScriptError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
