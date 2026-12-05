package object;

// go: object.Exception
public final class Exception_ extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.Exception.Type
    public String type() {
        return ObjectPackage.EXCEPTION_OBJ;
    }

    // go: object.Exception.Inspect
    public String inspect() {
        return ObjectPackage.formatException(this, message);
    }

    // go: object.Exception.Error
    public String error() {
        return message;
    }

    // go: object.Exception.setErrorMessage
    public void setErrorMessage(String msg) {
        message = msg;
    }

    // go: object.Exception.Class
    public RubyClass class_() {
        return ObjectPackage.exceptionClass;
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
