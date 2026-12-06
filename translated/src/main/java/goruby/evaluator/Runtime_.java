package goruby.evaluator;

// go: evaluator.runtime
interface Runtime_ {
    void addFile(goruby.gotoken.File file);

    void pushToStack(String name, int position);

    void popFromStack();

    @Override
    String toString();
}
