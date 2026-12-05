package parser;

import java.util.List;

/** Pointer struct implementing Go's error interface: unchecked exception with identity semantics. */
// go: parser.Errors
public final class Errors extends RuntimeException {
    String context = "";
    List<Throwable> errors = null;

    // go: parser.Errors.Error
    public String error() {
        StringBuilder buf = new StringBuilder();
        buf.append(context).append(":\n");
        if (errors != null) {
            for (Throwable err : errors) {
                // Go's err.Error(): every error type here returns its message from toString().
                buf.append("\t").append(err.toString()).append("\n");
            }
        }
        return buf.toString();
    }

    /** Go prints errors through their Error method. */
    @Override
    public String toString() {
        return error();
    }
}
