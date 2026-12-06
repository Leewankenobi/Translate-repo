package goruby.object;

// go: object.NameError
public final class NameError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.NameError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.NameError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.NameError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.NameError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.NameError.Class
    @Override
    public RubyClass class_() {
        return Objects.nameErrorClass;
    }
}
