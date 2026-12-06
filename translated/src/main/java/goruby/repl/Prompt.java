package goruby.repl;

/** Represents a way to set the prompt. */
// go: repl.Prompt
public interface Prompt {
    /** Called after every evaluation. */
    void setPrompt(String prompt);
}
