package object;

// go: object.SyntaxError
public final class SyntaxError extends RuntimeException implements RubyObject, exception {
    String message = "";
    Throwable err;

    // go: object.SyntaxError.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.SyntaxError.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.SyntaxError.Error
    public String error() {
        return message;
    }

    // go: object.SyntaxError.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.SyntaxError.Class
    public RubyClass class_() {
        return ObjectPackage.syntaxErrorClass;
    }

    // go: object.SyntaxError.UnderlyingError
    public Throwable underlyingError() {
        return err;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
