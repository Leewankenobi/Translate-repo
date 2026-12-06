package goruby.repl;

import java.util.function.Consumer;

/** Adapter to allow the use of ordinary functions as prompt. */
// go: repl.PromptFunc
public record PromptFunc(Consumer<String> f) implements Prompt {
    /** Calls f(prompt). */
    // go: repl.PromptFunc.SetPrompt
    @Override
    public void setPrompt(String prompt) {
        f.accept(prompt);
    }
}
