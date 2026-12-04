# Tests report

One section per job, newest last. Written by `agent/run.py`.

## ast, 2026-12-04T12:38:34+00:00

- **Status:** done; 6 tests; seed 472127
- **Mutation:** 6 of 6 kept breaks caught (2 sampled tests)
- **Cost:** $0.34 (forward $0.31, back $0.01, mutator $0.02)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `ast.TestString` | passed | – | verified |
| `ast.Test_Contains` | passed | – | verified |
| `ast.Test_Equal` | passed | 3/3 | verified |
| `ast.Test_Parent` | passed | – | verified |
| `ast.Test_Path` | passed | – | verified |
| `ast.Test_treeToList` | passed | 3/3 | verified |

### Forward translator summary

I translated all six `ast` tests, and each one fails with a `TODO:` error from a stub, as required. I ran `./mvnw -B test`: 19 tests ran (the six ids plus their sub-cases) and all 19 error.

The `TODO` errors come from `ast.Equal`, `ast.Parent`, `ast.Path`, `ast.Contains`, `ast.Program.String` and `ast.treeToLinkedList`. Four of the 19 fail one step earlier, with `TODO: token.init`, which fires when the `token` package class loads.

**Files written**
- `src/test/java/ast/AstTest.java`: one class in package `ast`, with a `// go: ast.<name>` marker above each test.
- A new "Tests" section in `CONVENTIONS.md`.

**What the tests check**
- **Cases and values:** every case and expected value from the Go originals is kept, including the nil element in the `BlockStatement` equality case and the "not the same pointer" check for `Contains`.
- **Tables and sub-tests:** `Test_Equal`, `Test_Parent`, `Test_Path` and `Test_Contains` are `@TestFactory` methods with one dynamic test per case, using the Go names. The `Test_Equal` table builds its nodes lazily, so a stub that throws fails only its own case.
- **`reflect.DeepEqual`:** there is a private `deepEqual` helper that compares fields by reflection, because the node classes have no `equals`. It treats `null` as different from non-null and requires the same class.
- **Comma-ok results:** `Parent` and `Path` return `Optional`, so "ok" is checked as `isPresent()` or `isEmpty()`.

**Rules added to `CONVENTIONS.md`**
- Test class location and naming: Go test names are kept exactly, with the marker above the annotation.
- Sub-cases and table rows become dynamic tests, with node fields held as suppliers.
- Which assertions to use, and how Go composite literals are built.
- `deepEqual` replaces `reflect.DeepEqual` for pointer structs and lists.
- How `Optional` results and pointer identity are compared.
- Tests never catch or expect the `TODO:` errors.

### Target tests: first stub each test reaches

- `ast.AstTest.TestString` → `ast.Program.String`
- `ast.AstTest.Test_Contains()[1]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[2]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[3]` → `ast.Contains`
- `ast.AstTest.Test_Equal()[1]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[2]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[3]` → `token.init`
- `ast.AstTest.Test_Equal()[4]` → `token.init`
- `ast.AstTest.Test_Equal()[5]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[6]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[7]` → `token.init`
- `ast.AstTest.Test_Equal()[8]` → `token.init`
- `ast.AstTest.Test_Equal()[9]` → `token.init`
- `ast.AstTest.Test_Parent()[1]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[2]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[3]` → `ast.Parent`
- `ast.AstTest.Test_Path()[1]` → `ast.Path`
- `ast.AstTest.Test_Path()[2]` → `ast.Path`
- `ast.AstTest.Test_treeToList` → `ast.treeToLinkedList`

### Breaks

- `ast.Test_Equal` · `ast/equal.go`: The 'literal value with different tokens equal' case expects true, but the inverted comparison returns false for two IntegerLiterals whose string forms match. → **caught**
- `ast.Test_Equal` · `ast/equal.go`: The 'complex ast value not equal' case expects false, but dropping the string-mismatch rejection leaves only the type check, so compareTrees reports the differently-valued InfixExpressions as equal. → **caught**
- `ast.Test_Equal` · `ast/equal.go`: The 'different ast nodes with same stringification do not equal' case expects false, but returning true on the root type mismatch makes Equal accept an ExpressionStatement and an InfixExpression. → **caught**
- `ast.Test_treeToList` · `ast/walk.go`: The test's DeepEqual compares the returned list against the seven expected nodes, but this inverted filter pushes nil entries instead of nodes. → **caught**
- `ast.Test_treeToList` · `ast/walk.go`: Walking only the first statement means the assignment statement and its IntegerLiteral 2 are absent from the list the test compares. → **caught**
- `ast.Test_treeToList` · `ast/walk.go`: The test expects the assignment to contribute Identifier x before IntegerLiteral 2, so reversing the child walks changes the list order. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -111,3 +111,14 @@
 
 - **Third-party stubs** (`github.com/goruby/readline`): classes in `go.<import path with dots>` (`go.github.com.goruby.readline.Instance`) with only the methods the frame's forwarders need; their bodies throw `new Error("TODO: stub <Type>.<Method>")`, no marker.
 - **A type used as `io.Writer`** (here via an embedded writer) `extends java.io.Writer` and implements `write(char[], int, int)`, `flush()`, `close()` (forwarders when promoted from an embedded field, otherwise TODO bodies).
+
+## Tests
+
+- **Location/naming:** `src/test/java/<java package>/<Pkg>Test.java` (`ast.AstTest`), one package-private class per Go package (several Go test files of a package go into it), in the *same Java package* as the code so package-private declarations are reachable. Test methods keep the Go test function name exactly (`TestString`, `Test_Equal`), not lowerCamel-ed. Marker `// go: <pkg>.<TestName>` directly above the annotation of each test (and helper).
+- **Sub-cases:** `t.Run(name, …)` and table cases → `@TestFactory` returning `Stream<DynamicTest>`, one `dynamicTest(<Go name/desc>, …)` per case, same order, same names. Tables are a private `record` (`EqualCase`) whose node fields are `Supplier`s, so building a case (which may call stubs) fails inside its own dynamic test. Tests without sub-cases use `@Test`.
+- **Assertions:** JUnit `Assertions`; Go `t.Errorf(...)` + continue → assert (fail on first mismatch is fine). Exact values with `assertEquals(expected, actual)`.
+- **Go composite literals** of pointer structs → small private static builder helpers in the test class (`intLit`, `ident`, `exprStmt`, …) setting public fields; slices of interfaces use `ArrayList` (so `nil` elements are allowed).
+- **`reflect.DeepEqual` on pointer structs/slices/lists:** private `deepEqual` helper (reflection over all non-static fields, lists elementwise with equal size, `null` ≠ non-null, same class required, other values via `equals`); `assertDeepEqual`. Never `assertSame` unless Go compares pointers (`==`).
+- **Comma-ok results** (`Optional`): `ok == false` → `assertTrue(opt.isEmpty())`; `ok == true` → `assertTrue(opt.isPresent())` then compare `opt.get()`.
+- **Pointer identity** (`Contains` "not the same pointer"): construct a distinct equal object; rely on identity (no `equals` on pointer structs).
+- Never catch or expect the `TODO:` errors.

```

## lexer, 2026-12-04T12:41:34+00:00

- **Status:** done; 1 tests; seed 472127
- **Mutation:** 3 of 3 kept breaks caught (1 sampled tests)
- **Cost:** $0.15 (forward $0.13, back $0.01, mutator $0.00)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `lexer.TestLexerNextToken` | passed | 3/3 | verified |

### Forward translator summary

I translated `TestLexerNextToken` into `src/test/java/lexer/LexerTest.java`. I ran it with the build's test command and it fails at the first stub, `TODO: lexer.New`, as required.

- **Coverage:** All 249 expected tokens are present, in order. The 81 lines of the input string are kept exactly, including tabs and the backslash in `?\n`. For each token it asserts type and literal exactly, and it asserts `hasNext()` before every read, as the Go test does.
- **Difference from Go:** The first mismatch stops the test. Go's `t.Fail` keeps going and reports every mismatch, but that doesn't change what the test accepts.
- **Marker:** `// go: lexer.TestLexerNextToken` sits directly above `@Test`. The method keeps the Go name `TestLexerNextToken`.

I added one rule to the "Tests" section of `translated/CONVENTIONS.md`, for token-stream tests:
- A Go table of `{type, literal}` becomes a private `record Case(int expectedType, String expectedLiteral)` array, checked in a loop with `assertEquals`.
- A premature end (`t.FailNow`) becomes `assertTrue(lexer.hasNext(), …)`.
- Multi-line Go raw-string inputs are built with `String.join("\n", …)`, with explicit `\t` and escaped backslashes. They are never text blocks, so tabs and whitespace stay exact.

### Target tests: first stub each test reaches

- `ast.AstTest.TestString` → `ast.Program.String`
- `ast.AstTest.Test_Contains()[1]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[2]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[3]` → `ast.Contains`
- `ast.AstTest.Test_Equal()[1]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[2]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[3]` → `token.init`
- `ast.AstTest.Test_Equal()[4]` → `token.init`
- `ast.AstTest.Test_Equal()[5]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[6]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[7]` → `token.init`
- `ast.AstTest.Test_Equal()[8]` → `token.init`
- `ast.AstTest.Test_Equal()[9]` → `token.init`
- `ast.AstTest.Test_Parent()[1]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[2]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[3]` → `ast.Parent`
- `ast.AstTest.Test_Path()[1]` → `ast.Path`
- `ast.AstTest.Test_Path()[2]` → `ast.Path`
- `ast.AstTest.Test_treeToList` → `ast.treeToLinkedList`
- `lexer.LexerTest.TestLexerNextToken` → `lexer.New`

### Breaks

- `lexer.TestLexerNextToken` · `lexer/lexer.go`: The test expects token.SPACESHIP for the input <=>, so emitting token.LTE makes the type check fail. → **caught**
- `lexer.TestLexerNextToken` · `lexer/lexer.go`: The test expects $foo, to yield GLOBAL "$foo" followed by COMMA, but the loop now consumes the comma into the GLOBAL literal. → **caught**
- `lexer.TestLexerNextToken` · `lexer/lexer.go`: The test compares the first INT literal to "5", but without the backup the emitted literal includes the following newline. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -122,3 +122,4 @@
 - **Comma-ok results** (`Optional`): `ok == false` → `assertTrue(opt.isEmpty())`; `ok == true` → `assertTrue(opt.isPresent())` then compare `opt.get()`.
 - **Pointer identity** (`Contains` "not the same pointer"): construct a distinct equal object; rely on identity (no `equals` on pointer structs).
 - Never catch or expect the `TODO:` errors.
+- **Token-stream tests (lexer):** a Go table of `{type, literal}` checked in a loop with `t.Fail` → private `record Case(int expectedType, String expectedLiteral)` array and a loop asserting type and literal with `assertEquals`, ending the test on the first mismatch. Multi-line Go raw-string inputs are built with `String.join("\n", "line", …)` (explicit `\t`, backslashes escaped), never a text block (keeps tabs and trailing whitespace exact). `t.FailNow` on a premature end → `assertTrue(lexer.hasNext(), …)`.

```

## parser, 2026-12-04T13:32:43+00:00

- **Status:** done; 44 tests; seed 472127
- **Mutation:** 30 of 30 kept breaks caught (11 sampled tests)
- **Cost:** $1.82 (forward $1.67, back $0.08, mutator $0.07)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `parser.ExampleParseExpr` | passed | – | verified |
| `parser.ExampleParseFile` | passed | – | verified |
| `parser.TestAssignment` | passed | – | verified |
| `parser.TestAssignmentOperator` | passed | – | verified |
| `parser.TestBlockCapture` | passed | – | verified |
| `parser.TestBlockExpression` | passed | – | verified |
| `parser.TestBlockExpressionParsing` | passed | 3/3 | verified |
| `parser.TestBlockParameterParsing` | passed | – | verified |
| `parser.TestBooleanExpression` | passed | – | verified |
| `parser.TestCallExpressionParameterParsing` | passed | – | verified |
| `parser.TestCallExpressionParsing` | passed | – | verified |
| `parser.TestConditionalExpression` | passed | 3/3 | verified |
| `parser.TestConditionalExpressionWithAlternative` | passed | – | verified |
| `parser.TestContextCallExpression` | passed | – | verified |
| `parser.TestExceptionHandling` | passed | 3/3 | verified |
| `parser.TestFunctionLiteralParsing` | passed | – | verified |
| `parser.TestFunctionParameterParsing` | passed | 3/3 | verified |
| `parser.TestGlobalAssignment` | passed | – | verified |
| `parser.TestGlobalExpression` | passed | – | verified |
| `parser.TestIdentifierExpression` | passed | – | verified |
| `parser.TestInstanceVariable` | passed | – | verified |
| `parser.TestIntegerLiteralExpression` | passed | – | verified |
| `parser.TestIsEOF` | passed | – | verified |
| `parser.TestIsEOFInsteadOfNewline` | passed | – | verified |
| `parser.TestKeyword__FILE__` | passed | – | verified |
| `parser.TestNilExpression` | passed | – | verified |
| `parser.TestOperatorPrecedenceParsing` | passed | – | verified |
| `parser.TestParseComment` | passed | – | verified |
| `parser.TestParseHash` | passed | – | verified |
| `parser.TestParseMultiAssignment` | passed | 3/3 | verified |
| `parser.TestParsingArrayLiterals` | passed | – | verified |
| `parser.TestParsingClassExpressions` | passed | – | verified |
| `parser.TestParsingIndexExpressions` | passed | – | verified |
| `parser.TestParsingInfixExpressions` | passed | – | verified |
| `parser.TestParsingModuleExpressions` | passed | 3/3 | verified |
| `parser.TestParsingPrefixExpressions` | passed | – | verified |
| `parser.TestReturnStatements` | passed | 3/3 | verified |
| `parser.TestScopedIdentifierExpression` | passed | 3/3 | verified |
| `parser.TestSelfExpression` | passed | – | verified |
| `parser.TestStringLiteralExpression` | passed | 3/3 | verified |
| `parser.TestSymbolExpression` | passed | – | verified |
| `parser.TestVariableExpression` | passed | – | verified |
| `parser.TestWhileExpression` | passed | 3/3 | verified |
| `parser.TestYieldExpression` | passed | – | verified |

### Forward translator summary

All 44 parser tests (plus the 18 helpers) are translated into `translated/src/test/java/parser/ParserTest.java`. I ran `./mvnw -B test -Dtest=ParserTest`: it compiles, 217 tests error and 1 is skipped, with no passes. The skipped one is "downcase class", which the Go test skips with `t.Skip`.

**TODO errors.** Only the first failure shows `TODO: parser.integerLiteralReplacer` as the exception itself. `ParserPackage` fails to load because of the skeleton's `buildIntegerLiteralReplacer()`. Every later test reports `NoClassDefFoundError: Could not initialize class parser.ParserPackage`, with the same `TODO:` text in its `Caused by` chain. I can't change the skeleton, so a checker that only reads the top-level message will not see `TODO:` on those. I haven't confirmed how the pipeline reads these reports.

**What I did and why:**
- **Markers.** There are 62 `// go: parser.X` markers (44 tests and 18 helpers), each used once. Tests with `t.Run` are `@TestFactory` methods; the rest are `@Test`.
- **Logged-only checks.** `testHashLiteral` and `testArrayLiteral` only log a content mismatch in Go and return false without failing. Several `t.Logf`-only checks in `TestConditionalExpression` ("with method call expression") do the same. I kept these as log-only, because asserting them would be stricter than the original and could fail on correct code.
- **Whitespace.** The raw-string inputs were generated by a script from the Go source (it lives in `/tmp/gen`, outside the repo), so tabs and indentation match exactly.
- **Left out.** I left out the four empty `t.Run` bodies at the end of `TestCallExpressionParsing`. They check nothing and would have shown up as passing tests.
- **`Errors` catching.** `parseSource` and `parseExpression` catch only `Errors`. The `Error` thrown by the stubs is never caught.
- **Parse mode.** `TestMain` is now a helper that reads the system property `parser.mode` and is called from the two parse helpers.

**CONVENTIONS.md.** I added rules to the "Tests" section on:
- nested `t.Run`, loops without `t.Run`, empty and skipped subtests
- helpers that return `bool`
- `(T, error)` helpers
- nil slices and `DeepEqual`
- `interface{}` expected values
- `pkg/errors` stand-ins
- `TestMain` and flags
- `Example` functions
- unmarked prelude helpers

### Target tests: first stub each test reaches

- `ast.AstTest.TestString` → `ast.Program.String`
- `ast.AstTest.Test_Contains()[1]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[2]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[3]` → `ast.Contains`
- `ast.AstTest.Test_Equal()[1]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[2]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[3]` → `token.init`
- `ast.AstTest.Test_Equal()[4]` → `token.init`
- `ast.AstTest.Test_Equal()[5]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[6]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[7]` → `token.init`
- `ast.AstTest.Test_Equal()[8]` → `token.init`
- `ast.AstTest.Test_Equal()[9]` → `token.init`
- `ast.AstTest.Test_Parent()[1]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[2]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[3]` → `ast.Parent`
- `ast.AstTest.Test_Path()[1]` → `ast.Path`
- `ast.AstTest.Test_Path()[2]` → `ast.Path`
- `ast.AstTest.Test_treeToList` → `ast.treeToLinkedList`
- `lexer.LexerTest.TestLexerNextToken` → `lexer.New`
- `parser.ParserTest.ExampleParseExpr` → `parser.integerLiteralReplacer`
- `parser.ParserTest.ExampleParseFile` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignmentOperator()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBooleanExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestExceptionHandling` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalAssignment` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestInstanceVariable` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestNilExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[23]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[24]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[25]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[26]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[27]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[28]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[29]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[30]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[31]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[32]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[33]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[34]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseHash` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestReturnStatements` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSelfExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestStringLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSymbolExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `parser.TestBlockExpressionParsing` · `ast/ast.go`: The test compares bodyStmt.String() against the expected expression string, so returning an empty string fails that comparison. → **caught**
- `parser.TestBlockExpressionParsing` · `parser/parser.go`: The test checks each block parameter name with testLiteralExpression against "x"/"y", so the altered Value makes the parameter names mismatch. → **caught**
- `parser.TestBlockExpressionParsing` · `parser/parser.go`: checkParserErrors expects a nil error on valid input, but inverting this condition makes ParseProgram return a non-nil Errors when there are no errors. → **caught**
- `parser.TestConditionalExpression` · `parser/parser.go`: The test asserts exp.Alternative is nil for else-less if/unless inputs, but the inverted condition now builds a non-nil (empty) Alternative block, so that check fires. → **caught**
- `parser.TestConditionalExpression` · `parser/parser.go`: For modifier forms like 'x 3 if x < y' the test compares the consequence body to 'x(3)', but it now renders the condition 'x < y' instead, so the consequence comparison fails. → **caught**
- `parser.TestConditionalExpression` · `parser/parser.go`: checkParserErrors expects a nil error for these valid inputs, but the inverted test now returns a 'Parsing errors' error on every clean parse, so the test fails immediately. → **caught**
- `parser.TestExceptionHandling` · `parser/parser.go`: The test's type assertion to *ast.ExceptionHandlingBlock fails because parseExceptionHandlingBlock now always returns nil instead of the block. → **caught**
- `parser.TestExceptionHandling` · `parser/parser.go`: The test's DeepEqual check expects the rescue exception identifier to stringify as "e", but the stored value is now empty. → **caught**
- `parser.TestExceptionHandling` · `parser/parser.go`: The test compares len(begin.Rescues) to the expected rescue count, which becomes zero when the append is skipped. → **caught**
- `parser.TestFunctionParameterParsing` · `parser/parser.go`: The 'one param with parens' case expects the identifier value x, but taking the peek token's literal produces the closing paren instead, so testLiteralExpression's name check fails. → **caught**
- `parser.TestFunctionParameterParsing` · `parser/parser.go`: The 'no params with parens' case expects an empty parameter list, but the inverted guard skips that return and produces a bogus parameter, so the length check fails. → **caught**
- `parser.TestFunctionParameterParsing` · `parser/parser.go`: The 'one param block capture with parens' case expects zero parameters, but without the early return the captured name is added as a parameter, so the length check fails. → **caught**
- `parser.TestParseMultiAssignment` · `parser/parser.go`: With the loop waiting for a semicolon instead of a comma, `x, y, z = ...` stops after `x, y`, so the test's `reflect.DeepEqual(tt.variables, actualVars)` check sees the wrong variable list. → **caught**
- `parser.TestParseMultiAssignment` · `parser/parser.go`: Dropping the already-parsed left expression omits the first variable and first value, so the test's variable and value comparisons fail. → **caught**
- `parser.TestParseMultiAssignment` · `parser/parser.go`: Setting the assignment's right side to the left side makes `assign.Right.String()` return variable names instead of parsed values, so the test's value comparison fails. → **caught**
- `parser.TestParsingModuleExpressions` · `parser/parser.go`: The module name "A" is a CONST token, so parseModule now bails out and the test either gets a parse error from checkParserErrors or a nil expression failing the *ast.ModuleExpression assertion. → **caught**
- `parser.TestParsingModuleExpressions` · `parser/parser.go`: The inverted condition makes a successful parse of the valid input return a non-nil error, so checkParserErrors(t, err) fails. → **caught**
- `parser.TestParsingModuleExpressions` · `parser/parser.go`: With MODULE parsed by parseIdentifier, the first statement's expression is an *ast.Identifier instead of *ast.ModuleExpression, so the test's type assertion fails. → **caught**
- `parser.TestReturnStatements` · `ast/ast.go`: The test checks that returnStmt.TokenLiteral() equals "return", so the wrong literal fails that comparison. → **caught**
- `parser.TestReturnStatements` · `parser/parser.go`: For inputs like "return 5;" the inverted condition skips the early return and errors on a missing comma, so the test's statement-count check sees zero statements. → **caught**
- `parser.TestReturnStatements` · `parser/parser.go`: Removing the append means the parsed return statement is never added, so the test's len(program.Statements) != 1 check fails. → **caught**
- `parser.TestScopedIdentifierExpression` · `parser/parser.go`: The test's assertion that stmt.Expression is *ast.ScopedIdentifier should fail because the identifier case now takes the non-identifier fallback instead of building a ScopedIdentifier. → **caught**
- `parser.TestScopedIdentifierExpression` · `parser/parser.go`: The test's len(program.Statements) != 1 check should fail because the parsed statement is cleared instead of appended to the program. → **caught**
- `parser.TestScopedIdentifierExpression` · `parser/parser.go`: The test's *ast.ScopedIdentifier type assertion on stmt.Expression should fail because the function returns the bare *ast.Identifier. → **caught**
- `parser.TestStringLiteralExpression` · `parser/parser.go`: The node is still an *ast.StringLiteral, but its Value now comes from the following token, so the test's literal.Value != "hello world" comparison fails. → **caught**
- `parser.TestStringLiteralExpression` · `parser/parser.go`: The parsed expression is discarded, so stmt.Expression is nil and the test's `stmt.Expression.(*ast.StringLiteral)` type assertion fails, hitting the Fatalf. → **caught**
- `parser.TestStringLiteralExpression` · `parser/parser.go`: On this error-free input the inverted condition returns a non-nil error, so checkParserErrors(t, err) reports a parse error and the test fails. → **caught**
- `parser.TestWhileExpression` · `parser/parser.go`: Returning the condition instead of the loop makes stmt.Expression an infix expression, so the test's type assertion to *ast.LoopExpression fails. → **caught**
- `parser.TestWhileExpression` · `parser/parser.go`: Skipping the append leaves program.Statements empty, so the test's len(program.Statements) != 1 check fails. → **caught**
- `parser.TestWhileExpression` · `parser/parser.go`: Inverting the condition makes a clean parse return a non-nil error, so checkParserErrors fails even though there are no real errors. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -123,3 +123,13 @@
 - **Pointer identity** (`Contains` "not the same pointer"): construct a distinct equal object; rely on identity (no `equals` on pointer structs).
 - Never catch or expect the `TODO:` errors.
 - **Token-stream tests (lexer):** a Go table of `{type, literal}` checked in a loop with `t.Fail` → private `record Case(int expectedType, String expectedLiteral)` array and a loop asserting type and literal with `assertEquals`, ending the test on the first mismatch. Multi-line Go raw-string inputs are built with `String.join("\n", "line", …)` (explicit `\t`, backslashes escaped), never a text block (keeps tabs and trailing whitespace exact). `t.FailNow` on a premature end → `assertTrue(lexer.hasNext(), …)`.
+- **Nested `t.Run`** → `dynamicContainer(name, Stream<DynamicTest>)` inside a `@TestFactory` returning `Stream<DynamicNode>` (`Stream.<DynamicNode>of(…)`). A loop over a table *without* `t.Run` stays one `@Test` (or one dynamic test) with a `for` loop that ends the test at the first mismatch; only `t.Run` makes cases. Local `record Case(…)` inside the test method is fine; node-valued fields stay `Supplier`s. Empty `t.Run` bodies (check nothing) are left out with a comment; `t.Skip` → `assumeTrue(false, reason)`.
+- **Helpers returning `bool` after `t.Errorf`** (`testIdentifier`, `testInfixExpression`, …): `fail(…)` immediately (Java cannot continue after a failed assertion; pass/fail is the same), and `return false` only where Go merely `t.Logf`s and returns false (`testHashLiteral`, `testArrayLiteral` content mismatch): there the Java helper must **not** fail, and callers keep `if (!helper(…)) return;` exactly as in Go. Likewise a Go `t.Logf` without `t.Fail` is only logged (`System.out`), never asserted — asserting would be stricter than the original and can fail on correct code.
+- **`(T, error)` helpers** (`parseSource`, `parseExpression`): a record `Parsed(program, err)` / `ParsedExpr(expr, err)`; the translated call throws, so the helper catches **only** `Errors` (never `Error`/`TODO` stubs, never other exceptions) and returns it in `err`; `checkParserErrors(err)` fails if `err != null`. A call whose error is only checked for failure (`ParseFile` → `checkParserErrors`) is called directly and lets the exception fail the test.
+- **Go `len(s)` / `range s` of a possibly nil slice**: helpers `len(List)` (null → 0) and `orEmpty(List)`. `reflect.DeepEqual` on `[]string`/maps → `assertEquals` of `List`/`Map` (nil `null` vs empty list stays different: keep Go's nil-vs-empty in expected values). `reflect.TypeOf(x) == reflect.TypeOf(&T{})` → `assertEquals(T.class, typeOf(x))` with `typeOf(null) == null`. Type assertion `x.(*T)` → `assertInstanceOf(T.class, x)` (null fails like Go's `!ok`); `%T` only in messages (`getClass().getSimpleName()`).
+- **Assertion messages** that call project code (`toString`/`string()`) are lazy (`Supplier`) so a passing assertion never runs them.
+- **`interface{}` expected values** (`testLiteralExpression(exp, expected)`): `Object` with Go's type switch as `instanceof` chain: `Integer`/`Long` (Go `int`/`int64`), `String` (":" prefix = symbol), `Boolean`, `Map<String,String>`, `List<String>`, `null` (Go `nil`: always true, checks nothing — keep it). A small `record infix(Object left, String operator, Object right)` mirrors the Go struct.
+- **`github.com/pkg/errors` in tests**: `errors.New`/`fmt.Errorf(msg)` → `new RuntimeException(msg)`; `errors.Wrap(e, msg)` → `new RuntimeException(msg, e)`; `errors.WithStack(e)` → `new RuntimeException(e)`; `errors.Cause(e)` → follow `getCause()` to the innermost. `err.Error()` on any of these → helper `errorString(Throwable)` (`Errors.error()` / `unexpectedTokenError.error()`, else `getMessage()`). `reflect.DeepEqual(err1, err2)` on plain errors → same class, same message, equal causes (`errorsDeepEqual`).
+- **Go `TestMain` / flags**: a package-private static helper `TestMain()` (marker kept, not a test) reading the system property of the same name as the flag (`parser.mode`), called lazily by the parse helpers; the flag's variable is a static field (`parseMode`).
+- **`Example…` functions**: one `@Test` named like the Go function; stdout is collected in a `StringBuilder` and compared (`strip()`ed, like Go) with the `// output:` text; Go `%T` of an AST node → `"*ast." + getClass().getSimpleName()`.
+- **Shared prelude helpers** with no Go counterpart (`singleExprStmt`, `firstExprStmt`, `singleCall`, AST builders `ident`, `list`, …) carry no marker.

```

## object, 2026-12-04T14:49:14+00:00

- **Status:** done; 80 tests; seed 472127
- **Mutation:** 54 of 54 kept breaks caught (20 sampled tests)
- **Cost:** $2.36 (forward $2.18, back $0.08, mutator $0.10)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `object.TestAddMethod` | passed | 3/3 | verified |
| `object.TestArrayPush` | passed | 3/3 | verified |
| `object.TestArrayUnshift` | passed | – | verified |
| `object.TestBasicObjectInitialize` | passed | – | verified |
| `object.TestBasicObjectMethodMissing` | passed | 3/3 | verified |
| `object.TestBooleanEq` | passed | – | verified |
| `object.TestBooleanNeq` | passed | – | verified |
| `object.TestBoolean_hashKey` | passed | – | verified |
| `object.TestClassClass` | passed | – | verified |
| `object.TestClassInitialize` | passed | – | verified |
| `object.TestClassInspect` | passed | – | verified |
| `object.TestClassInstanceInspect` | passed | – | verified |
| `object.TestClassMethods` | passed | 2/2 | verified |
| `object.TestClassNew` | passed | – | verified |
| `object.TestClassSuperClass` | passed | – | verified |
| `object.TestClassSuperclass` | passed | – | verified |
| `object.TestClassType` | passed | – | verified |
| `object.TestClass_hashKey` | passed | 3/3 | verified |
| `object.TestEnvStat` | passed | – | verified |
| `object.TestEnvironmentGet` | passed | – | verified |
| `object.TestEnvironmentSet` | passed | – | verified |
| `object.TestEnvironmentSetGlobal` | passed | – | verified |
| `object.TestExceptionClassException` | passed | – | verified |
| `object.TestExceptionException` | passed | – | verified |
| `object.TestExceptionInitialize` | passed | 1/1 | verified |
| `object.TestExceptionToS` | passed | 3/3 | verified |
| `object.TestExtractBlockFromArgs` | passed | – | verified |
| `object.TestFileDirname` | passed | – | verified |
| `object.TestFileExpandPath` | passed | – | verified |
| `object.TestFunctionCall` | passed | – | verified |
| `object.TestGetMethods` | passed | – | verified |
| `object.TestHashGet` | passed | – | verified |
| `object.TestHashMap` | passed | – | verified |
| `object.TestHashSet` | passed | – | verified |
| `object.TestIntegerAdd` | passed | – | verified |
| `object.TestIntegerDiv` | passed | 3/3 | verified |
| `object.TestIntegerEq` | passed | – | verified |
| `object.TestIntegerGt` | passed | – | verified |
| `object.TestIntegerGte` | passed | – | verified |
| `object.TestIntegerLt` | passed | – | verified |
| `object.TestIntegerLte` | passed | 3/3 | verified |
| `object.TestIntegerModulo` | passed | 3/3 | verified |
| `object.TestIntegerMul` | passed | – | verified |
| `object.TestIntegerNeq` | passed | – | verified |
| `object.TestIntegerSpaceship` | passed | – | verified |
| `object.TestIntegerSub` | passed | – | verified |
| `object.TestInteger_hashKey` | passed | – | verified |
| `object.TestKernelBlockGiven` | passed | 3/3 | verified |
| `object.TestKernelClass` | passed | 3/3 | verified |
| `object.TestKernelExtend` | passed | – | verified |
| `object.TestKernelIsNil` | passed | – | verified |
| `object.TestKernelMethods` | passed | – | verified |
| `object.TestKernelRaise` | passed | – | verified |
| `object.TestKernelRequire` | passed | – | verified |
| `object.TestKernelTap` | passed | – | verified |
| `object.TestKernelToS` | passed | 3/3 | verified |
| `object.TestModuleAncestors` | passed | – | verified |
| `object.TestModuleAppendFeatures` | passed | 3/3 | verified |
| `object.TestModuleInclude` | passed | – | verified |
| `object.TestModuleIncludedModules` | passed | – | verified |
| `object.TestModuleInstanceMethods` | passed | – | verified |
| `object.TestModuleToS` | passed | – | verified |
| `object.TestModule_hashKey` | passed | 3/3 | verified |
| `object.TestNewClass` | passed | – | verified |
| `object.TestNilIsNil` | passed | – | verified |
| `object.TestProcCall` | passed | – | verified |
| `object.TestSend` | passed | – | verified |
| `object.TestStringAdd` | passed | – | verified |
| `object.TestString_hashKey` | passed | – | verified |
| `object.TestSymbolToS` | passed | 1/1 | verified |
| `object.TestSymbol_hashKey` | passed | 3/3 | verified |
| `object.TestWithArity` | passed | 2/2 | verified |
| `object.TestWithScopedLocalVariables` | passed | 3/3 | verified |
| `object.Test_hash` | passed | – | verified |
| `object.Test_localVariableGuardClone` | passed | – | verified |
| `object.Test_localVariableGuardGet` | passed | 3/3 | verified |
| `object.Test_localVariableGuardGetAll` | passed | – | verified |
| `object.Test_localVariableGuardSet` | passed | – | verified |
| `object.Test_localVariableGuardUnset` | passed | – | verified |
| `object.Test_stringify` | passed | – | verified |

### Forward translator summary

The kernel fork had already finished, and `30_kernel.java` was included in the assembled `ObjectTest.java`. Nothing more is needed for that step.

The final file has all 80 ids marked once and compiles. 18 tests fail with a TODO stub error and 150 with `NoClassDefFoundError` from the skeleton's failing `ObjectPackage` static initialiser, as described in my summary above.

### Target tests: first stub each test reaches

- `ast.AstTest.TestString` → `ast.Program.String`
- `ast.AstTest.Test_Contains()[1]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[2]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[3]` → `ast.Contains`
- `ast.AstTest.Test_Equal()[1]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[2]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[3]` → `token.init`
- `ast.AstTest.Test_Equal()[4]` → `token.init`
- `ast.AstTest.Test_Equal()[5]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[6]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[7]` → `token.init`
- `ast.AstTest.Test_Equal()[8]` → `token.init`
- `ast.AstTest.Test_Equal()[9]` → `token.init`
- `ast.AstTest.Test_Parent()[1]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[2]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[3]` → `ast.Parent`
- `ast.AstTest.Test_Path()[1]` → `ast.Path`
- `ast.AstTest.Test_Path()[2]` → `ast.Path`
- `ast.AstTest.Test_treeToList` → `ast.treeToLinkedList`
- `lexer.LexerTest.TestLexerNextToken` → `lexer.New`
- `object.ObjectTest.TestAddMethod()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayPush()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayPush()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayUnshift()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayUnshift()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestBasicObjectInitialize` → `object.arrayMethods`
- `object.ObjectTest.TestBasicObjectMethodMissing` → `object.arrayMethods`
- `object.ObjectTest.TestBooleanEq` → `object.arrayMethods`
- `object.ObjectTest.TestBooleanNeq` → `object.arrayMethods`
- `object.ObjectTest.TestBoolean_hashKey` → `object.Boolean.hashKey`
- `object.ObjectTest.TestClassClass` → `object.class.Class`
- `object.ObjectTest.TestClassInitialize` → `object.arrayMethods`
- `object.ObjectTest.TestClassInspect` → `object.class.Inspect`
- `object.ObjectTest.TestClassInstanceInspect` → `object.classInstance.Inspect`
- `object.ObjectTest.TestClassMethods` → `object.arrayMethods`
- `object.ObjectTest.TestClassNew` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperClass` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestClassType` → `object.class.Type`
- `object.ObjectTest.TestClass_hashKey` → `object.class.hashKey`
- `object.ObjectTest.TestEnvStat()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSet` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionClassException()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionClassException()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[2][2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionToS` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestFileDirname` → `object.arrayMethods`
- `object.ObjectTest.TestFileExpandPath()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestFileExpandPath()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestFunctionCall` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[10]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[11]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[12]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[7]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[8]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[9]` → `object.arrayMethods`
- `object.ObjectTest.TestHashGet()[1]` → `object.String.hashKey`
- `object.ObjectTest.TestHashGet()[2]` → `object.Hash.Get`
- `object.ObjectTest.TestHashGet()[3]` → `object.Hash.Get`
- `object.ObjectTest.TestHashMap()[1]` → `object.String.hashKey`
- `object.ObjectTest.TestHashMap()[2]` → `object.Hash.Map`
- `object.ObjectTest.TestHashSet()[1]` → `object.Hash.Set`
- `object.ObjectTest.TestHashSet()[2]` → `object.Hash.Set`
- `object.ObjectTest.TestIntegerAdd` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerDiv` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerEq` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerGt` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerGte` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerLt` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerLte` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerModulo` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerMul` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerNeq` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerSpaceship` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerSub` → `object.arrayMethods`
- `object.ObjectTest.TestInteger_hashKey` → `object.Integer.hashKey`
- `object.ObjectTest.TestKernelBlockGiven()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelBlockGiven()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelExtend` → `object.arrayMethods`
- `object.ObjectTest.TestKernelIsNil` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[10]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[7]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[8]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[9]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelToS()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelToS()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleIncludedModules` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModule_hashKey` → `object.Module.hashKey`
- `object.ObjectTest.TestNewClass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestNewClass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestNilIsNil` → `object.arrayMethods`
- `object.ObjectTest.TestProcCall()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestProcCall()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestSend()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestSend()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestStringAdd` → `object.arrayMethods`
- `object.ObjectTest.TestString_hashKey` → `object.String.hashKey`
- `object.ObjectTest.TestSymbolToS` → `object.arrayMethods`
- `object.ObjectTest.TestSymbol_hashKey` → `object.Symbol.hashKey`
- `object.ObjectTest.TestWithArity` → `object.arrayMethods`
- `object.ObjectTest.TestWithScopedLocalVariables` → `object.arrayMethods`
- `object.ObjectTest.Test_hash()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_hash()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardClone` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardGet` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardGetAll` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[3]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardUnset` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[3]` → `object.arrayMethods`
- `parser.ParserTest.ExampleParseExpr` → `parser.integerLiteralReplacer`
- `parser.ParserTest.ExampleParseFile` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignmentOperator()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBooleanExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestExceptionHandling` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalAssignment` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestInstanceVariable` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestNilExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[23]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[24]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[25]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[26]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[27]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[28]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[29]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[30]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[31]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[32]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[33]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[34]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseHash` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestReturnStatements` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSelfExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestStringLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSymbolExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `object.TestAddMethod` · `object/send.go`: Every subtest looks up "foo" via Methods().Get, but the method is now stored under an empty name, so the lookup fails. → **caught**
- `object.TestAddMethod` · `object/module.go`: The module subtest calls module.Class().Methods().Get("foo"); the inverted condition returns moduleClass instead of the eigenclass, so "foo" is not found. → **caught**
- `object.TestAddMethod` · `object/eigenclass.go`: The extended-object and extended-self subtests check that the eigenclass still has the pre-existing "bar" method, which is dropped when the provided methods map is ignored. → **caught**
- `object.TestArrayPush` · `object/array.go`: The test expects the first argument (17) to be appended, but args[1:] drops it, so the result and receiver no longer match expectedResult. → **caught**
- `object.TestArrayPush` · `object/array.go`: Both subtests compare the returned object with expectedResult, so returning a fresh empty Array fails checkResult. → **caught**
- `object.TestArrayPush` · `object/array.go`: The test uses reflect.DeepEqual to verify the receiver array was mutated, so mutating a new Array instead leaves the receiver empty. → **caught**
- `object.TestBasicObjectMethodMissing` · `object/basic_object.go`: The test passes exactly one argument, so this condition now returns an ArgumentError, but checkError expects the no-method error. → **caught**
- `object.TestBasicObjectMethodMissing` · `object/basic_object.go`: With a *Symbol argument the inverted condition returns a TypeError instead of the NoMethodError checkError expects. → **caught**
- `object.TestBasicObjectMethodMissing` · `object/basic_object.go`: The test's checkResult expects a nil result, but this returns the argument object instead. → **caught**
- `object.TestClassMethods` · `object/class.go`: Returning a nil MethodSet instead of the stored instance methods makes reflect.DeepEqual against the expected non-nil method set fail. → **caught**
- `object.TestClassMethods` · `object/class.go`: Returning a fresh empty method set built from nil loses the "a_method" entry, so the DeepEqual check against the expected set fails. → **caught**
- `object.TestClassMethods` · `object/method_set.go`: Dropping the methods map means the expected and actual method sets compare unequal in the DeepEqual check. → **not kept: the original test does not catch it**
- `object.TestClass_hashKey` · `object/class.go`: The third check fails because every class hashes only its constant type, so different names produce the same hash key. → **caught**
- `object.TestClass_hashKey` · `object/class.go`: The third check fails because the name is never written to the hasher, leaving every class with the same FNV offset-basis value. → **caught**
- `object.TestClass_hashKey` · `object/class.go`: The third check fails because hashKey always returns the zero hashKey, so different names compare equal. → **caught**
- `object.TestExceptionInitialize` · `object/exception.go`: The without-args subtest expects the message "Exception", but this produces "Exception!". → **caught**
- `object.TestExceptionInitialize` · `object/exception.go`: Skipping the setter leaves the receiver's message empty, so the subtest's expected message check fails. → **not kept: does not build**
- `object.TestExceptionToS` · `object/exception.go`: Using the environment instead of the receiver makes the assertion fail, so exceptionToS returns nil and the test's result comparison fails. → **caught**
- `object.TestExceptionToS` · `object/exception.go`: Inverting the assertion condition skips the String return for the test's Exception, so checkResult gets nil. → **caught**
- `object.TestExceptionToS` · `object/exception.go`: Returning the non-nil exception as the error makes the test's checkError with expected nil fail. → **caught**
- `object.TestIntegerDiv` · `object/integer.go`: The first test expects 4 / 2 to equal NewInteger(2), but this returns NewInteger(8). → **caught**
- `object.TestIntegerDiv` · `object/integer.go`: The first test expects a nil error for divisor 2, but the inverted condition returns NewZeroDivisionError. → **caught**
- `object.TestIntegerDiv` · `object/integer.go`: The second test expects a coercion TypeError for a String argument, but this returns a ZeroDivisionError instead. → **caught**
- `object.TestIntegerLte` · `object/integer.go`: The test case comparing 4 with 4 expects TRUE, but a strict < makes the equal case fall through to FALSE. → **caught**
- `object.TestIntegerLte` · `object/integer.go`: Negating stored values reverses the comparison order, so the 4 <= 6 case returns FALSE instead of the expected TRUE. → **caught**
- `object.TestIntegerLte` · `object/exception.go`: The String-argument case expects "comparison of Integer with String failed", but dropping the args leaves an unresolved %s placeholder, which checkError rejects. → **caught**
- `object.TestIntegerModulo` · `object/integer.go`: The first test expects 4 % 3 == 1, but addition returns 7, which checkResult catches. → **caught**
- `object.TestIntegerModulo` · `object/integer.go`: The second test expects a coercion TypeError for a String argument, but returning nil makes checkError see no error. → **caught**
- `object.TestIntegerModulo` · `object/integer.go`: The first test passes an Integer and expects no error, but the inverted condition returns a coercion error, which checkError catches. → **caught**
- `object.TestKernelBlockGiven` · `object/kernel.go`: The inverted condition makes the 'block present' subtest return FALSE instead of the TRUE its checkResult expects. → **caught**
- `object.TestKernelBlockGiven` · `object/kernel.go`: The 'block present' subtest expects TRUE from checkResult but now receives FALSE. → **caught**
- `object.TestKernelBlockGiven` · `object/kernel.go`: The nil-block path no longer returns FALSE and falls through to TRUE, so the 'no block present' subtest's checkResult against FALSE fails. → **caught**
- `object.TestKernelClass` · `object/kernel.go`: The "class object" and "class class" subtests expect classClass, but kernelClass now returns moduleClass for class receivers, so reflect.DeepEqual fails. → **caught**
- `object.TestKernelClass` · `object/kernel.go`: Inverting the type assertion sends the regular Integer receiver down the class-object branch, returning classClass instead of the expected integerClass. → **caught**
- `object.TestKernelClass` · `object/kernel.go`: Returning the receiver itself makes the "regular object" subtest's result.(*class) assertion fail instead of yielding integerClass. → **caught**
- `object.TestKernelToS` · `object/kernel.go`: Both subtests compare the result against "#<Module:%p>"; formatting the pointer with %v instead of %p yields a different string, so checkResult fails. → **caught**
- `object.TestKernelToS` · `object/kernel.go`: The "self object as receiver" subtest expects the pointer of self.RubyObject, but without unwrapping Self the pointer printed belongs to the *Self wrapper, so checkResult fails. → **caught**
- `object.TestKernelToS` · `object/kernel.go`: Both subtests call checkError(t, err, nil), which fails as soon as a non-nil error is returned. → **caught**
- `object.TestModuleAppendFeatures` · `object/module.go`: The argument-validation subtest expects a wrong-argument-type error, but this returns a NoMethodError instead. → **caught**
- `object.TestModuleAppendFeatures` · `object/module.go`: The add-constants subtest expects uppercase A, B, and C to be copied, while the local-variable subtest expects lowercase keys not to be copied; inverting the case check breaks both. → **caught**
- `object.TestModuleAppendFeatures` · `object/module.go`: The return-value subtest compares the returned object with the module argument, but this returns nil. → **caught**
- `object.TestModule_hashKey` · `object/module.go`: The final check expects modules with different names to hash differently, but hashing the type gives every Module the same key. → **caught**
- `object.TestModule_hashKey` · `object/module.go`: Without writing the name into the hasher, every module returns the hash of empty input, so the different-content check fails. → **caught**
- `object.TestModule_hashKey` · `object/module.go`: Returning a constant hash value makes all modules compare equal, so the test's different-content inequality check fails. → **caught**
- `object.TestSymbolToS` · `object/symbol.go`: checkResult compares the returned String's Value against "foo", so the mismatched literal is caught. → **not kept: does not build**
- `object.TestSymbolToS` · `object/symbol.go`: The receiver is a *Symbol, so the wrong type assertion is always false and the function returns nil,nil, which checkResult catches. → **caught**
- `object.TestSymbolToS` · `object/symbol.go`: Returning the receiver *Symbol instead of a new *String skips the conversion, so checkResult fails comparing it to the expected *String. → **not kept: does not build**
- `object.TestSymbol_hashKey` · `object/symbol.go`: With no bytes written to the hasher, every symbol gets the same FNV offset basis, so hello1.hashKey() == diff1.hashKey() and the test's final 'different content have same hash keys' check fails. → **caught**
- `object.TestSymbol_hashKey` · `object/symbol.go`: Every Symbol has Type SYMBOL, so all symbols hash the same constant string, making hello1.hashKey() == diff1.hashKey() and failing the test's third check. → **caught**
- `object.TestSymbol_hashKey` · `object/symbol.go`: The zero hashKey is returned for every symbol, so hello1 and diff1 compare equal and the test's 'different content have same hash keys' check fails. → **caught**
- `object.TestWithArity` · `object/method_set.go`: With arity 1 and two arguments the condition becomes false, so the wrapper returns NewInteger(1) instead of the expected nil/NewWrongNumberOfArgumentsError(1, 2), failing checkResult and checkError. → **caught**
- `object.TestWithArity` · `object/method_set.go`: Swapping expected and actual flips the error message from 'given 2, expected 1' to 'given 1, expected 2', which checkError's message comparison catches. → **caught**
- `object.TestWithArity` · `object/exception.go`: Rendering the expected count as 'given' and the actual count as 'expected' produces a message that mismatches the test's NewWrongNumberOfArgumentsError(1, 2) and (2, 1) expectations checked by checkError. → **not kept: the original test does not catch it**
- `object.TestWithScopedLocalVariables` · `object/environment.go`: The test checks that the guard's embedded Environment equals env, which fails when it is set to nil. → **caught**
- `object.TestWithScopedLocalVariables` · `object/environment.go`: The test expects localVariables to be an empty environment, but e.GetAll() copies env's foo and Bar entries, so the DeepEqual check fails. → **caught**
- `object.TestWithScopedLocalVariables` · `object/environment.go`: The test asserts the returned value is a *localVariableGuard, so returning guard.Environment makes that type assertion fail. → **caught**
- `object.Test_localVariableGuardGet` · `object/environment.go`: Treating Foo as a local variable makes Get return not-found, so the constants subtest fails its ok check. → **caught**
- `object.Test_localVariableGuardGet` · `object/environment.go`: For foo the guard now returns the embedded environment's TRUE instead of the local FALSE, so checkResult(t, FALSE, val) fails. → **caught**
- `object.Test_localVariableGuardGet` · `object/environment.go`: Forcing ok to true makes Get("qux") report found, failing the expected-not-to-contain-qux check. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -133,3 +133,19 @@
 - **Go `TestMain` / flags**: a package-private static helper `TestMain()` (marker kept, not a test) reading the system property of the same name as the flag (`parser.mode`), called lazily by the parse helpers; the flag's variable is a static field (`parseMode`).
 - **`Example…` functions**: one `@Test` named like the Go function; stdout is collected in a `StringBuilder` and compared (`strip()`ed, like Go) with the `// output:` text; Go `%T` of an AST node → `"*ast." + getClass().getSimpleName()`.
 - **Shared prelude helpers** with no Go counterpart (`singleExprStmt`, `firstExprStmt`, `singleCall`, AST builders `ident`, `list`, …) carry no marker.
+
+### Added by package `object` (tests)
+
+- **One class** `src/test/java/object/ObjectTest.java` (`class ObjectTest`) for all Go test files of the package, in file-name order; the shared helpers (`Result`/`call`, `deepEqual`/`assertDeepEqual`, builders `integer`, `str`, `sym`, `bool`, `arrayOf`, `callContext`, and the Go helpers `mustCall`, `checkError`, `checkResult`, `toString`, `testRubyObject`) sit at the top.
+- **`(T, error)` calls** (the translated call returns `T` and throws on error): `Result r = call(() -> f(…))`, then `r.result()` / `r.err()` (`err == null` ⇔ Go `err == nil`). `call` catches **only** `RuntimeException` (the translated Go errors), never `Error`, so stubs still fail the test. When Go uses `mustCall(f())`/panics on error, or ignores the error but only needs the value, call directly (`mustCall(f())`): an error then fails the test just as the panic would. When Go reads `result, _ := f()` and the call may fail, use `call` (result is `null` on error).
+- **Go `nil`** (`RubyObject`, `error`, `Environment`) → `null`. Go `error` values → `Throwable`: expected errors are built with the real constructors (`ObjectPackage.newZeroDivisionError()`, …); `fmt.Errorf("x")`/`errors.New("x")` → `new RuntimeException("x")`; an eval/method func literal `return nil, err` → `throw err` (as `RuntimeException`), `return x, nil` → `return x`, `return nil, nil` → `return null`.
+- **`reflect.DeepEqual`** → `deepEqual`/`assertDeepEqual` (same class, all declared instance fields recursively up the hierarchy, lists/maps elementwise whatever the concrete collection class, `Optional`, arrays, cycles allowed, boxed values/`String` by `equals`, errors by class + fields (`java.*` throwables by message + cause), lambdas never equal unless identical, as in Go). `checkError`/`checkResult` use it. Pointer equality (`==`, `assertNotSame`/`assertSame`) only where Go compares pointers. A Go `t.Logf` + `t.Fail()` → fail with the same text.
+- **Go literals** `&Integer{Value: 1}`, `&String{"x"}`, `&Symbol{…}`, `&Boolean{…}`, `&Array{Elements: …}` → the `integer`, `str`, `sym`, `bool`, `arrayOf` helpers (they do not call project code); `NewInteger(1)`, `NewArray(...)`, `TRUE`, `NIL` → the real `ObjectPackage.newInteger(1)`, `ObjectPackage.newArray(...)`, `ObjectPackage.TRUE`, … . Other pointer-struct literals (`&Function{…}`, `&Proc{…}`, `&Self{…}`, `&Hash{}`, `&callContext{…}`) → `new T()` + field assignments inline (or the `callContext(env, eval, receiver)` helper). Unexported Go package vars/funcs are reached as package-private statics of `ObjectPackage` (`ObjectPackage.objectClass`, `ObjectPackage.integerAdd(ctx, args)`).
+- **Closures that assign a captured Go variable** (`var actualEvalNode ast.Node` set inside `eval`) → a one-element array holder (`Object[] holder = new Object[1]`) or `AtomicReference`; Go `nil` initial value = `null`.
+- **Go `ok` checks with `t.FailNow()`** (`actual, ok := env.Get(k); if !ok {FailNow}`) → `assertTrue(opt.isPresent(), …)` then compare `opt.get()`; `ok` expected false → `assertTrue(opt.isEmpty())`.
+- **Table tests without `t.Run`** → one `@Test` with a loop over a local `record Case`; **with `t.Run`** → `@TestFactory` with one `dynamicTest(<Go name>, …)` per case (see above), nested `t.Run` → `dynamicContainer`. Cases whose inputs call project code are built inside the dynamic test (`Supplier`s), never when the table is declared.
+- **Go `map[string]RubyMethod{…}`** literals → `Map<String, RubyMethod>` (`new HashMap<>()` + `put`, or `Map.of` when never mutated); Go func literals of type `MethodFunc` → lambdas `(context, args) -> …` (`args` is `RubyObject[]`).
+- **Helper classes/names** that exist only inside one group of tests must start with a prefix naming the Go test file (`class_…`, `kernel_…`) so every helper is unique in the single class.
+- **Go `%p` of a pointer in an expected string**: Java has no addresses. Where the Go test formats the *same* object it inspects (`#<Module:%p>`), expected text is `"0x" + Long.toHexString(System.identityHashCode(obj))` (helpers `module_pointer`/`kernel_pointer`), so the implementation must format identity the same way; where the object is created inside the code under test (`TestClassInstanceInspect`), match with the regex `0x[0-9a-fA-F]+`.
+- **Fixture files** that Go tests read from `./fixtures` (`kernelRequire`) are (re)created by the test under the working directory (`kernel_fixtures()`) with the original contents before the call.
+- **Static-init failures:** after the first test hits the failing `ObjectPackage` static initialiser, later tests show `NoClassDefFoundError`; this comes from the skeleton, not the tests.

```

## evaluator, 2026-12-04T15:05:11+00:00

- **Status:** done; 29 tests; seed 472127
- **Mutation:** 22 of 22 kept breaks caught (8 sampled tests)
- **Cost:** $0.86 (forward $0.73, back $0.05, mutator $0.09)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `evaluator.TestArrayIndexExpressions` | passed | – | verified |
| `evaluator.TestArrayLiterals` | passed | – | verified |
| `evaluator.TestAssignment` | passed | – | verified |
| `evaluator.TestBangOperator` | passed | – | verified |
| `evaluator.TestClassObject` | passed | 3/3 | verified |
| `evaluator.TestConditionalExpression` | passed | – | verified |
| `evaluator.TestErrorHandling` | passed | 3/3 | verified |
| `evaluator.TestEvalBooleanExpression` | passed | – | verified |
| `evaluator.TestEvalComment` | passed | 3/3 | verified |
| `evaluator.TestEvalIntegerExpression` | passed | 3/3 | verified |
| `evaluator.TestExceptionHandlingBlock` | passed | – | verified |
| `evaluator.TestFunctionApplication` | passed | 3/3 | verified |
| `evaluator.TestFunctionObject` | passed | – | verified |
| `evaluator.TestGlobalAssignmentExpression` | passed | – | verified |
| `evaluator.TestGlobalLiteral` | passed | – | verified |
| `evaluator.TestHashIndexExpressions` | passed | 3/3 | verified |
| `evaluator.TestHashLiteral` | passed | – | verified |
| `evaluator.TestInstanceVariable` | passed | – | verified |
| `evaluator.TestKeyword__File__` | passed | – | verified |
| `evaluator.TestMethodCalls` | passed | – | verified |
| `evaluator.TestModuleObject` | passed | – | verified |
| `evaluator.TestMultiAssignment` | passed | 2/2 | verified |
| `evaluator.TestNilExpression` | passed | – | verified |
| `evaluator.TestReturnStatements` | passed | – | verified |
| `evaluator.TestScopedIdentifierExpression` | passed | 2/2 | verified |
| `evaluator.TestSelfExpression` | passed | – | verified |
| `evaluator.TestStringConcatenation` | passed | – | verified |
| `evaluator.TestStringLiteral` | passed | – | verified |
| `evaluator.TestSymbolLiteral` | passed | – | verified |

### Forward translator summary

All 28 evaluator tests are translated, and every one fails at a stub. I ran `./mvnw -B test`: `EvaluatorTest` compiled and ran 56 cases, and none passed. The first failed with `TODO: object.arrayMethods`. The other 55 failed with `Could not initialize class object.ObjectPackage`, which is the skeleton's static-init failure that `ObjectTest` already shows after its first stub error. I didn't touch any skeleton files.

**Files written**
- `src/test/java/evaluator/EvaluatorTest.java` has all the tests plus the Go helpers: `testEval`, `checkError`, `testObject`, `testIntegerObject`, `testBooleanObject`, `testStringObject`, `testSymbolObject`, `testHashObject`, `testArrayObject`, `testNilObject`, `testExceptionObject` and `mustGet`. Each carries its `// go: evaluator.<id>` marker, 29 in total, and all table cases and expected values are kept.
- `translated/CONVENTIONS.md` has a new "Added by package `evaluator` (tests)" section.

**Rules added to CONVENTIONS.md**
- **Result wrapper:** `testEval` returns a record `Evaluated(obj, err)` and catches only `RuntimeException`, never the `TODO` stub errors.
- **Parse failures:** a parse failure becomes `newSyntaxError(e)`, as in Go.
- **Direct calls:** `ParseFile` and `Eval` in `TestKeyword__File__` are called directly, so a thrown error fails the test.
- **`errors.Cause`:** it becomes a helper `errorsCause` that follows `stackError.cause()` and then `getCause()` to the innermost error.
- **Table tests:** a table without `t.Run` is one `@Test` with a loop. A table with `t.Run` is a `@TestFactory`, using `dynamicContainer` where `t.Run` nests.
- **Expected values and comparisons:**
  - The Go `interface{}` expected-value switch becomes an `instanceof` chain.
  - Pointer comparisons stay as `!=`.
  - `reflect.DeepEqual` is a local `deepEqual` helper.
  - A Go `env.Get` that ignores the `ok` flag uses `.orElse(null)`.
  - Go raw strings keep their tabs and newlines as explicit escapes.

### Target tests: first stub each test reaches

- `ast.AstTest.TestString` → `ast.Program.String`
- `ast.AstTest.Test_Contains()[1]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[2]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[3]` → `ast.Contains`
- `ast.AstTest.Test_Equal()[1]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[2]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[3]` → `token.init`
- `ast.AstTest.Test_Equal()[4]` → `token.init`
- `ast.AstTest.Test_Equal()[5]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[6]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[7]` → `token.init`
- `ast.AstTest.Test_Equal()[8]` → `token.init`
- `ast.AstTest.Test_Equal()[9]` → `token.init`
- `ast.AstTest.Test_Parent()[1]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[2]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[3]` → `ast.Parent`
- `ast.AstTest.Test_Path()[1]` → `ast.Path`
- `ast.AstTest.Test_Path()[2]` → `ast.Path`
- `ast.AstTest.Test_treeToList` → `ast.treeToLinkedList`
- `evaluator.EvaluatorTest.TestArrayIndexExpressions` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestArrayLiterals` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[6]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestBangOperator` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestClassObject` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestConditionalExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestErrorHandling` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestEvalBooleanExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestEvalComment` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestEvalIntegerExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[6]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[7]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[8]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[9]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionApplication` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalLiteral` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestHashIndexExpressions` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestHashLiteral` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestInstanceVariable` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestKeyword__File__` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMethodCalls` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestModuleObject()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestModuleObject()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestModuleObject()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestNilExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestReturnStatements` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestScopedIdentifierExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestSelfExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestStringConcatenation` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestStringLiteral` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestSymbolLiteral` → `object.arrayMethods`
- `lexer.LexerTest.TestLexerNextToken` → `lexer.New`
- `object.ObjectTest.TestAddMethod()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayPush()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayPush()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayUnshift()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayUnshift()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestBasicObjectInitialize` → `object.arrayMethods`
- `object.ObjectTest.TestBasicObjectMethodMissing` → `object.arrayMethods`
- `object.ObjectTest.TestBooleanEq` → `object.arrayMethods`
- `object.ObjectTest.TestBooleanNeq` → `object.arrayMethods`
- `object.ObjectTest.TestBoolean_hashKey` → `object.Boolean.hashKey`
- `object.ObjectTest.TestClassClass` → `object.class.Class`
- `object.ObjectTest.TestClassInitialize` → `object.arrayMethods`
- `object.ObjectTest.TestClassInspect` → `object.class.Inspect`
- `object.ObjectTest.TestClassInstanceInspect` → `object.classInstance.Inspect`
- `object.ObjectTest.TestClassMethods` → `object.arrayMethods`
- `object.ObjectTest.TestClassNew` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperClass` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestClassType` → `object.class.Type`
- `object.ObjectTest.TestClass_hashKey` → `object.class.hashKey`
- `object.ObjectTest.TestEnvStat()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSet` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionClassException()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionClassException()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[2][2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionToS` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestFileDirname` → `object.arrayMethods`
- `object.ObjectTest.TestFileExpandPath()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestFileExpandPath()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestFunctionCall` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[10]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[11]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[12]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[7]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[8]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[9]` → `object.arrayMethods`
- `object.ObjectTest.TestHashGet()[1]` → `object.String.hashKey`
- `object.ObjectTest.TestHashGet()[2]` → `object.Hash.Get`
- `object.ObjectTest.TestHashGet()[3]` → `object.Hash.Get`
- `object.ObjectTest.TestHashMap()[1]` → `object.String.hashKey`
- `object.ObjectTest.TestHashMap()[2]` → `object.Hash.Map`
- `object.ObjectTest.TestHashSet()[1]` → `object.Hash.Set`
- `object.ObjectTest.TestHashSet()[2]` → `object.Hash.Set`
- `object.ObjectTest.TestIntegerAdd` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerDiv` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerEq` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerGt` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerGte` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerLt` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerLte` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerModulo` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerMul` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerNeq` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerSpaceship` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerSub` → `object.arrayMethods`
- `object.ObjectTest.TestInteger_hashKey` → `object.Integer.hashKey`
- `object.ObjectTest.TestKernelBlockGiven()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelBlockGiven()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelExtend` → `object.arrayMethods`
- `object.ObjectTest.TestKernelIsNil` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[10]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[7]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[8]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[9]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelToS()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelToS()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleIncludedModules` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModule_hashKey` → `object.Module.hashKey`
- `object.ObjectTest.TestNewClass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestNewClass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestNilIsNil` → `object.arrayMethods`
- `object.ObjectTest.TestProcCall()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestProcCall()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestSend()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestSend()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestStringAdd` → `object.arrayMethods`
- `object.ObjectTest.TestString_hashKey` → `object.String.hashKey`
- `object.ObjectTest.TestSymbolToS` → `object.arrayMethods`
- `object.ObjectTest.TestSymbol_hashKey` → `object.Symbol.hashKey`
- `object.ObjectTest.TestWithArity` → `object.arrayMethods`
- `object.ObjectTest.TestWithScopedLocalVariables` → `object.arrayMethods`
- `object.ObjectTest.Test_hash()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_hash()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardClone` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardGet` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardGetAll` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[3]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardUnset` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[3]` → `object.arrayMethods`
- `parser.ParserTest.ExampleParseExpr` → `parser.integerLiteralReplacer`
- `parser.ParserTest.ExampleParseFile` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignmentOperator()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBooleanExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestExceptionHandling` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalAssignment` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestInstanceVariable` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestNilExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[23]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[24]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[25]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[26]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[27]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[28]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[29]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[30]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[31]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[32]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[33]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[34]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseHash` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestReturnStatements` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSelfExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestStringLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSymbolExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `evaluator.TestClassObject` · `evaluator/evaluator.go`: The test compares the class's superclass Inspect() to "Object" for classes with no explicit superclass, so it will see "BasicObject" and fail. → **caught**
- `evaluator.TestClassObject` · `evaluator/evaluator.go`: Without setting the class environment's self, the method is not added to the class and the class name is bound to the outer main object, so the test's class type and method-map checks fail. → **caught**
- `evaluator.TestClassObject` · `evaluator/evaluator.go`: This inverts the superclass lookup guard so every existing superclass is reported as an uninitialized constant, and the test's checkError fails. → **caught**
- `evaluator.TestErrorHandling` · `evaluator/evaluator.go`: Inverting the error check swallows the error from `return true + false;` in the nested-if case, so the test gets no error where it expects the NoMethodError and fails its err==nil check. → **caught**
- `evaluator.TestErrorHandling` · `evaluator/evaluator.go`: Evaluating the prefix with a fixed `+` instead of the actual operator changes the `-true` case's error (or removes it), so testExceptionObject rejects the expected "unknown operator: -BOOLEAN" message. → **caught**
- `evaluator.TestErrorHandling` · `object/ruby_object.go`: Swapping the expected/given arguments flips the arity error to "(given 2, expected 1)", which no longer matches the test's expected "(given 1, expected 2)" for `foo 1` against `def foo x, y`. → **caught**
- `evaluator.TestEvalComment` · `evaluator/evaluator.go`: TestEvalComment compares the evaluated integer to 5, but the integer literal now evaluates to 6. → **caught**
- `evaluator.TestEvalComment` · `evaluator/evaluator.go`: The expression statement no longer evaluates its expression, so testIntegerObject receives NIL instead of Integer 5. → **caught**
- `evaluator.TestEvalComment` · `evaluator/evaluator.go`: Eval now returns an error for every program, so checkError fails where the test expects a nil error. → **caught**
- `evaluator.TestEvalIntegerExpression` · `evaluator/evaluator.go`: The test expects the literal 5 to evaluate to 5, but this off-by-one returns 6 and fails testIntegerObject's value comparison. → **caught**
- `evaluator.TestEvalIntegerExpression` · `ast/ast.go`: This makes IsControlExpression true for arithmetic operators, so Eval returns the right operand instead of the computed result, e.g. 5 + 5 yields 5 instead of 10. → **caught**
- `evaluator.TestEvalIntegerExpression` · `evaluator/evaluator.go`: Skipping the prefix operator makes -5 evaluate to 5, which the test's expected -5 comparison catches. → **caught**
- `evaluator.TestFunctionApplication` · `object/ruby_object.go`: checkError should catch the WrongNumberOfArgumentsError this off-by-one raises for every call whose argument count exactly equals the parameter count, including zero-arg foo. → **caught**
- `evaluator.TestFunctionApplication` · `evaluator/evaluator.go`: checkError should catch the NoMethodError from identity(5), double(5), add(...) and foo, since the method is registered under a different name than the one used at the call site. → **caught**
- `evaluator.TestFunctionApplication` · `object/ruby_object.go`: checkError should catch the undefined-local-variable error for x/y inside the function bodies because parameters are never bound into the call environment. → **caught**
- `evaluator.TestHashIndexExpressions` · `evaluator/evaluator.go`: The test's {'foo' => 1, 'bar' => 2, 'qux' => 3}['foo'] lookup expects 1, but with key and value swapped the String key is never stored, so the index lookup returns nil. → **caught**
- `evaluator.TestHashIndexExpressions` · `evaluator/evaluator.go`: Every hash index is evaluated from the hash itself instead of the key expression, so cases like {'foo' => 1}['foo'] return nil and fail testIntegerObject against the expected 1. → **caught**
- `evaluator.TestHashIndexExpressions` · `evaluator/evaluator.go`: Hash indexing now always returns nil with no error, so the first case expecting 1 passes checkError but fails testIntegerObject on a nil evaluated value. → **caught**
- `evaluator.TestMultiAssignment` · `evaluator/evaluator.go`: The "value side one less"/"value side two less" cases expect the missing right-hand values to be object.NIL, but the padding now inserts TRUE, so the compared array differs. → **caught**
- `evaluator.TestMultiAssignment` · `evaluator/evaluator.go`: The "lhs with array index and instance var" test reads x[0] from a one-element array, where maxPositive is exactly 0; the changed condition returns NIL instead of the element (1). → **caught**
- `evaluator.TestMultiAssignment` · `evaluator/evaluator.go`: The "lhs with global and const" test expects $x to evaluate to 1, but the Global case now always returns NIL, so [$x, Y] becomes [NIL, 2]. → **not kept: does not build**
- `evaluator.TestScopedIdentifierExpression` · `evaluator/evaluator.go`: The test's Inspect comparison fails because every scoped identifier now evaluates to object.NIL instead of the resolved inner value. → **not kept: does not build**
- `evaluator.TestScopedIdentifierExpression` · `evaluator/evaluator.go`: checkError fails because valid module/class scopes now take the error path and return an undefined-local-variable error instead of the inner value. → **caught**
- `evaluator.TestScopedIdentifierExpression` · `evaluator/evaluator.go`: The expectedInspect comparison fails for module results because the module's name (and Inspect) becomes e.g. 'Bx' while the constant key remains 'B'. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -149,3 +149,15 @@
 - **Go `%p` of a pointer in an expected string**: Java has no addresses. Where the Go test formats the *same* object it inspects (`#<Module:%p>`), expected text is `"0x" + Long.toHexString(System.identityHashCode(obj))` (helpers `module_pointer`/`kernel_pointer`), so the implementation must format identity the same way; where the object is created inside the code under test (`TestClassInstanceInspect`), match with the regex `0x[0-9a-fA-F]+`.
 - **Fixture files** that Go tests read from `./fixtures` (`kernelRequire`) are (re)created by the test under the working directory (`kernel_fixtures()`) with the original contents before the call.
 - **Static-init failures:** after the first test hits the failing `ObjectPackage` static initialiser, later tests show `NoClassDefFoundError`; this comes from the skeleton, not the tests.
+
+### Added by package `evaluator` (tests)
+
+- **One class** `src/test/java/evaluator/EvaluatorTest.java` (`class EvaluatorTest`); test methods keep the Go names (`TestKeyword__File__`), helpers carry `// go: evaluator.<helper>`.
+- **`testEval(input, context...)`** (`(RubyObject, error)`) → `record Evaluated(obj, err)`; it catches **only** `RuntimeException` (a parse failure becomes `ObjectPackage.newSyntaxError(e)` like Go), never `Error`/TODO stubs. `checkError(Throwable)` fails when `err != null`. Direct calls of `(T, error)` functions (`ParseFile`, `Eval` in `TestKeyword__File__`) are not wrapped: a thrown error fails the test.
+- **`errors.Cause(err)`** → helper `errorsCause`: follows `stackError.cause()` / `getCause()` to the innermost (null stays null). `.(object.RubyObject)` on it → `assertInstanceOf(RubyObject.class, …)`.
+- **Table loops without `t.Run`** → one `@Test` with a local `record Case` and a `for` loop; **with `t.Run`** → `@TestFactory` (`Stream<DynamicTest>`, or `Stream<DynamicNode>` with `dynamicContainer` when `t.Run` nests). A `t.Run` whose body loops is one dynamic test with the loop inside. Tables built inside a dynamic test body may call project code directly; tables of a `@TestFactory` whose cases are named by `t.Run` use `Supplier`s for project-code values.
+- **`interface{}` expected values** (`testObject`): `Integer`/`Long` (Go `int`/`int64`), `String` (":" prefix = symbol), `Boolean`, `Map<String,String>`, `List<String>`, `null` (always true). `tt.expected.(int)` → `instanceof Integer`, else nil check.
+- **Helpers returning `bool`** (`testIntegerObject`, …): assert/fail immediately and return `true`; Go `t.Errorf` + `return false` is not needed since the test already ended.
+- **Pointer comparison** (`evaluated != tt.output`, `obj != object.NIL`) → `!=` on the objects; `reflect.DeepEqual` → local `deepEqual` (same semantics as in `ObjectTest`); methods maps → `Map<String,String>` built from `Function.string()`.
+- **Go `env.Get(k)` ignored ok** (`self, _ := env.Get("self")`) → `.orElse(null)` (Go would panic on nil use); checked ok → `assertTrue(opt.isPresent())`. `mustGet(obj, ok)` → `mustGet(Optional)` throwing `IllegalStateException`.
+- **Go raw strings** keep tabs/newlines exactly as explicit `\t`/`\n` escapes in ordinary Java strings.

```

## interpreter, 2026-12-04T16:57:07+00:00

- **Status:** done; 8 tests; seed 472127
- **Mutation:** 6 of 6 kept breaks caught (2 sampled tests)
- **Cost:** $0.35 (forward $0.31, back $0.02, mutator $0.02)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `interpreter.TestInterpretClasses` | passed | – | verified |
| `interpreter.TestInterpretModules` | passed | 3/3 | verified |
| `interpreter.TestInterpreterInterpret` | passed | – | verified |
| `interpreter.TestKernelTap` | passed | 3/3 | verified |
| `interpreter.TestLoadPath` | passed | – | verified |
| `interpreter.TestMainMethodCalls` | passed | – | verified |
| `interpreter.TestMethodBlockLeakage` | passed | – | verified |
| `interpreter.TestModuleInEnv` | passed | – | verified |

### Forward translator summary

I translated all eight `interpreter` tests into `src/test/java/interpreter/InterpreterTest.java`, and each one fails with "TODO: interpreter.New". I ran the build's test command once and checked that for the first dozen interpreter failures in the output. I didn't see a passing interpreter test or a failure from another cause. The rest of the output was cut off by `head`, so a few cases weren't inspected.

Each test has its `// go: interpreter.<Name>` marker above it. Tests with sub-cases or table cases (`TestMainMethodCalls`, `TestLoadPath`, and so on) are `@TestFactory` methods with one dynamic test per case, in the original order and with the original names. `TestModuleInEnv` and `TestKernelTap` are plain `@Test` methods.

- **Errors:** a case that expects no error fails if `interpret` throws. A case that expects an error calls `interpret` through a helper that catches only `RuntimeException`, so the "TODO" stub errors still fail the test.
- **Error equality:** the `NoBlockGiven` and `NoSuchFile` checks compare the innermost cause against the expected error field by field. The uninitialized-constant check compares error text, as the Go test does.
- **`TestLoadPath`:** each case makes and deletes its own temp dir, because Java dynamic tests run after the factory method returns. The original shared one dir across the three cases.

I added a section "Added by package `interpreter` (tests)" to `translated/CONVENTIONS.md`. It covers the single test class, how `Interpret` results and `errors.Cause` are handled, the class and module checks, per-case temp dirs, and raw-string inputs. I wrote only that test file and that CONVENTIONS section.

### Target tests: first stub each test reaches

- `ast.AstTest.TestString` → `ast.Program.String`
- `ast.AstTest.Test_Contains()[1]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[2]` → `ast.Contains`
- `ast.AstTest.Test_Contains()[3]` → `ast.Contains`
- `ast.AstTest.Test_Equal()[1]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[2]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[3]` → `token.init`
- `ast.AstTest.Test_Equal()[4]` → `token.init`
- `ast.AstTest.Test_Equal()[5]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[6]` → `ast.Equal`
- `ast.AstTest.Test_Equal()[7]` → `token.init`
- `ast.AstTest.Test_Equal()[8]` → `token.init`
- `ast.AstTest.Test_Equal()[9]` → `token.init`
- `ast.AstTest.Test_Parent()[1]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[2]` → `ast.Parent`
- `ast.AstTest.Test_Parent()[3]` → `ast.Parent`
- `ast.AstTest.Test_Path()[1]` → `ast.Path`
- `ast.AstTest.Test_Path()[2]` → `ast.Path`
- `ast.AstTest.Test_treeToList` → `ast.treeToLinkedList`
- `evaluator.EvaluatorTest.TestArrayIndexExpressions` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestArrayLiterals` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestAssignment()[6]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestBangOperator` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestClassObject` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestConditionalExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestErrorHandling` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestEvalBooleanExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestEvalComment` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestEvalIntegerExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[6]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[7]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[8]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestExceptionHandlingBlock()[9]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionApplication` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestFunctionObject()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[1][4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalAssignmentExpression()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestGlobalLiteral` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestHashIndexExpressions` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestHashLiteral` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestInstanceVariable` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestKeyword__File__` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMethodCalls` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestModuleObject()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestModuleObject()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestModuleObject()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[1]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[2]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[3]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[4]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestMultiAssignment()[5]` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestNilExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestReturnStatements` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestScopedIdentifierExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestSelfExpression` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestStringConcatenation` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestStringLiteral` → `object.arrayMethods`
- `evaluator.EvaluatorTest.TestSymbolLiteral` → `object.arrayMethods`
- `interpreter.InterpreterTest.TestInterpretClasses()[1]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretClasses()[2]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretClasses()[3]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretClasses()[4]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretClasses()[5]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretModules()[1]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretModules()[2]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretModules()[3]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretModules()[4]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpretModules()[5]` → `interpreter.New`
- `interpreter.InterpreterTest.TestInterpreterInterpret()[1]` → `interpreter.New`
- `interpreter.InterpreterTest.TestKernelTap` → `interpreter.New`
- `interpreter.InterpreterTest.TestLoadPath()[1]` → `interpreter.New`
- `interpreter.InterpreterTest.TestLoadPath()[2]` → `interpreter.New`
- `interpreter.InterpreterTest.TestLoadPath()[3]` → `interpreter.New`
- `interpreter.InterpreterTest.TestMainMethodCalls()[1]` → `interpreter.New`
- `interpreter.InterpreterTest.TestMainMethodCalls()[2]` → `interpreter.New`
- `interpreter.InterpreterTest.TestMainMethodCalls()[3]` → `interpreter.New`
- `interpreter.InterpreterTest.TestMethodBlockLeakage()[1]` → `interpreter.New`
- `interpreter.InterpreterTest.TestMethodBlockLeakage()[2]` → `interpreter.New`
- `interpreter.InterpreterTest.TestModuleInEnv` → `interpreter.New`
- `lexer.LexerTest.TestLexerNextToken` → `lexer.New`
- `object.ObjectTest.TestAddMethod()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestAddMethod()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayPush()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayPush()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayUnshift()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestArrayUnshift()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestBasicObjectInitialize` → `object.arrayMethods`
- `object.ObjectTest.TestBasicObjectMethodMissing` → `object.arrayMethods`
- `object.ObjectTest.TestBooleanEq` → `object.arrayMethods`
- `object.ObjectTest.TestBooleanNeq` → `object.arrayMethods`
- `object.ObjectTest.TestBoolean_hashKey` → `object.Boolean.hashKey`
- `object.ObjectTest.TestClassClass` → `object.class.Class`
- `object.ObjectTest.TestClassInitialize` → `object.arrayMethods`
- `object.ObjectTest.TestClassInspect` → `object.class.Inspect`
- `object.ObjectTest.TestClassInstanceInspect` → `object.classInstance.Inspect`
- `object.ObjectTest.TestClassMethods` → `object.arrayMethods`
- `object.ObjectTest.TestClassNew` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperClass` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestClassSuperclass()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestClassType` → `object.class.Type`
- `object.ObjectTest.TestClass_hashKey` → `object.class.hashKey`
- `object.ObjectTest.TestEnvStat()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvStat()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentGet()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSet` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestEnvironmentSetGlobal()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionClassException()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionClassException()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionException()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionInitialize()[2][2]` → `object.arrayMethods`
- `object.ObjectTest.TestExceptionToS` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestExtractBlockFromArgs()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestFileDirname` → `object.arrayMethods`
- `object.ObjectTest.TestFileExpandPath()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestFileExpandPath()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestFunctionCall` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[10]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[11]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[12]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[7]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[8]` → `object.arrayMethods`
- `object.ObjectTest.TestGetMethods()[9]` → `object.arrayMethods`
- `object.ObjectTest.TestHashGet()[1]` → `object.String.hashKey`
- `object.ObjectTest.TestHashGet()[2]` → `object.Hash.Get`
- `object.ObjectTest.TestHashGet()[3]` → `object.Hash.Get`
- `object.ObjectTest.TestHashMap()[1]` → `object.String.hashKey`
- `object.ObjectTest.TestHashMap()[2]` → `object.Hash.Map`
- `object.ObjectTest.TestHashSet()[1]` → `object.Hash.Set`
- `object.ObjectTest.TestHashSet()[2]` → `object.Hash.Set`
- `object.ObjectTest.TestIntegerAdd` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerDiv` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerEq` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerGt` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerGte` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerLt` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerLte` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerModulo` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerMul` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerNeq` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerSpaceship` → `object.arrayMethods`
- `object.ObjectTest.TestIntegerSub` → `object.arrayMethods`
- `object.ObjectTest.TestInteger_hashKey` → `object.Integer.hashKey`
- `object.ObjectTest.TestKernelBlockGiven()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelBlockGiven()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelClass()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelExtend` → `object.arrayMethods`
- `object.ObjectTest.TestKernelIsNil` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRaise()[2][2][3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[10]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[7]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[8]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelRequire()[9]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelTap()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelToS()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestKernelToS()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAncestors()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[5]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleAppendFeatures()[6]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInclude()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleIncludedModules` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleInstanceMethods()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[3]` → `object.arrayMethods`
- `object.ObjectTest.TestModuleToS()[4]` → `object.arrayMethods`
- `object.ObjectTest.TestModule_hashKey` → `object.Module.hashKey`
- `object.ObjectTest.TestNewClass()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestNewClass()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestNilIsNil` → `object.arrayMethods`
- `object.ObjectTest.TestProcCall()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestProcCall()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestSend()[1]` → `object.arrayMethods`
- `object.ObjectTest.TestSend()[2]` → `object.arrayMethods`
- `object.ObjectTest.TestStringAdd` → `object.arrayMethods`
- `object.ObjectTest.TestString_hashKey` → `object.String.hashKey`
- `object.ObjectTest.TestSymbolToS` → `object.arrayMethods`
- `object.ObjectTest.TestSymbol_hashKey` → `object.Symbol.hashKey`
- `object.ObjectTest.TestWithArity` → `object.arrayMethods`
- `object.ObjectTest.TestWithScopedLocalVariables` → `object.arrayMethods`
- `object.ObjectTest.Test_hash()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_hash()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardClone` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardGet` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardGetAll` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardSet()[3]` → `object.arrayMethods`
- `object.ObjectTest.Test_localVariableGuardUnset` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[1]` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[2]` → `object.arrayMethods`
- `object.ObjectTest.Test_stringify()[3]` → `object.arrayMethods`
- `parser.ParserTest.ExampleParseExpr` → `parser.integerLiteralReplacer`
- `parser.ParserTest.ExampleParseFile` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestAssignmentOperator()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockCapture()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockExpressionParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBlockParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestBooleanExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestCallExpressionParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[1][9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestConditionalExpressionWithAlternative()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestContextCallExpression()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestExceptionHandling` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionLiteralParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestFunctionParameterParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalAssignment` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestGlobalExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIdentifierExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestInstanceVariable` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOF()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestIsEOFInsteadOfNewline()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestKeyword__FILE__()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestNilExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[10]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[11]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[12]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[13]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[14]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[15]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[16]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[17]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[18]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[19]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[20]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[21]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[22]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[23]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[24]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[25]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[26]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[27]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[28]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[29]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[30]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[31]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[32]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[33]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[34]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[8]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestOperatorPrecedenceParsing()[9]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseComment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseHash` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParseMultiAssignment()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingClassExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingIndexExpressions()[2][3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[3]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[4]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[5]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[6]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingInfixExpressions()[7]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestReturnStatements` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSelfExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestStringLiteralExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestSymbolExpression` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestVariableExpression()[2][2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[1]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestWhileExpression()[2]` → `parser.integerLiteralReplacer`
- `parser.ParserTest.TestYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `interpreter.TestInterpretModules` · `object/environment.go`: The "self after module definition" subtest checks that self.Name is "main", so renaming it to "Main" fails that assertion. → **caught**
- `interpreter.TestInterpretModules` · `object/module.go`: The "nested module definitions" subtest expects the nested Bar module to Inspect as "Bar", so returning "Foo" fails that comparison. → **caught**
- `interpreter.TestInterpretModules` · `evaluator/evaluator.go`: The last subtest expects an "uninitialized constant Bar" NameError; inverting the constant check sends Bar through method lookup and produces a different error message. → **caught**
- `interpreter.TestKernelTap` · `evaluator/evaluator.go`: The block pushes `false` instead of `true`, so the result array differs from the expected `[TRUE]`. → **caught**
- `interpreter.TestKernelTap` · `evaluator/evaluator.go`: The block is not passed to `tap`, so `true` is never pushed onto `x`, causing either an error or a result different from `[TRUE]`. → **caught**
- `interpreter.TestKernelTap` · `evaluator/evaluator.go`: `x = []` evaluates to an array containing `nil`, so after `push(true)` the result has an extra element and no longer equals `[TRUE]`. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -161,3 +161,12 @@
 - **Pointer comparison** (`evaluated != tt.output`, `obj != object.NIL`) → `!=` on the objects; `reflect.DeepEqual` → local `deepEqual` (same semantics as in `ObjectTest`); methods maps → `Map<String,String>` built from `Function.string()`.
 - **Go `env.Get(k)` ignored ok** (`self, _ := env.Get("self")`) → `.orElse(null)` (Go would panic on nil use); checked ok → `assertTrue(opt.isPresent())`. `mustGet(obj, ok)` → `mustGet(Optional)` throwing `IllegalStateException`.
 - **Go raw strings** keep tabs/newlines exactly as explicit `\t`/`\n` escapes in ordinary Java strings.
+
+### Added by package `interpreter` (tests)
+
+- **One class** `src/test/java/interpreter/InterpreterTest.java` (`class InterpreterTest`) for all Go test files (internal and external `interpreter_test`); test methods keep Go names, with `// go: interpreter.<Name>` above.
+- **`Interpret` results:** `record Result(RubyObject result, RuntimeException err)` via `call(Supplier)` (catches only `RuntimeException`, never `Error`/TODO). `interpretOk(input)` = New + Interpret that fails on an error (Go "Expected no error"). Go `panic(err)` → call directly. `Interpret("", input)` passes the Go string as `String`.
+- **`errors.Cause(err)`** → `errorsCause` (follows `getCause()` to the innermost); `Cause(err).Error()` → `errorString` (`NameError.error()`, else `getMessage()`); `reflect.DeepEqual(expectedErr, Cause(err))` → `assertDeepEqual` (copy of the `object` tests' `deepEqual`; a null `err` fails).
+- **Class/module checks:** `evaluated.(*object.Module)` → `assertInstanceOf(Module_.class, …)`; `object.RubyClassObject` → `assertInstanceOf(RubyClassObject.class, …)`; `.Methods().Get("x")` ok → `assertTrue(….get("x").isPresent())`.
+- **Temp files:** a Go test that creates a temp dir once for all `t.Run`s creates and removes its own temp dir inside each dynamic test (dynamic tests run after the factory returns).
+- **Go raw strings** are `String.join("\n", …)` with explicit `\t` (exact whitespace preserved).

```
