package goruby.object;

// go: object.ArgumentError
public final class ArgumentError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.ArgumentError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.ArgumentError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.ArgumentError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.ArgumentError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.ArgumentError.Class
    @Override
    public RubyClass class_() {
        return Objects.argumentErrorClass;
    }
}
