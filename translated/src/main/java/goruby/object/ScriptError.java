package goruby.object;

// go: object.ScriptError
public final class ScriptError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.ScriptError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.ScriptError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.ScriptError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.ScriptError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.ScriptError.Class
    @Override
    public RubyClass class_() {
        return Objects.scriptErrorClass;
    }
}
