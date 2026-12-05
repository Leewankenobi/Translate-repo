package go.token;

import java.util.ArrayList;
import java.util.List;

/**
 * Stand-in for Go's {@code go/token.FileSet} (no marker: not part of the translated program).
 * {@code new FileSet()} corresponds to {@code token.NewFileSet()}: the base starts at 1.
 */
public final class FileSet {
    private int base = 1; // base offset for the next file
    private final List<File> files = new ArrayList<>();

    public FileSet() {}

    /** Go's {@code (*FileSet).Base}. */
    public synchronized int base() {
        return base;
    }

    /** Go's {@code (*FileSet).AddFile}. */
    public synchronized File addFile(String filename, int base, int size) {
        File f = new File(filename, size);
        if (base < 0) {
            base = this.base;
        }
        if (base < this.base) {
            throw new IllegalStateException(String.format("invalid base %d (should be >= %d)", base, this.base));
        }
        f.base = base;
        if (size < 0) {
            throw new IllegalStateException(String.format("invalid size %d (should be >= 0)", size));
        }
        // base >= s.base && size >= 0
        base += size + 1; // +1 because EOF also has a position
        if (base < 0) {
            throw new IllegalStateException("token.Pos offset overflow (> 2G of source code in file set)");
        }
        // add the file to the file set
        this.base = base;
        files.add(f);
        return f;
    }
}
