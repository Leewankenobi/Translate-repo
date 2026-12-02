package object;

import java.util.List;

// go: object.Proc
public final class Proc implements RubyObject {
    public List<ast.FunctionParameter> parameters;
    public ast.BlockStatement body;
    public Environment env;
    public boolean argumentCountMandatory;

    // go: object.Proc.Type
    public String type() {
        throw new Error("TODO: object.Proc.Type");
    }

    // go: object.Proc.Inspect
    public String inspect() {
        throw new Error("TODO: object.Proc.Inspect");
    }

    // go: object.Proc.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Proc.Class");
    }

    // go: object.Proc.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.Proc.Call");
    }

    // go: object.Proc.extendProcEnv
    Environment extendProcEnv(List<RubyObject> args) {
        throw new Error("TODO: object.Proc.extendProcEnv");
    }
}
