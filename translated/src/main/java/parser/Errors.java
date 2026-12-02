package parser;

import java.util.List;

/** Pointer struct implementing Go's error interface: unchecked exception with identity semantics. */
// go: parser.Errors
public final class Errors extends RuntimeException {
    String context = "";
    List<Throwable> errors = null;

    // go: parser.Errors.Error
    public String error() {
        throw new Error("TODO: parser.Errors.Error");
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
