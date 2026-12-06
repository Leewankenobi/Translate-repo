package goruby.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * Errors represents a group of errors and its context.
 *
 * <p>Errors is a Throwable so it can be used as an error in the code.
 */
// go: parser.Errors
public final class Errors extends RuntimeException {
    String context = "";
    List<Throwable> errors = new ArrayList<>();

    // go: parser.Errors.Error
    @Override
    public String getMessage() {
        StringBuilder buf = new StringBuilder();
        buf.append(context).append(":\n");
        for (Throwable err : errors) {
            buf.append('\t').append(err.getMessage()).append('\n');
        }
        return buf.toString();
    }
}
