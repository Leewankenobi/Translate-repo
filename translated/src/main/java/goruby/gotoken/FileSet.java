package goruby.gotoken;

/** Stand-in for Go's standard-library go/token.FileSet: hands out files with non-overlapping position ranges. */
public final class FileSet {
    int base = 1;

    /** AddFile adds a new file with the given name, base (negative: next free base) and size. */
    public File addFile(String filename, int base, int size) {
        if (base < 0) {
            base = this.base;
        }
        if (base < this.base || size < 0) {
            throw new IllegalStateException("illegal base or size");
        }
        File f = new File(filename, base, size);
        this.base = base + size + 1; // +1 because EOF also has a position
        return f;
    }
}
