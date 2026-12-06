package goruby.object;

// go: object.extendable
interface Extendable {
    void addMethod(String name, RubyMethod method);
}
