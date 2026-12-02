package object;

/** FunctionParameter represents a parameter within a function. */
// go: object.FunctionParameter
public final class FunctionParameter {
    public String name = "";
    public RubyObject default_;

    // go: object.FunctionParameter.String
    public String string() {
        throw new Error("TODO: object.FunctionParameter.String");
    }

    /** Go prints values through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
