package object;

/** FunctionParameter represents a parameter within a function. */
// go: object.FunctionParameter
public final class FunctionParameter {
    public String name = "";
    public RubyObject default_;

    // go: object.FunctionParameter.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(name);
        if (default_ != null) {
            out.append(" = ");
            out.append(default_.inspect());
        }
        return out.toString();
    }

    /** Go prints values through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
