package goruby.object;

// go: object.RuntimeError
public final class RuntimeError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.RuntimeError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.RuntimeError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.RuntimeError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.RuntimeError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.RuntimeError.Class
    @Override
    public RubyClass class_() {
        return Objects.runtimeErrorClass;
    }
}
