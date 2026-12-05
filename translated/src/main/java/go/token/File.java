package go.token;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for Go's {@code go/token.File} (no marker: not part of the translated program). */
public final class File {
    private final String name; // file name as provided to AddFile
    int base; // Pos value range for this file is [base...base+size]
    private final int size; // file size as provided to AddFile
    private final List<Integer> lines = new ArrayList<>(); // lines contains the offset of the first character for each line (the first entry is always 0)

    public File() {
        this("", 0);
    }

    File(String name, int size) {
        this.name = name;
        this.size = size;
        this.lines.add(0);
    }

    /** Go's {@code (*File).Name}. */
    public String name() {
        return name;
    }

    /** Go's {@code (*File).Base}. */
    public int base() {
        return base;
    }

    /** Go's {@code (*File).Size}. */
    public int size() {
        return size;
    }

    /** Go's {@code (*File).LineCount}. */
    public synchronized int lineCount() {
        return lines.size();
    }

    /**
     * Go's {@code (*File).AddLine}: adds the line offset for a new line. The line offset
     * must be larger than the offset for the previous line and smaller than the file size;
     * otherwise the line offset is ignored.
     */
    public synchronized void addLine(int offset) {
        int i = lines.size();
        if ((i == 0 || lines.get(i - 1) < offset) && offset < size) {
            lines.add(offset);
        }
    }

    /** Go's {@code (*File).Position} (= {@code PositionFor(p, true)}; no line directives here). */
    public Position position(int p) {
        Position pos = new Position();
        if (p != 0) { // p != NoPos
            int offset = fixOffset(p - base);
            pos.offset = offset;
            synchronized (this) {
                pos.filename = name;
                int i = searchInts(lines, offset);
                if (i >= 0) {
                    pos.line = i + 1;
                    pos.column = offset - lines.get(i) + 1;
                }
            }
        }
        return pos;
    }

    /** Go's {@code (*File).fixOffset}: clamps an out-of-range offset to [0, size]. */
    private int fixOffset(int offset) {
        if (offset < 0) {
            return 0;
        }
        if (offset > size) {
            return size;
        }
        return offset;
    }

    /** Go's {@code searchInts}: index of the last entry {@code <= x}, or -1. */
    private static int searchInts(List<Integer> a, int x) {
        int i = 0;
        int j = a.size();
        while (i < j) {
            int h = i + (j - i) / 2;
            if (a.get(h) <= x) {
                i = h + 1;
            } else {
                j = h;
            }
        }
        return i - 1;
    }
}
