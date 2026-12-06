package goruby.object;

// go: object.LocalJumpError
public final class LocalJumpError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.LocalJumpError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.LocalJumpError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.LocalJumpError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.LocalJumpError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.LocalJumpError.Class
    @Override
    public RubyClass class_() {
        return Objects.notImplementedErrorClass;
    }
}
