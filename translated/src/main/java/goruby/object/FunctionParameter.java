package goruby.object;

/** Represents a parameter within a function. */
// go: object.FunctionParameter
public final class FunctionParameter {
    public String name = "";
    public RubyObject default_;

    // go: object.FunctionParameter.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(name);
        if (default_ != null) {
            out.append(" = ");
            out.append(default_.inspect());
        }
        return out.toString();
    }
}
