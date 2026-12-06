package goruby.object;

// go: object.envEntryInfo
final class EnvEntryInfo_ implements EnvEntryInfo {
    String name = "";
    Environment env;

    // go: object.envEntryInfo.Name
    @Override
    public String name() {
        return name;
    }

    // go: object.envEntryInfo.Env
    @Override
    public Environment env() {
        return env;
    }
}
