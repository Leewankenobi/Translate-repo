package object;

/** CallContext represents the context information when sending a message to an object. */
// go: object.CallContext
public interface CallContext {
    /** Env returns the current environment at call time. */
    Environment env();

    /** Eval evaluates an arbitrary Ruby AST node and transforms it into a resulting Ruby object; failure is thrown. */
    RubyObject eval(ast.Node node, Environment env);

    /** Receiver returns the Ruby object the message is sent to. */
    RubyObject receiver();
}
