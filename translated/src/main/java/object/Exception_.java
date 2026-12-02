package object;

// go: object.Exception
public final class Exception_ extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.Exception.Type
    public String type() {
        throw new Error("TODO: object.Exception.Type");
    }

    // go: object.Exception.Inspect
    public String inspect() {
        throw new Error("TODO: object.Exception.Inspect");
    }

    // go: object.Exception.Error
    public String error() {
        throw new Error("TODO: object.Exception.Error");
    }

    // go: object.Exception.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.Exception.setErrorMessage");
    }

    // go: object.Exception.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Exception.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
