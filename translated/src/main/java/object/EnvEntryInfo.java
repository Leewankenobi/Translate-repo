package object;

/** EnvEntryInfo describes an entry in an Environment and is returned by EnvStat. */
// go: object.EnvEntryInfo
public interface EnvEntryInfo {
    String name();

    Environment env();
}
