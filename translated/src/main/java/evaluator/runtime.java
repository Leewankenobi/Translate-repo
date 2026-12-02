package evaluator;

// go: evaluator.runtime
interface runtime {
    void addFile(go.token.File file);

    void pushToStack(String name, int position);

    void popFromStack();

    String string();
}
