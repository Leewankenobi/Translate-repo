package goruby.object;

// go: object.NoMethodError
public final class NoMethodError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.NoMethodError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.NoMethodError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.NoMethodError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.NoMethodError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.NoMethodError.Class
    @Override
    public RubyClass class_() {
        return Objects.noMethodErrorClass;
    }
}
