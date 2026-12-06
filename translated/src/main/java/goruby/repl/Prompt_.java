package goruby.repl;

// go: repl.prompt
final class Prompt_ {
    int counter = 0;

    // go: repl.prompt.prompt
    String prompt() {
        counter++;
        return String.format(Repls.promptTemplate, counter);
    }
}
