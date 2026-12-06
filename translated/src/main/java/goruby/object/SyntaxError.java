package goruby.object;

// go: object.SyntaxError
public final class SyntaxError extends RuntimeException implements RubyObject, Exception__ {
    Throwable err;
    String message = "";

    // go: object.SyntaxError.Type
    @Override
    public Type type() {
        return Type.EXCEPTION_OBJ;
    }

    // go: object.SyntaxError.Inspect
    @Override
    public String inspect() {
        return Objects.formatException(this, message);
    }

    // go: object.SyntaxError.Error
    @Override
    public String getMessage() {
        return message;
    }

    // go: object.SyntaxError.setErrorMessage
    @Override
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.SyntaxError.Class
    @Override
    public RubyClass class_() {
        return Objects.syntaxErrorClass;
    }

    // go: object.SyntaxError.UnderlyingError
    public Throwable underlyingError() {
        return err;
    }
}
