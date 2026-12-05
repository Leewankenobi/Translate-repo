package repl;

// go: repl.prompt
final class prompt_ {
    int counter;

    // go: repl.prompt.prompt
    String prompt() {
        counter++;
        return String.format(ReplPackage.PROMPT_TEMPLATE, counter);
    }
}
