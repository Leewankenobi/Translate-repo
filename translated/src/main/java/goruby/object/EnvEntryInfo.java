package goruby.object;

/** Describes an entry in an Environment, returned by envStat. */
// go: object.EnvEntryInfo
public interface EnvEntryInfo {
    String name();

    Environment env();
}
