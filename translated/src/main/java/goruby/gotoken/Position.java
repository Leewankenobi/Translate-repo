package goruby.gotoken;

/** Stub for Go's standard-library go/token.Position; the parser package only stores it. */
public final class Position {
    public String filename = "";
    public int offset = 0;
    public int line = 0;
    public int column = 0;

    /** IsValid reports whether the position is valid (line &gt; 0). */
    public boolean isValid() {
        return line > 0;
    }

    /** String returns a string in one of several forms: file:line:column, file:line, line:column, line, file or "-". */
    @Override
    public String toString() {
        String s = filename;
        if (isValid()) {
            if (!s.isEmpty()) {
                s += ":";
            }
            s += line;
            if (column != 0) {
                s += ":" + column;
            }
        }
        if (s.isEmpty()) {
            s = "-";
        }
        return s;
    }
}
