# Task: plant small mistakes that a test should catch

Below is one {source} test and the code it uses. Suggest {breaks} small breaks
in that code, each one a mistake this test should notice: aim each break at
something the test checks (a value it compares, a condition, an error it
expects, a step whose result it looks at).

Make them different kinds, for example a wrong value or operator, a wrong or
inverted condition, a missing step, a wrong error, a wrong return. Each break is
one small change in one place, and the code must still build.

Where a break may go (checked by code; other breaks come back to you):

- Only in the code under "Code it uses", never in the test itself: the test is
  shown only so you can aim at what it checks.
- Only inside a function or method body, or in a constant's or variable's value.
  Do not change type declarations, struct fields or signatures: that stops the
  build instead of changing what the code does.

You have no tools and no access to files: everything is below.

## Output

One ```json block with a list, nothing else is read:

```json
[{"file": "<path as given below>",
  "find": "<exact text from that file, unique in the file; a whole line or more>",
  "replace": "<the same text with the mistake>",
  "why": "<one sentence: which check of the test should catch it>"}]
```

`find` must be copied exactly (spaces and tabs included) from the code below and
occur only once in its file, or the break is skipped.
