package goruby.object;

// go: object.StandardError
public final class StandardError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.StandardError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.StandardError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.StandardError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.StandardError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.StandardError.Class
    @Override
    public RubyClass class_() {
        return Objects.standardErrorClass;
    }
}
