package object;

// go: object.envEntryInfo
final class envEntryInfo_ implements EnvEntryInfo {
    String name = "";
    Environment env;

    // go: object.envEntryInfo.Name
    public String name() {
        return name;
    }

    // go: object.envEntryInfo.Env
    public Environment env() {
        return env;
    }
}
