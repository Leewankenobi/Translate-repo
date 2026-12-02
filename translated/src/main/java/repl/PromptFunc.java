package repl;

import java.util.function.Consumer;

// go: repl.PromptFunc
public final class PromptFunc implements Prompt {
    final Consumer<String> f;

    public PromptFunc(Consumer<String> f) {
        this.f = f;
    }

    // go: repl.PromptFunc.SetPrompt
    @Override
    public void setPrompt(String prompt) {
        throw new Error("TODO: repl.PromptFunc.SetPrompt");
    }
}
