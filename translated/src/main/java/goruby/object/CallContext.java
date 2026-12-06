package goruby.object;

/** The context information when sending a message to an object. */
// go: object.CallContext
public interface CallContext {
    /** Returns the current environment at call time. */
    Environment env();

    /** Evaluates an arbitrary Ruby AST node. */
    RubyObject eval(goruby.ast.Node node, Environment env);

    /** Returns the Ruby object the message is sent to. */
    RubyObject receiver();
}
