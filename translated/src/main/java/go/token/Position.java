package go.token;

import java.util.Objects;

/**
 * Stand-in for Go's {@code go/token.Position} (no marker: not part of the translated program).
 * A Go value struct: value equality.
 */
public final class Position {
    public String filename = ""; // filename, if any
    public int offset = 0; // offset, starting at 0
    public int line = 0; // line number, starting at 1
    public int column = 0; // column number, starting at 1 (byte count)

    public Position() {}

    /** Go's {@code (*Position).IsValid}. */
    public boolean isValid() {
        return line > 0;
    }

    /** Go's {@code Position.String}: file:line:column, file:line, line:column, line, file or "-". */
    public String string() {
        String s = filename;
        if (isValid()) {
            if (!s.isEmpty()) {
                s += ":";
            }
            s += Integer.toString(line);
            if (column != 0) {
                s += ":" + column;
            }
        }
        if (s.isEmpty()) {
            s = "-";
        }
        return s;
    }

    @Override
    public String toString() {
        return string();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Position p && filename.equals(p.filename) && offset == p.offset
            && line == p.line && column == p.column;
    }

    @Override
    public int hashCode() {
        return Objects.hash(filename, offset, line, column);
    }
}
