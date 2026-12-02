package object;

import java.util.List;
import java.util.Map;

/** A Function represents a user defined function. It is no real Ruby object. */
// go: object.Function
public final class Function implements RubyMethod {
    public List<FunctionParameter> parameters;
    public ast.BlockStatement body;
    public Environment env;
    public int methodVisibility;

    // go: object.Function.String
    public String string() {
        throw new Error("TODO: object.Function.String");
    }

    // go: object.Function.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.Function.Call");
    }

    // go: object.Function.Visibility
    public int visibility() {
        throw new Error("TODO: object.Function.Visibility");
    }

    // go: object.Function.populateParameters
    Map<String, RubyObject> populateParameters(List<RubyObject> args) {
        throw new Error("TODO: object.Function.populateParameters");
    }

    // go: object.Function.extendFunctionEnv
    Environment extendFunctionEnv(Self context, Map<String, RubyObject> params, Proc block) {
        throw new Error("TODO: object.Function.extendFunctionEnv");
    }

    // go: object.Function.unwrapReturnValue
    RubyObject unwrapReturnValue(RubyObject obj) {
        throw new Error("TODO: object.Function.unwrapReturnValue");
    }

    /** Go prints values through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
