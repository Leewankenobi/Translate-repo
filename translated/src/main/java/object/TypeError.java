package object;

// go: object.TypeError
public final class TypeError extends RuntimeException implements RubyObject, exception {
    String message = "";

    // go: object.TypeError.Type
    public String type() {
        throw new Error("TODO: object.TypeError.Type");
    }

    // go: object.TypeError.Inspect
    public String inspect() {
        throw new Error("TODO: object.TypeError.Inspect");
    }

    // go: object.TypeError.Error
    public String error() {
        throw new Error("TODO: object.TypeError.Error");
    }

    // go: object.TypeError.setErrorMessage
    public void setErrorMessage(String msg) {
        throw new Error("TODO: object.TypeError.setErrorMessage");
    }

    // go: object.TypeError.Class
    public RubyClass class_() {
        throw new Error("TODO: object.TypeError.Class");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
