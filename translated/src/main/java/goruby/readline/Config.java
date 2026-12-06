package goruby.readline;

/** Stub of the third-party readline config; only the fields used by cmd/girb. */
public final class Config {
    public String interruptPrompt = "";
    public String eofPrompt = "";
    public boolean historySearchFold = false;
    public Runnable funcMakeRaw = null;
    public Runnable funcExitRaw = null;
}
