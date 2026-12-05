package object;

// go: object.ScriptError
public final class ScriptError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.ScriptError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.ScriptError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.ScriptError.Error
    public String error() {
        return message;
    }

    // go: object.ScriptError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.ScriptError.Class
    public RubyClass class_() {
        return ObjectPackage.scriptErrorClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
