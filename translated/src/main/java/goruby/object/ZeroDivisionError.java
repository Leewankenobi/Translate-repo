package goruby.object;

// go: object.ZeroDivisionError
public final class ZeroDivisionError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.ZeroDivisionError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.ZeroDivisionError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.ZeroDivisionError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.ZeroDivisionError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.ZeroDivisionError.Class
    @Override
    public RubyClass class_() {
        return Objects.zeroDivisionErrorClass;
    }
}
