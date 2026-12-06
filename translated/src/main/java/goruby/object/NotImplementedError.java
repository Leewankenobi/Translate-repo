package goruby.object;

// go: object.NotImplementedError
public final class NotImplementedError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.NotImplementedError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.NotImplementedError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.NotImplementedError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.NotImplementedError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.NotImplementedError.Class
    @Override
    public RubyClass class_() {
        return Objects.notImplementedErrorClass;
    }
}
