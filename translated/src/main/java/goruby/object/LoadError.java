package goruby.object;

// go: object.LoadError
public final class LoadError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.LoadError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.LoadError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.LoadError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.LoadError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.LoadError.Class
    @Override
    public RubyClass class_() {
        return Objects.loadErrorClass;
    }
}
