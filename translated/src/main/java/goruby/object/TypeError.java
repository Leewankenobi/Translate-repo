package goruby.object;

// go: object.TypeError
public final class TypeError extends RuntimeException implements RubyObject, Exception__ {
    String message = "";

    // go: object.TypeError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.TypeError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.TypeError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.TypeError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.TypeError.Class
    @Override
    public RubyClass class_() {
        return Objects.typeErrorClass;
    }
}
