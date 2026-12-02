package object;

// go: object.SyntaxError
public final class SyntaxError extends RuntimeException implements RubyObject, exception {
    String message = "";
    Throwable err;

    // go: object.SyntaxError.Type
    public String type() {
        throw new Error("TODO: object.SyntaxError.Type");
    }

    // go: object.SyntaxError.Inspect
    public String inspect() {
        throw new Error("TODO: object.SyntaxError.Inspect");
    }

    // go: object.SyntaxError.Error
    public String error() {
        throw new Error("TODO: object.SyntaxError.Error");
    }

    // go: object.SyntaxError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.SyntaxError.setErrorMessage");
    }

    // go: object.SyntaxError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.SyntaxError.Class");
    }

    // go: object.SyntaxError.UnderlyingError
    public Throwable underlyingError() {
        throw new Error("TODO: object.SyntaxError.UnderlyingError");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
