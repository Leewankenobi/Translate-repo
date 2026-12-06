package goruby.gotoken;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for Go's standard-library go/token.File: a source file with its line offsets. */
public final class File {
    final String name;
    final int base;
    final int size;
    final List<Integer> lines = new ArrayList<>(List.of(0));

    File(String name, int base, int size) {
        this.name = name;
        this.base = base;
        this.size = size;
    }

    /** Name returns the file name as registered with AddFile. */
    public String name() {
        return name;
    }

    /** AddLine adds the line offset for a new line; it is ignored unless strictly increasing and within the file. */
    public void addLine(int offset) {
        int i = lines.size();
        if ((i == 0 || lines.get(i - 1) < offset) && offset < size) {
            lines.add(offset);
        }
    }

    /** Position returns the Position value for the given file position p. */
    public Position position(int p) {
        Position pos = new Position();
        if (p != 0) {
            int offset = p - base;
            pos.filename = name;
            pos.offset = offset;
            // largest index i with lines[i] <= offset, or -1
            int i = -1;
            for (int k = 0; k < lines.size(); k++) {
                if (lines.get(k) <= offset) {
                    i = k;
                } else {
                    break;
                }
            }
            if (i >= 0) {
                pos.line = i + 1;
                pos.column = offset - lines.get(i) + 1;
            }
        }
        return pos;
    }
}
