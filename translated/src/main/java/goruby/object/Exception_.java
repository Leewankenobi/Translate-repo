package goruby.object;

// go: object.Exception
public final class Exception_ extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.Exception.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.Exception.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.Exception.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.Exception.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.Exception.Class
    @Override
    public RubyClass class_() {
        return Objects.exceptionClass;
    }
}
