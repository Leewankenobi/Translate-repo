# Tests report

One section per job, newest last. Written by `agent/run.py`.

## ast, 2026-12-05T23:56:44+00:00

- **Status:** done; 6 tests; seed 105180
- **Mutation:** 6 of 6 kept breaks caught (2 sampled tests)
- **Cost:** $0.22 (forward $0.18, back $0.03, mutator $0.01)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `ast.TestString` | passed | – | verified |
| `ast.Test_Contains` | passed | – | verified |
| `ast.Test_Equal` | passed | 3/3 | verified |
| `ast.Test_Parent` | passed | – | verified |
| `ast.Test_Path` | passed | 3/3 | verified |
| `ast.Test_treeToList` | passed | – | verified |

### Forward translator summary

I wrote the six translated tests in `src/test/java/goruby/ast/AstTest.java` and added a "Tests" section to `translated/CONVENTIONS.md`. I ran `./mvnw -B test`. All 6 tests fail with a `TODO:` stub error, and none pass.

`testEqual` fails during case setup instead of inside `Asts.equal`. Its cases call `Tokens.newToken`, and the `Tokens` class's static initialiser throws `TODO: token.tokens`. So the failure is still a stub error, but `Asts.equal` is never reached. It will reach `Asts.equal` once that `Tokens` stub works.

- **Coverage:** `AstTest.java` has `testString`, `testEqual`, `testParent`, `testPath`, `testTreeToList` and `testContains`. Each has its `// go: ast.<id>` marker above it, and every case and expected value from the Go originals is kept.
- **Table and sub-cases:** The `Test_Equal` table runs as a JUnit `@ParameterizedTest` with all 9 cases in their original order. The `t.Run` sub-cases of `Test_Parent`, `Test_Path` and `Test_Contains` are sequential `{ // name ... }` blocks inside one method each.
- **Go `reflect.DeepEqual`:** The node classes have no `equals`, so I added a reflective `deepEqual` helper to the test file. It compares fields recursively and lists element by element, treats null as Go's nil, and never calls `equals`. `Test_Parent`, `Test_Path` and `Test_treeToList` use it for the expected-versus-actual checks.
- **Go `(T, bool)` results:** `Parent` and `Path` return an `Optional`, so Go's `!ok` becomes `assertFalse(isPresent())`.

The new "Tests" section in `CONVENTIONS.md` covers:
- test class naming and layout;
- the marker position;
- parameterized tables;
- sub-case blocks;
- the `deepEqual` rule;
- the `Optional` rule;
- the struct-building helpers.

### Target tests: first stub each test reaches

- `goruby.ast.AstTest.testContains` → `ast.Contains`
- `goruby.ast.AstTest.testEqual(String, Node, Node, boolean)` → `token.tokens`
- `goruby.ast.AstTest.testParent` → `ast.Parent`
- `goruby.ast.AstTest.testPath` → `ast.Path`
- `goruby.ast.AstTest.testString` → `ast.Program.String`
- `goruby.ast.AstTest.testTreeToList` → `ast.treeToLinkedList`

### Breaks

- `ast.Test_Equal` · `ast/equal.go`: The "literal value with different tokens equal" case expects true, but with the inverted check Equal returns false whenever the two node types match. → **caught**
- `ast.Test_Equal` · `ast/walk.go`: The "same ast nodes with same stringification but different content do not equal" case expects false, but without walking the statements both blocks stringify identically and Equal returns true. → **caught**
- `ast.Test_Equal` · `ast/equal.go`: The "complex ast value not equal" case expects false, but compareTrees now yields true as soon as it finds a mismatching node. → **caught**
- `ast.Test_Path` · `ast/walk.go`: The "child found" subtest's reflect.DeepEqual fails because inverting the filter drops root and statement 2 while including statement 1, so the path is not [root, root.Statements[1], child]. → **caught**
- `ast.Test_Path` · `ast/walk.go`: The "child found" subtest checks `!ok` and fails because Path now reports false even though the child is present in root. → **caught**
- `ast.Test_Path` · `ast/walk.go`: The "child found" subtest's reflect.DeepEqual fails because walking from child instead of root can only yield the path [child], not the full root-to-child chain. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -78,3 +78,12 @@
 - `cmd/<name>` (a second `package main`) -> Java package `goruby.cmd.<name>` (avoids clashing with `goruby.main.Mains`), utility class `<Name>s` (`cmd/girb` -> `Girbs`); `main` is `public static void main(String[] args) throws java.io.IOException` as above. Unexported package vars of basic types -> package-private non-final `static` with the zero value.
 - Third-party library used (`readline`) -> stub package `goruby.<lib>` with only the classes/members the translated code needs (bodies throw `TODO: <lib>.<Name>`, no `go:` markers). Go funcs of the lib become static methods on its main class (`readline.NewEx` -> `Instance.newEx`); its sentinel error values become nested exception classes (`ErrInterrupt` -> `Instance.InterruptException`).
 - Struct embedding a third-party pointer type and used as an interface/`io.Writer`: field named after the type (`instance`), class `extends java.io.Writer` for `io.Writer` and delegates promoted methods in one line; method values (`rm.enter`) used as callbacks -> `Runnable`.
+
+## Tests
+
+- Test class per Go package: `src/test/java/goruby/<pkg>/<Pkg>Test.java` in the same Java package (so package-private members are reachable). JUnit 5, `@Test` methods named `test<GoNameWithoutTestPrefix>` (`Test_treeToList` -> `testTreeToList`). Marker `// go: <pkg>.<GoTestName>` directly above the first annotation of the method.
+- Table of cases -> `@ParameterizedTest(name = "{0}")` + `@MethodSource` with `Arguments.of(desc, ...)`, every case kept in order. `t.Run` sub-cases -> sequential `{ // name ... }` blocks in the one test method, every one kept.
+- `t.Parallel()`/`t.Logf` are dropped; failure messages go into the assert message.
+- Go `(T, bool)` results are `Optional`: `!ok` -> `assertFalse(isPresent())`.
+- `reflect.DeepEqual` on AST nodes/lists -> the test class's reflective `deepEqual` helper (fields recursively, lists elementwise, null == nil, never `equals`, since node classes have identity equality). Pointer identity checks stay `==` / `assertSame`.
+- Struct literals are built by small static helpers (`intLit`, `ident`, ...) setting public fields; omitted Go fields keep the zero-value defaults.

```

## lexer, 2026-12-05T23:59:30+00:00

- **Status:** done; 1 tests; seed 105180
- **Mutation:** 3 of 3 kept breaks caught (1 sampled tests)
- **Cost:** $0.12 (forward $0.10, back $0.01, mutator $0.01)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `lexer.TestLexerNextToken` | passed | 3/3 | verified |

### Forward translator summary

I translated `TestLexerNextToken` into `src/test/java/goruby/lexer/LexerTest.java`. It compiles and fails on the `TODO: lexer.New` stub, as it should.

- **Marker and input:** The marker `// go: lexer.TestLexerNextToken` sits above the test. The input is the same raw Go source, written as escaped Java string concatenation. The literal `\n` in the `?\n` line keeps its backslash, and tabs are kept.
- **Cases:** All 249 expected `(type, literal)` pairs are in the same order. At each position the test checks that `hasNext()` is true, then compares the token type and the literal exactly.
- **Failure behavior:** Go's `t.Fail` carries on after a mismatch, but the first failing assert in Java stops the test. I noted this as an accepted difference.
- **Stub failure:** The `lexer.New` stub fails before any token is read, so none of the checks have run yet.
- **Other tests:** The `AstTest` tests also fail on their own stubs, so the full `./mvnw -B test` run reports errors.
- **CONVENTIONS.md:** I added one rule to its "Tests" section for long token-stream tables. They become an `Object[][]` checked in order in a single test method. Raw-string inputs are written as escaped concatenations, not text blocks.

### Target tests: first stub each test reaches

- `goruby.ast.AstTest.testContains` → `ast.Contains`
- `goruby.ast.AstTest.testEqual(String, Node, Node, boolean)` → `token.tokens`
- `goruby.ast.AstTest.testParent` → `ast.Parent`
- `goruby.ast.AstTest.testPath` → `ast.Path`
- `goruby.ast.AstTest.testString` → `ast.Program.String`
- `goruby.ast.AstTest.testTreeToList` → `ast.treeToLinkedList`
- `goruby.lexer.LexerTest.testLexerNextToken` → `lexer.New`

### Breaks

- `lexer.TestLexerNextToken` · `lexer/lexer.go`: The test expects the INT literal 5_0 at fifty = 5_0; this change makes the lexer emit INT 5 followed by IDENT _0, so the type/literal comparison fails. → **caught**
- `lexer.TestLexerNextToken` · `lexer/lexer.go`: The test expects the comment STRING literal " just comment"; without the backup the emitted literal includes the trailing newline, so the literal comparison fails. → **caught**
- `lexer.TestLexerNextToken` · `lexer/lexer.go`: The test expects token.LSHIFT for 10 << 9; emitting token.LT instead makes the token type comparison fail. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -87,3 +87,4 @@
 - Go `(T, bool)` results are `Optional`: `!ok` -> `assertFalse(isPresent())`.
 - `reflect.DeepEqual` on AST nodes/lists -> the test class's reflective `deepEqual` helper (fields recursively, lists elementwise, null == nil, never `equals`, since node classes have identity equality). Pointer identity checks stay `==` / `assertSame`.
 - Struct literals are built by small static helpers (`intLit`, `ident`, ...) setting public fields; omitted Go fields keep the zero-value defaults.
+- Long token-stream tests: a Go table of `{type, literal}` structs -> `Object[][]` checked in order in one test method; type and literal are compared separately with `assertEquals` (exact, string equality), both checked at every position (Go `t.Fail` continues; the first Java failure stops, accepted). `if !HasNext() { FailNow }` -> `assertTrue(hasNext())`. Go raw-string inputs are written as escaped Java string concatenations (a literal backslash stays `\\\\`), never text blocks.

```

## parser, 2026-12-06T00:16:02+00:00

- **Status:** done; 44 tests; seed 105180
- **Mutation:** 32 of 32 kept breaks caught (11 sampled tests)
- **Cost:** $1.60 (forward $1.47, back $0.07, mutator $0.06)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `parser.ExampleParseExpr` | passed | 2/2 | verified |
| `parser.ExampleParseFile` | passed | 3/3 | verified |
| `parser.TestAssignment` | passed | – | verified |
| `parser.TestAssignmentOperator` | passed | – | verified |
| `parser.TestBlockCapture` | passed | 3/3 | verified |
| `parser.TestBlockExpression` | passed | – | verified |
| `parser.TestBlockExpressionParsing` | passed | – | verified |
| `parser.TestBlockParameterParsing` | passed | – | verified |
| `parser.TestBooleanExpression` | passed | 3/3 | verified |
| `parser.TestCallExpressionParameterParsing` | passed | – | verified |
| `parser.TestCallExpressionParsing` | passed | – | verified |
| `parser.TestConditionalExpression` | passed | – | verified |
| `parser.TestConditionalExpressionWithAlternative` | passed | – | verified |
| `parser.TestContextCallExpression` | passed | – | verified |
| `parser.TestExceptionHandling` | passed | – | verified |
| `parser.TestFunctionLiteralParsing` | passed | – | verified |
| `parser.TestFunctionParameterParsing` | passed | – | verified |
| `parser.TestGlobalAssignment` | passed | – | verified |
| `parser.TestGlobalExpression` | passed | – | verified |
| `parser.TestIdentifierExpression` | passed | 3/3 | verified |
| `parser.TestInstanceVariable` | passed | 3/3 | verified |
| `parser.TestIntegerLiteralExpression` | passed | – | verified |
| `parser.TestIsEOF` | passed | – | verified |
| `parser.TestIsEOFInsteadOfNewline` | passed | – | verified |
| `parser.TestKeyword__FILE__` | passed | 3/3 | verified |
| `parser.TestNilExpression` | passed | – | verified |
| `parser.TestOperatorPrecedenceParsing` | passed | 3/3 | verified |
| `parser.TestParseComment` | passed | – | verified |
| `parser.TestParseHash` | passed | – | verified |
| `parser.TestParseMultiAssignment` | passed | – | verified |
| `parser.TestParsingArrayLiterals` | passed | – | verified |
| `parser.TestParsingClassExpressions` | passed | – | verified |
| `parser.TestParsingIndexExpressions` | passed | – | verified |
| `parser.TestParsingInfixExpressions` | passed | – | verified |
| `parser.TestParsingModuleExpressions` | passed | – | verified |
| `parser.TestParsingPrefixExpressions` | passed | – | verified |
| `parser.TestReturnStatements` | passed | 3/3 | verified |
| `parser.TestScopedIdentifierExpression` | passed | – | verified |
| `parser.TestSelfExpression` | passed | – | verified |
| `parser.TestStringLiteralExpression` | passed | – | verified |
| `parser.TestSymbolExpression` | passed | – | verified |
| `parser.TestVariableExpression` | passed | 3/3 | verified |
| `parser.TestWhileExpression` | passed | 3/3 | verified |
| `parser.TestYieldExpression` | passed | – | verified |

### Forward translator summary

I translated all 44 parser tests into one file, `src/test/java/goruby/parser/ParserTest.java`, and every one reaches a stub and fails with a "TODO:" error. The full `./mvnw -B test` run shows 134 errors and no passes. That total includes the existing AST and lexer tests, and 127 of the 134 are in `ParserTest`.

I also checked that:
- Each of the 44 test ids is marked exactly once.
- All the Go raw-string inputs appear in the Java file with their tabs and newlines unchanged.

It compiles with no changes to the skeleton.

One thing you may trip over: `Parsers` throws a TODO in its static initialiser (`integerLiteralReplacer`). The first test to touch it will fail with an `ExceptionInInitializerError`, and later ones may show `NoClassDefFoundError`. The TODO is in the cause chain, but the message text on the later ones may not mention it. That comes from the skeleton, so I left it alone.

**Faithfulness decisions**
- **Log-only checks:** several Go checks only call `t.Logf` and never fail, and I kept them as non-failing. These are the call method, args, context and consequence checks in `TestConditionalExpression`'s "with method call expression", and the `testArrayLiteral`/`testHashLiteral` mismatch paths. Asserting them would make the Java stricter than Go; for example the `"x = Object x"` expectations wouldn't match the real output.
- **Table tests:** pure per-case `t.Run` tables became `@ParameterizedTest`. Tests that mix a table with other sub-cases became one `@Test` method so each Go test id keeps a single marked method.
- **The `__FILE__` assignment test:** it checks the first error's exact text, `1:9: Can't assign to __FILE__`.
- **Dynamic-constant errors:** the test requires a plain `IllegalStateException` with that message and no cause, because Go compared the exact error value.
- **`TestMain`:** the parse mode comes from `-Dparser.mode`, read lazily on first use. Reading it in a `@BeforeAll` would have made one class-level failure instead of per-test failures.

**Added to the "Tests" section of `translated/CONVENTIONS.md`**
- **Parse helpers:** catch only `Errors` and return a `Parsed<T>` record.
- **Go `t`-taking helpers:** translate to static methods, with the `Fail`/`Logf` distinction kept.
- **Sub-cases:** `t.Run` becomes `sub(name, () -> …)`, so a `return` leaves only that sub-case.
- **When to parameterize:** the rule for choosing `@ParameterizedTest` versus a loop in one method.
- **Type checks:** exact `getClass()` comparison and `assertInstanceOf`.
- **Examples:** `example…` tests with captured and trimmed output.
- **Go errors:** `fmt.Errorf`, `errors.Wrap` and `errors.Cause` mapping.
- **Mode flag:** the `-D` system property for the mode flag.
- **Test inputs:** exact whitespace in raw-string inputs.
- **AST comparison:** `Asts.equal` with null allowed.

### Target tests: first stub each test reaches

- `goruby.ast.AstTest.testContains` → `ast.Contains`
- `goruby.ast.AstTest.testEqual(String, Node, Node, boolean)` → `token.tokens`
- `goruby.ast.AstTest.testParent` → `ast.Parent`
- `goruby.ast.AstTest.testPath` → `ast.Path`
- `goruby.ast.AstTest.testString` → `ast.Program.String`
- `goruby.ast.AstTest.testTreeToList` → `ast.treeToLinkedList`
- `goruby.lexer.LexerTest.testLexerNextToken` → `lexer.New`
- `goruby.parser.ParserTest.exampleParseExpr` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.exampleParseFile` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignmentOperator(String, String, Class, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBooleanExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpressionWithAlternative` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testContextCallExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testExceptionHandling` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionLiteralParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalAssignment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testInstanceVariable` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOF` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOFInsteadOfNewline` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testKeyword__FILE__` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testNilExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[15]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[16]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[17]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[18]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[19]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[20]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[21]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[22]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[23]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[24]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[25]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[26]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[27]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[28]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[29]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[30]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[31]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[32]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[33]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[34]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseComment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseHash` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingClassExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingIndexExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingInfixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testReturnStatements` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSelfExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testStringLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSymbolExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testVariableExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `parser.ExampleParseExpr` · `parser/parser.go`: Without the DEF prefix returning a function literal, ParseExpr either reports an error or yields a non-*ast.FunctionLiteral expression, so the test's expected output line fails. → **caught**
- `parser.ExampleParseExpr` · `parser/parser.go`: Inverting the loop condition parses no statements, so ParseExprFrom returns the 'no expressions to parse' error and the test prints an error instead of *ast.FunctionLiteral. → **caught**
- `parser.ExampleParseExpr` · `parser/interface.go`: ParseExpr then returns a nil expression with no error, so the test's %T prints <nil> rather than *ast.FunctionLiteral. → **not kept: does not build**
- `parser.ExampleParseFile` · `parser/parser.go`: Inverting the loop condition means the body never runs, so the program has no statements and the expected *ast.Assignment and *ast.ModuleExpression lines are never printed. → **caught**
- `parser.ExampleParseFile` · `parser/parser.go`: With no prefix parse function registered for token.MODULE, the module statement fails to parse, so the test gets an error or a wrong/nil expression instead of the expected *ast.ModuleExpression. → **caught**
- `parser.ExampleParseFile` · `parser/parser.go`: Returning the left-hand identifier makes the first statement an *ast.Identifier rather than the *ast.Assignment the test expects to print. → **caught**
- `parser.TestBlockCapture` · `parser/parser.go`: The first two cases expect a non-nil CapturedBlock, but inverting the condition skips parseBlockCapture so the AST equality check fails (an unexpected-token error is produced instead). → **caught**
- `parser.TestBlockCapture` · `parser/parser.go`: The 'as last arguments' case expects Parameters x and y, but returning nil from the comma-loop capture branch drops them, so ast.Equal against the expected FunctionLiteral fails. → **caught**
- `parser.TestBlockCapture` · `parser/parser.go`: The 'not last arguments' case expects an unexpectedTokenError listing both NEWLINE and SEMICOLON, but the narrowed call records only NEWLINE, so compareFirstParserError fails on expectedTokens. → **caught**
- `parser.TestBooleanExpression` · `parser/parser.go`: For the input "true;" the parser now produces false, so the test's boolean.Value comparison fails. → **caught**
- `parser.TestBooleanExpression` · `parser/parser.go`: For the input "false;" the expression becomes an *ast.Identifier, so the test's stmt.Expression.(*ast.Boolean) type assertion fails. → **caught**
- `parser.TestBooleanExpression` · `parser/parser.go`: The parse loop never runs, so program.Statements stays empty and the test's len(program.Statements) != 1 check fails. → **caught**
- `parser.TestIdentifierExpression` · `parser/parser.go`: The test compares ident.Value against "foobar"/"Foobar", so appending "x" makes that assertion fail. → **caught**
- `parser.TestIdentifierExpression` · `ast/ast.go`: The test checks ident.TokenLiteral() equals "foobar"/"Foobar", so appending "!" makes that assertion fail. → **caught**
- `parser.TestIdentifierExpression` · `parser/parser.go`: The inverted condition drops every parsed statement, so the test's len(program.Statements) != 1 check fails. → **caught**
- `parser.TestInstanceVariable` · `parser/parser.go`: Returning the name identifier instead of the instance variable makes the test's *ast.InstanceVariable type assertion fail. → **caught**
- `parser.TestInstanceVariable` · `parser/parser.go`: The identifier's value becomes the token type name instead of the literal, so testLiteralExpression's check for "foo" fails. → **caught**
- `parser.TestInstanceVariable` · `parser/parser.go`: Inverting the loop condition skips parsing @foo, leaving program.Statements empty and failing the one-statement check. → **caught**
- `parser.TestKeyword__FILE__` · `parser/parser.go`: The test compares file.Filename to "a_filename.rb", so filling it with the token literal "__FILE__" fails that comparison. → **caught**
- `parser.TestKeyword__FILE__` · `parser/parser.go`: The test compares the error text to "1:9: Can't assign to __FILE__", so the changed message fails that equality check. → **caught**
- `parser.TestKeyword__FILE__` · `parser/parser.go`: The test requires len(program.Statements) == 1 for "__FILE__;"; dropping the appended statement leaves the count at 0. → **caught**
- `parser.TestOperatorPrecedenceParsing` · `ast/ast.go`: The multi-statement case `3 + 4; -5 * 5` expects a newline between statements, so joining with a space makes the String comparison fail. → **caught**
- `parser.TestOperatorPrecedenceParsing` · `parser/parser.go`: Cases like `true | true` and `3 > 5 == false` compare boolean literals in the parsed String, so inverting TRUE/FALSE fails the expected-vs-actual check. → **caught**
- `parser.TestOperatorPrecedenceParsing` · `parser/parser.go`: Every test compares a non-empty expected string against `program.String()`, so skipping the statement append leaves the program empty and fails that comparison. → **caught**
- `parser.TestReturnStatements` · `ast/ast.go`: TestReturnStatements compares returnStmt.TokenLiteral() to "return", so it fails when the literal is "returns". → **caught**
- `parser.TestReturnStatements` · `parser/parser.go`: For input "return true;" the test expects the boolean value true, but this parses it as false. → **caught**
- `parser.TestReturnStatements` · `parser/parser.go`: The test expects the statement to be an *ast.ReturnStatement, but the RETURN token now goes through expression parsing and produces an expression statement or an error. → **caught**
- `parser.TestVariableExpression` · `parser/parser.go`: The valid-variable cases compare variable.Right.String() with the expected literal, so the right side becomes the identifier instead of the parsed value. → **caught**
- `parser.TestVariableExpression` · `parser/parser.go`: The single const assignment subtest expects a dynamic constant assignment error, but the inverted check records no error, so errs is nil. → **caught**
- `parser.TestVariableExpression` · `parser/parser.go`: The multiassign const subtest compares the recorded error with fmt.Errorf("dynamic constant assignment"), so the changed message fails the DeepEqual check. → **caught**
- `parser.TestWhileExpression` · `parser/parser.go`: parseLoopExpression returns nil, so the test's stmt.Expression.(*ast.LoopExpression) type assertion fails. → **caught**
- `parser.TestWhileExpression` · `parser/parser.go`: The valid while input has no parser errors, but ParseProgram now returns a non-nil error, so checkParserErrors fails. → **caught**
- `parser.TestWhileExpression` · `parser/parser.go`: WHILE is no longer parsed as a LoopExpression, so the test's type assertion on stmt.Expression fails. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -88,3 +88,13 @@
 - `reflect.DeepEqual` on AST nodes/lists -> the test class's reflective `deepEqual` helper (fields recursively, lists elementwise, null == nil, never `equals`, since node classes have identity equality). Pointer identity checks stay `==` / `assertSame`.
 - Struct literals are built by small static helpers (`intLit`, `ident`, ...) setting public fields; omitted Go fields keep the zero-value defaults.
 - Long token-stream tests: a Go table of `{type, literal}` structs -> `Object[][]` checked in order in one test method; type and literal are compared separately with `assertEquals` (exact, string equality), both checked at every position (Go `t.Fail` continues; the first Java failure stops, accepted). `if !HasNext() { FailNow }` -> `assertTrue(hasNext())`. Go raw-string inputs are written as escaped Java string concatenations (a literal backslash stays `\\\\`), never text blocks.
+- Tests that call a Go parse function returning `(T, error)` where the test inspects the error: the test helper (`parseSource`, `parseExpression`) catches only the declared error type (`Errors`) and returns a small `record Parsed<T>(T value, Errors errors)` (errors `null` = Go nil error). Never catch `UnsupportedOperationException`/TODO or `Throwable`; other exceptions propagate and fail the test.
+- Go test helpers that take `t *testing.T` become `static` methods of the test class without it, same name, same return value (`bool` stays `boolean`). A path that calls `t.Errorf`/`t.Fatalf` -> `fail(..)`/an `assert*` (then `return false` stays for readability); a path that only `t.Logf`s and returns `false` stays a plain `return false` with NO assertion; and callers keep `if !helper(..) { return }`. Never make the Java check stricter or looser than Go's `Fail`/`FailNow`/`Logf` distinction: a Go `t.Logf` without `t.Fail` asserts nothing (compute the value, call the no-op `logOnly(expected, actual)`).
+- `t.Run(name, func)` inside a test method -> `sub("name", () -> { ... })` (helper `sub(String, Sub)` in the test class; `Sub.run() throws Exception`; it prefixes assertion messages with the name). A `return` in the Go closure is a `return` in the lambda (leaves only that sub-case). Nested `t.Run` -> nested `sub`. Empty `t.Run` bodies stay as `sub("name", () -> {})`. A sub-case that starts with `t.Skip` keeps its `sub` with a comment and no body.
+- Table-driven test whose cases are each run with a top-level `t.Run(tt.name, ...)` and nothing else -> `@ParameterizedTest(name = "{0}")` + `@MethodSource` (first argument = the Go case name/desc, or the input when the Go name is the input). A table iterated in a plain loop, or a test mixing a table with other `t.Run` sub-cases -> ONE `@Test` method with a loop (`for` + `sub(name, ..)` when the Go loop has `t.Run`), so that the Go test id keeps exactly one marked method. Tables of anonymous structs become local `record Case(..)` / `String[][]` / `Object[][]`; `interface{}` expectations are `Object` (Go `int` -> `Integer`, `int64` -> `Long`, `[]string` -> `List<String>`, `map[string]string` -> `Map<String,String>`, `nil` -> `null`).
+- Go `reflect.TypeOf(a) != reflect.TypeOf(b)` / `%T` checks -> exact `getClass()` comparison (`assertType(Class, Object, what)`, `assertSame` on classes; `null` for Go nil); a Go type assertion `x.(*T)` -> `assertInstanceOf(T.class, x, msg)` (or `instanceof` pattern in helpers). `%T` printed in an Example -> `"*ast." + getClass().getSimpleName()` (valid while the Java name has no `_` suffix), nil -> `<nil>`.
+- Go `Example*` functions with `// output:` -> `@Test void example<Name>()` named `example...`; stdout is collected into a `StringBuilder` (every `Println`/`Printf` -> `append(..).append('\n')`) and compared with `assertEquals(expectedOutput.trim(), out.toString().trim())` (Go trims both sides). A Go early `fmt.Println(err); return` is not replicated: the exception propagates (the test fails either way).
+- Go plain errors created in tests with `fmt.Errorf`/`errors.New` -> `new IllegalStateException(msg)`; `errors.Wrap(err, msg)` -> `new IllegalStateException(msg, err)`; `errors.Cause(e)` -> test helper `cause(Throwable)` following `getCause()` to the root. A `reflect.DeepEqual` against a plain Go error (type + message) -> `assertSame(IllegalStateException.class, e.getClass())`, `assertEquals(msg, e.getMessage())`, `assertNull(e.getCause())`. Errors compared by `Error()` text -> `getMessage()`.
+- Go `flag`-based `TestMain` options (`-parser.mode`) -> a JVM system property of the same name (`-Dparser.mode=...`) read lazily by a helper (not `@BeforeAll`, so that every test, not the class, reports the failure); the Go var (`parseMode`) is a non-final `static` field.
+- Go raw-string inputs in parser/lexer tests keep their exact whitespace (tabs, indentation, trailing spaces) as escaped single-line Java literals (`\t`, `\n`, `\"`).
+- AST expectations: `ast.Equal` is called as `Asts.equal(a, b)` (null allowed on both sides, like Go nil interfaces); expected nodes are built with small static helpers (`ident`, `param`, `blockCapture`, `exprStmt`) setting public fields.

```

## object, 2026-12-06T00:41:33+00:00

- **Status:** done; 80 tests; seed 105180
- **Mutation:** 6 of 6 kept breaks caught (20 sampled tests)
- **Cost:** $2.22 (forward $2.04, back $0.17, mutator $0.01)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `object.TestAddMethod` | passed | – | verified |
| `object.TestArrayPush` | passed | – | verified |
| `object.TestArrayUnshift` | passed | – | verified |
| `object.TestBasicObjectInitialize` | passed | – | verified |
| `object.TestBasicObjectMethodMissing` | passed | – | verified |
| `object.TestBooleanEq` | passed | – | verified |
| `object.TestBooleanNeq` | passed | – | verified |
| `object.TestBoolean_hashKey` | passed | – | verified |
| `object.TestClassClass` | passed | – | verified |
| `object.TestClassInitialize` | passed | – | verified |
| `object.TestClassInspect` | passed | – | verified |
| `object.TestClassInstanceInspect` | passed | – | verified |
| `object.TestClassMethods` | passed | – | verified |
| `object.TestClassNew` | passed | – | verified |
| `object.TestClassSuperClass` | passed | – | verified |
| `object.TestClassSuperclass` | passed | – | verified |
| `object.TestClassType` | passed | – | verified |
| `object.TestClass_hashKey` | passed | – | verified |
| `object.TestEnvStat` | passed | – | verified |
| `object.TestEnvironmentGet` | passed | – | verified |
| `object.TestEnvironmentSet` | passed | – | verified |
| `object.TestEnvironmentSetGlobal` | passed | – | verified |
| `object.TestExceptionClassException` | passed | – | verified |
| `object.TestExceptionException` | passed | – | verified |
| `object.TestExceptionInitialize` | passed | – | verified |
| `object.TestExceptionToS` | passed | – | verified |
| `object.TestExtractBlockFromArgs` | passed | – | verified |
| `object.TestFileDirname` | passed | – | verified |
| `object.TestFileExpandPath` | passed | – | verified |
| `object.TestFunctionCall` | passed | – | verified |
| `object.TestGetMethods` | passed | – | verified |
| `object.TestHashGet` | passed | – | verified |
| `object.TestHashMap` | passed | – | verified |
| `object.TestHashSet` | passed | – | verified |
| `object.TestIntegerAdd` | passed | – | verified |
| `object.TestIntegerDiv` | passed | – | verified |
| `object.TestIntegerEq` | passed | – | verified |
| `object.TestIntegerGt` | passed | – | verified |
| `object.TestIntegerGte` | passed | – | verified |
| `object.TestIntegerLt` | passed | – | verified |
| `object.TestIntegerLte` | passed | – | verified |
| `object.TestIntegerModulo` | passed | – | verified |
| `object.TestIntegerMul` | passed | – | verified |
| `object.TestIntegerNeq` | passed | – | verified |
| `object.TestIntegerSpaceship` | passed | – | verified |
| `object.TestIntegerSub` | passed | – | verified |
| `object.TestInteger_hashKey` | passed | – | verified |
| `object.TestKernelBlockGiven` | passed | – | verified |
| `object.TestKernelClass` | passed | – | verified |
| `object.TestKernelExtend` | passed | – | verified |
| `object.TestKernelIsNil` | passed | – | verified |
| `object.TestKernelMethods` | passed | – | verified |
| `object.TestKernelRaise` | passed | – | verified |
| `object.TestKernelRequire` | passed | – | verified |
| `object.TestKernelTap` | passed | – | verified |
| `object.TestKernelToS` | passed | – | verified |
| `object.TestModuleAncestors` | passed | – | verified |
| `object.TestModuleAppendFeatures` | passed | – | verified |
| `object.TestModuleInclude` | passed | 3/3 | verified |
| `object.TestModuleIncludedModules` | passed | – | verified |
| `object.TestModuleInstanceMethods` | passed | – | verified |
| `object.TestModuleToS` | passed | – | verified |
| `object.TestModule_hashKey` | passed | – | verified |
| `object.TestNewClass` | passed | – | verified |
| `object.TestNilIsNil` | passed | – | verified |
| `object.TestProcCall` | passed | – | verified |
| `object.TestSend` | passed | – | verified |
| `object.TestStringAdd` | passed | 3/3 | verified |
| `object.TestString_hashKey` | passed | – | verified |
| `object.TestSymbolToS` | passed | – | verified |
| `object.TestSymbol_hashKey` | passed | – | verified |
| `object.TestWithArity` | passed | – | verified |
| `object.TestWithScopedLocalVariables` | passed | – | verified |
| `object.Test_hash` | passed | – | verified |
| `object.Test_localVariableGuardClone` | passed | – | verified |
| `object.Test_localVariableGuardGet` | passed | – | verified |
| `object.Test_localVariableGuardGetAll` | passed | – | verified |
| `object.Test_localVariableGuardSet` | passed | – | verified |
| `object.Test_localVariableGuardUnset` | passed | – | verified |
| `object.Test_stringify` | passed | – | verified |

### Forward translator summary

I wrote all 78 translated tests in one new file, `translated/src/test/java/goruby/object/ObjectTest.java`. Every required test id has its `// go: object.<id>` marker exactly once, and the helpers `mustCall`, `checkError`, `checkResult`, `toString` and `testRubyObject` (with its `Type`, `Inspect` and `Class` methods) carry theirs too.

`./mvnw test -Dtest=ObjectTest` compiles and runs 91 cases (the 12 `TestGetMethods` rows count separately). All 91 fail, none passes, and each failure text contains a "TODO:" stub error. Most show `NoClassDefFound ... Objects` rather than the TODO message itself. This is because the skeleton's `Objects` class fails to initialise, and the TODO is only in the cause chain.

I also appended rules to the "Tests" section of `translated/CONVENTIONS.md` for later packages. They cover:
- **Error handling:** `Result<T>`/`call(...)` is the `(T, error)` pattern. It catches only Ruby errors and `IllegalStateException`, so the TODO stub error still propagates.
- **Comparison:** `deepEqual` replaces `reflect.DeepEqual`, pointer comparisons use `assertSame`/`assertNotSame`, and `cause()` replaces `errors.Cause`.
- **Building test data:** struct literals are built by small field-setting helpers, not project constructors. Tables whose rows need project values carry plain data and build the objects inside the test body.
- **Go-to-Java mappings:** `%p` becomes `ptr(x)`, Go closures become `BiFunction`/`Objects.MethodFn` lambdas, `t.Skip` is handled, and `testRubyObject` becomes a nested class.

- **`%p` contract:** `ptr(x)` gives `"0x" + Integer.toHexString(System.identityHashCode(x))`. The Java implementation of `kernelToS`, `moduleToS` and `ClassInstance.inspect` has to produce exactly that form (e.g. `#<Foo:0x1a2b3c>`).
- **Fixtures:** the `kernelRequire` test writes the four `fixtures/*.rb` files it needs into `./fixtures/` under the working directory at run time. They are copied from the originals, so no resource files are needed. I deleted the `translated/fixtures/` directory my test run created, and it comes back whenever the test runs.
- **Failure behaviour:** where Go's `t.FailNow` or an `ok` check is followed by a nil dereference, Java uses `assertInstanceOf`, which stops the test at the first failure instead of continuing.

### Target tests: first stub each test reaches

- `goruby.ast.AstTest.testContains` → `ast.Contains`
- `goruby.ast.AstTest.testEqual(String, Node, Node, boolean)` → `token.tokens`
- `goruby.ast.AstTest.testParent` → `ast.Parent`
- `goruby.ast.AstTest.testPath` → `ast.Path`
- `goruby.ast.AstTest.testString` → `ast.Program.String`
- `goruby.ast.AstTest.testTreeToList` → `ast.treeToLinkedList`
- `goruby.lexer.LexerTest.testLexerNextToken` → `lexer.New`
- `goruby.object.ObjectTest.testAddMethod` → `object.classes`
- `goruby.object.ObjectTest.testArrayPush` → `object.classes`
- `goruby.object.ObjectTest.testArrayUnshift` → `object.classes`
- `goruby.object.ObjectTest.testBasicObjectInitialize` → `object.classes`
- `goruby.object.ObjectTest.testBasicObjectMethodMissing` → `object.classes`
- `goruby.object.ObjectTest.testBooleanEq` → `object.classes`
- `goruby.object.ObjectTest.testBooleanHashKey` → `object.Boolean.hashKey`
- `goruby.object.ObjectTest.testBooleanNeq` → `object.classes`
- `goruby.object.ObjectTest.testClassClass` → `object.class.Class`
- `goruby.object.ObjectTest.testClassHashKey` → `object.class.hashKey`
- `goruby.object.ObjectTest.testClassInitialize` → `object.classes`
- `goruby.object.ObjectTest.testClassInspect` → `object.class.Inspect`
- `goruby.object.ObjectTest.testClassInstanceInspect` → `object.classInstance.Inspect`
- `goruby.object.ObjectTest.testClassMethods` → `object.classes`
- `goruby.object.ObjectTest.testClassNew` → `object.classes`
- `goruby.object.ObjectTest.testClassSuperClass` → `object.classes`
- `goruby.object.ObjectTest.testClassSuperclass` → `object.classes`
- `goruby.object.ObjectTest.testClassType` → `object.class.Type`
- `goruby.object.ObjectTest.testEnvStat` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentGet` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentSet` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentSetGlobal` → `object.classes`
- `goruby.object.ObjectTest.testExceptionClassException` → `object.classes`
- `goruby.object.ObjectTest.testExceptionException` → `object.classes`
- `goruby.object.ObjectTest.testExceptionInitialize` → `object.classes`
- `goruby.object.ObjectTest.testExceptionToS` → `object.classes`
- `goruby.object.ObjectTest.testExtractBlockFromArgs` → `object.classes`
- `goruby.object.ObjectTest.testFileDirname` → `object.classes`
- `goruby.object.ObjectTest.testFileExpandPath` → `object.classes`
- `goruby.object.ObjectTest.testFunctionCall` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[10]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[11]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[12]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[1]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[2]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[3]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[4]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[5]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[6]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[7]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[8]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[9]` → `object.classes`
- `goruby.object.ObjectTest.testHash` → `object.classes`
- `goruby.object.ObjectTest.testHashGet` → `object.String.hashKey`
- `goruby.object.ObjectTest.testHashMap` → `object.String.hashKey`
- `goruby.object.ObjectTest.testHashSet` → `object.Hash.Set`
- `goruby.object.ObjectTest.testIntegerAdd` → `object.classes`
- `goruby.object.ObjectTest.testIntegerDiv` → `object.classes`
- `goruby.object.ObjectTest.testIntegerEq` → `object.classes`
- `goruby.object.ObjectTest.testIntegerGt` → `object.classes`
- `goruby.object.ObjectTest.testIntegerGte` → `object.classes`
- `goruby.object.ObjectTest.testIntegerHashKey` → `object.Integer.hashKey`
- `goruby.object.ObjectTest.testIntegerLt` → `object.classes`
- `goruby.object.ObjectTest.testIntegerLte` → `object.classes`
- `goruby.object.ObjectTest.testIntegerModulo` → `object.classes`
- `goruby.object.ObjectTest.testIntegerMul` → `object.classes`
- `goruby.object.ObjectTest.testIntegerNeq` → `object.classes`
- `goruby.object.ObjectTest.testIntegerSpaceship` → `object.classes`
- `goruby.object.ObjectTest.testIntegerSub` → `object.classes`
- `goruby.object.ObjectTest.testKernelBlockGiven` → `object.classes`
- `goruby.object.ObjectTest.testKernelClass` → `object.classes`
- `goruby.object.ObjectTest.testKernelExtend` → `object.classes`
- `goruby.object.ObjectTest.testKernelIsNil` → `object.classes`
- `goruby.object.ObjectTest.testKernelMethods` → `object.classes`
- `goruby.object.ObjectTest.testKernelRaise` → `object.classes`
- `goruby.object.ObjectTest.testKernelRequire` → `object.classes`
- `goruby.object.ObjectTest.testKernelTap` → `object.classes`
- `goruby.object.ObjectTest.testKernelToS` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardClone` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardGet` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardGetAll` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardSet` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardUnset` → `object.classes`
- `goruby.object.ObjectTest.testModuleAncestors` → `object.classes`
- `goruby.object.ObjectTest.testModuleAppendFeatures` → `object.classes`
- `goruby.object.ObjectTest.testModuleHashKey` → `object.Module.hashKey`
- `goruby.object.ObjectTest.testModuleInclude` → `object.classes`
- `goruby.object.ObjectTest.testModuleIncludedModules` → `object.classes`
- `goruby.object.ObjectTest.testModuleInstanceMethods` → `object.classes`
- `goruby.object.ObjectTest.testModuleToS` → `object.classes`
- `goruby.object.ObjectTest.testNewClass` → `object.classes`
- `goruby.object.ObjectTest.testNilIsNil` → `object.classes`
- `goruby.object.ObjectTest.testProcCall` → `object.classes`
- `goruby.object.ObjectTest.testSend` → `object.classes`
- `goruby.object.ObjectTest.testStringAdd` → `object.classes`
- `goruby.object.ObjectTest.testStringHashKey` → `object.String.hashKey`
- `goruby.object.ObjectTest.testStringify` → `object.classes`
- `goruby.object.ObjectTest.testSymbolHashKey` → `object.Symbol.hashKey`
- `goruby.object.ObjectTest.testSymbolToS` → `object.classes`
- `goruby.object.ObjectTest.testWithArity` → `object.classes`
- `goruby.object.ObjectTest.testWithScopedLocalVariables` → `object.classes`
- `goruby.parser.ParserTest.exampleParseExpr` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.exampleParseFile` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignmentOperator(String, String, Class, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBooleanExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpressionWithAlternative` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testContextCallExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testExceptionHandling` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionLiteralParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalAssignment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testInstanceVariable` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOF` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOFInsteadOfNewline` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testKeyword__FILE__` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testNilExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[15]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[16]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[17]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[18]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[19]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[20]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[21]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[22]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[23]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[24]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[25]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[26]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[27]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[28]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[29]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[30]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[31]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[32]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[33]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[34]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseComment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseHash` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingClassExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingIndexExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingInfixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testReturnStatements` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSelfExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testStringLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSymbolExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testVariableExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `object.TestModuleInclude` · `object/module.go`: The argument-validation subtest calls moduleInclude with zero arguments and expects NewWrongNumberOfArgumentsError(1, 0); with this condition no error is returned and checkError fails. → **caught**
- `object.TestModuleInclude` · `object/module.go`: The reverse-order subtest expects calls to be {module3, module2, module1}; appending instead of prepending yields {module1, module2, module3} and reflect.DeepEqual fails. → **caught**
- `object.TestModuleInclude` · `object/module.go`: The return-value subtest checks that the result is context.receiver (the Self); returning args[0] (the module) makes checkResult fail. → **caught**
- `object.TestStringAdd` · `object/string.go`: The first test case expects "foo bar", but ignoring the receiver makes it return " bar", so checkResult fails. → **caught**
- `object.TestStringAdd` · `object/string.go`: The first test case expects "foo bar", but reversing the operands yields " barfoo", so checkResult fails. → **caught**
- `object.TestStringAdd` · `object/string.go`: The second test case expects "no implicit conversion of Integer into String", but swapping the arguments produces "no implicit conversion of String into Integer", so checkError fails. → **caught**

### Failure rounds

- first back translation: failing object.TestArrayPush, object.TestArrayUnshift, object.TestBasicObjectInitialize, object.TestBasicObjectMethodMissing, object.TestBooleanEq, object.TestBooleanNeq, object.TestBoolean_hashKey, object.TestClassClass, object.TestClassInitialize, object.TestClassInspect, object.TestClassInstanceInspect, object.TestClassMethods, object.TestClassNew, object.TestClassSuperClass, object.TestClassSuperclass, object.TestClassType, object.TestClass_hashKey, object.TestEnvStat, object.TestEnvironmentGet, object.TestEnvironmentSet, object.TestEnvironmentSetGlobal, object.TestExceptionClassException, object.TestExceptionException, object.TestExceptionInitialize, object.TestExceptionToS, object.TestFileDirname, object.TestFileExpandPath, object.TestGetMethods, object.TestHashGet, object.TestHashMap, object.TestHashSet, object.TestIntegerAdd, object.TestIntegerDiv, object.TestIntegerEq, object.TestIntegerGt, object.TestIntegerGte, object.TestIntegerLt, object.TestIntegerLte, object.TestIntegerModulo, object.TestIntegerMul, object.TestIntegerNeq, object.TestIntegerSpaceship, object.TestIntegerSub, object.TestInteger_hashKey, object.TestKernelBlockGiven, object.TestKernelClass, object.TestKernelExtend, object.TestKernelIsNil, object.TestKernelMethods, object.TestKernelRaise, object.TestKernelRequire, object.TestKernelTap, object.TestKernelToS, object.TestNewClass, object.TestWithArity, object.TestWithScopedLocalVariables, object.Test_hash, object.Test_localVariableGuardClone, object.Test_localVariableGuardGet, object.Test_localVariableGuardGetAll, object.Test_localVariableGuardSet, object.Test_localVariableGuardUnset
- second back translation: failing none

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -98,3 +98,12 @@
 - Go `flag`-based `TestMain` options (`-parser.mode`) -> a JVM system property of the same name (`-Dparser.mode=...`) read lazily by a helper (not `@BeforeAll`, so that every test, not the class, reports the failure); the Go var (`parseMode`) is a non-final `static` field.
 - Go raw-string inputs in parser/lexer tests keep their exact whitespace (tabs, indentation, trailing spaces) as escaped single-line Java literals (`\t`, `\n`, `\"`).
 - AST expectations: `ast.Equal` is called as `Asts.equal(a, b)` (null allowed on both sides, like Go nil interfaces); expected nodes are built with small static helpers (`ident`, `param`, `blockCapture`, `exprStmt`) setting public fields.
+- Package `object` (Ruby object model): one class `src/test/java/goruby/object/ObjectTest.java`, same rules as above. Go `(RubyObject, error)` results -> `Result<T> r = call(() -> ...)` (`record Result<T>(T value, RuntimeException err)`, `err == null` is Go nil). `call` catches only Ruby errors (`RuntimeException` that is a `RubyObject`) and `IllegalStateException` (plain Go errors); every other exception, notably the TODO stub error, propagates. Go `checkError(t, err, expected)` -> `checkError(r.err(), expected)`, `checkResult(t, got, want)` -> `checkResult(r.value(), want)` (both `reflect.DeepEqual` via `deepEqual`). A Go call that ignores its error still goes through `call(..)`; `mustCall(() -> ..)` is the Go panic-on-error helper (the thrown error just propagates). `errors.Cause(err)` -> `cause(err)`.
+- `reflect.DeepEqual` -> `deepEqual(expected, actual)` of the test class: null==nil, same class required, fields compared recursively (cycles tolerated), `List`/`Map`/arrays/`Optional` elementwise, records by components, never `equals` (project classes have identity equality), non-null lambdas (Go funcs) never equal. Errors: plain Go errors (`IllegalStateException`) by class + message + cause, Ruby errors (`RubyObject` exceptions) by class + their declared fields (not `getMessage()`). Pointer `==` on structs -> `assertSame`/`assertNotSame`; `==` on `Type`/`HashKey` values -> `assertEquals`.
+- Struct literals of project types (`&String{Value: v}`, `&Integer{..}`, `&Symbol{..}`, `&Array{Elements: ..}`, `&Self{..}`, `&Exception{message: ..}`, `&environment{store: .., outer: ..}`, `&class{..}`) are built by tiny test helpers that set the fields directly (`str`, `integer`, `sym`, `arr`, `self`, `exc`, `stdErr`, `envOf`, `classOf`), never through project constructor functions; Go calls of `NewInteger`, `NewArray`, `NewEnvironment`, `NewMethodSet`, `NewException`, ... stay calls of `Objects.newInteger`, ... Zero-value structs (`&Module{}`, `Hash{}`, `var hash Hash`) -> `new X()`. Test fixtures are never built in `static` fields or `@MethodSource` providers if that needs a project function (the provider would fail instead of the test): tables whose rows need project values carry plain data (names, enums, strings) and build the objects inside the test body. `Objects.TRUE/FALSE/NIL` are always referenced inline, never cached in static fields.
+- Arithmetic/comparison style tables `{arguments, result, err}` iterated in a plain loop -> `runOpCases(Objects::fn, () -> receiver, opCase(args(..), expectedResult, expectedErr), ...)` inside the one `@Test` method. A `{name, ...}` table run with `t.Run(tt.name)` -> `@ParameterizedTest(name = "{0}")` (first argument the name).
+- Go closures `func(ast.Node, Environment) (RubyObject, error)` -> `BiFunction<Node, Environment, RubyObject>` lambdas (a returned Go error is a thrown exception, `nil, nil` is `null`); state captured by Go closures goes into one-element arrays. Go method literals `func(CallContext, ...RubyObject) (RubyObject, error)` -> `Objects.MethodFn` lambdas `(c, a) -> ..` (use short names that do not shadow test locals).
+- Go `fmt.Sprintf("%p", x)` -> `ptr(x)` = `"0x" + Integer.toHexString(System.identityHashCode(x))`; the implementation of Ruby `to_s`/`inspect` for `#<Foo:%p>` must produce exactly this form. Go `os.Getwd()` -> `System.getProperty("user.dir")`; `filepath.Abs` -> `abs(p)` (`Path.of(p).toAbsolutePath().normalize()`).
+- Files the Go tests read from `./fixtures/` are (re)written by the test (`ensureFixtures()`, content copied from the originals) into `./fixtures/` under the working directory (`translated/`) before use, so tests do not depend on resource files. The generated `fixtures/` directory is not part of the sources.
+- Go `t.Skip()` as the first statement of a `t.Run` -> `sub(name, () -> { /* comment */ })`. `t.FailNow()` after a failed `ok` check -> `assertTrue/assertInstanceOf` (stops the test, accepted deviation). A Go type assertion `x.(*T)` where the Java name has a suffix (`String_`, `Class_`, `Module_`, `Boolean_`) -> `assertInstanceOf(T_.class, x, msg)`.
+- Go helper type `testRubyObject` -> nested `static final class TestRubyObject implements RubyObject` of the test class, with the same `go:` markers on the class and its methods.

```

## evaluator, 2026-12-06T00:55:01+00:00

- **Status:** done; 29 tests; seed 105180
- **Mutation:** 24 of 24 kept breaks caught (8 sampled tests)
- **Cost:** $0.85 (forward $0.72, back $0.07, mutator $0.06)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `evaluator.TestArrayIndexExpressions` | passed | – | verified |
| `evaluator.TestArrayLiterals` | passed | – | verified |
| `evaluator.TestAssignment` | passed | – | verified |
| `evaluator.TestBangOperator` | passed | – | verified |
| `evaluator.TestClassObject` | passed | – | verified |
| `evaluator.TestConditionalExpression` | passed | – | verified |
| `evaluator.TestErrorHandling` | passed | – | verified |
| `evaluator.TestEvalBooleanExpression` | passed | – | verified |
| `evaluator.TestEvalComment` | passed | – | verified |
| `evaluator.TestEvalIntegerExpression` | passed | 3/3 | verified |
| `evaluator.TestExceptionHandlingBlock` | passed | – | verified |
| `evaluator.TestFunctionApplication` | passed | – | verified |
| `evaluator.TestFunctionObject` | passed | – | verified |
| `evaluator.TestGlobalAssignmentExpression` | passed | 3/3 | verified |
| `evaluator.TestGlobalLiteral` | passed | 3/3 | verified |
| `evaluator.TestHashIndexExpressions` | passed | – | verified |
| `evaluator.TestHashLiteral` | passed | 3/3 | verified |
| `evaluator.TestInstanceVariable` | passed | – | verified |
| `evaluator.TestKeyword__File__` | passed | – | verified |
| `evaluator.TestMethodCalls` | passed | – | verified |
| `evaluator.TestModuleObject` | passed | – | verified |
| `evaluator.TestMultiAssignment` | passed | 3/3 | verified |
| `evaluator.TestNilExpression` | passed | – | verified |
| `evaluator.TestReturnStatements` | passed | 3/3 | verified |
| `evaluator.TestScopedIdentifierExpression` | passed | – | verified |
| `evaluator.TestSelfExpression` | passed | – | verified |
| `evaluator.TestStringConcatenation` | passed | – | verified |
| `evaluator.TestStringLiteral` | passed | 3/3 | verified |
| `evaluator.TestSymbolLiteral` | passed | 3/3 | verified |

### Forward translator summary

I translated all 28 `evaluator` tests into `src/test/java/goruby/evaluator/EvaluatorTest.java`. It compiles. I ran `./mvnw -B test -Dtest=EvaluatorTest`: all 33 test runs (the multi-assignment test has 5 cases) fail with a `TODO:` stub error and nothing else. The error comes from the `Objects` static initializer (`TODO: object.classes`).

- **Coverage:** every case, input and expected value from the Go tests is kept. I compared each Go raw string against the Java literals and fixed one stray space (in the `A.new::bar` input). The remaining mismatches the script flagged were false positives from backticks inside ordinary Go strings.
- **Markers:** each test has its `// go: evaluator.<TestName>` marker once, directly above its annotation. The helpers carry markers too: `mustGet`, `testEval`, `checkError`, `testObject`, `testBooleanObject`, `testIntegerObject`, `testSymbolObject`, `testStringObject`, `testHashObject`, `testArrayObject`, `testNilObject` and `testExceptionObject`.
- **Test shapes:**
  - `TestMultiAssignment` is a `@ParameterizedTest`, since the Go test only uses `t.Run` per case.
  - The tests with sub-cases, or tables run in a plain loop, are one method each. `TestAssignment`, `TestModuleObject`, `TestFunctionObject`, `TestGlobalAssignmentExpression` and `TestExceptionHandlingBlock` use `sub(...)` blocks.
- **Errors:**
  - `testEval` catches only parser `Errors` and `IOException`, plus Ruby and plain errors from `eval`. It never catches the TODO stub error.
  - `TestMethodCalls` asserts that an error is returned.
- **Pointer and deep equality:** `evaluated != object.NIL` checks use `assertSame`. `reflect.DeepEqual` uses a copy of `ObjectTest`'s reflective `deepEqual`.

I added a short block of `evaluator` rules to the Tests section of `CONVENTIONS.md`. They cover:
- `testEval`, `checkError` and `errors.Cause`;
- how Go `interface{}` expectations map to Java types;
- carrying `object.NIL` in tables as `null`;
- building project objects inside the test body rather than in providers.

### Target tests: first stub each test reaches

- `goruby.ast.AstTest.testContains` → `ast.Contains`
- `goruby.ast.AstTest.testEqual(String, Node, Node, boolean)` → `token.tokens`
- `goruby.ast.AstTest.testParent` → `ast.Parent`
- `goruby.ast.AstTest.testPath` → `ast.Path`
- `goruby.ast.AstTest.testString` → `ast.Program.String`
- `goruby.ast.AstTest.testTreeToList` → `ast.treeToLinkedList`
- `goruby.evaluator.EvaluatorTest.testArrayIndexExpressions` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testArrayLiterals` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testAssignment` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testBangOperator` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testClassObject` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testConditionalExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testErrorHandling` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testEvalBooleanExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testEvalComment` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testEvalIntegerExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testExceptionHandlingBlock` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testFunctionApplication` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testFunctionObject` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testGlobalAssignmentExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testGlobalLiteral` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testHashIndexExpressions` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testHashLiteral` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testInstanceVariable` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testKeyword__File__` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMethodCalls` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testModuleObject` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[1]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[2]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[3]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[4]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[5]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testNilExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testReturnStatements` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testScopedIdentifierExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testSelfExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testStringConcatenation` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testStringLiteral` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testSymbolLiteral` → `object.classes`
- `goruby.lexer.LexerTest.testLexerNextToken` → `lexer.New`
- `goruby.object.ObjectTest.testAddMethod` → `object.classes`
- `goruby.object.ObjectTest.testArrayPush` → `object.classes`
- `goruby.object.ObjectTest.testArrayUnshift` → `object.classes`
- `goruby.object.ObjectTest.testBasicObjectInitialize` → `object.classes`
- `goruby.object.ObjectTest.testBasicObjectMethodMissing` → `object.classes`
- `goruby.object.ObjectTest.testBooleanEq` → `object.classes`
- `goruby.object.ObjectTest.testBooleanHashKey` → `object.Boolean.hashKey`
- `goruby.object.ObjectTest.testBooleanNeq` → `object.classes`
- `goruby.object.ObjectTest.testClassClass` → `object.class.Class`
- `goruby.object.ObjectTest.testClassHashKey` → `object.class.hashKey`
- `goruby.object.ObjectTest.testClassInitialize` → `object.classes`
- `goruby.object.ObjectTest.testClassInspect` → `object.class.Inspect`
- `goruby.object.ObjectTest.testClassInstanceInspect` → `object.classInstance.Inspect`
- `goruby.object.ObjectTest.testClassMethods` → `object.classes`
- `goruby.object.ObjectTest.testClassNew` → `object.classes`
- `goruby.object.ObjectTest.testClassSuperClass` → `object.classes`
- `goruby.object.ObjectTest.testClassSuperclass` → `object.classes`
- `goruby.object.ObjectTest.testClassType` → `object.class.Type`
- `goruby.object.ObjectTest.testEnvStat` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentGet` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentSet` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentSetGlobal` → `object.classes`
- `goruby.object.ObjectTest.testExceptionClassException` → `object.classes`
- `goruby.object.ObjectTest.testExceptionException` → `object.classes`
- `goruby.object.ObjectTest.testExceptionInitialize` → `object.classes`
- `goruby.object.ObjectTest.testExceptionToS` → `object.classes`
- `goruby.object.ObjectTest.testExtractBlockFromArgs` → `object.classes`
- `goruby.object.ObjectTest.testFileDirname` → `object.classes`
- `goruby.object.ObjectTest.testFileExpandPath` → `object.classes`
- `goruby.object.ObjectTest.testFunctionCall` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[10]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[11]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[12]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[1]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[2]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[3]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[4]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[5]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[6]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[7]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[8]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[9]` → `object.classes`
- `goruby.object.ObjectTest.testHash` → `object.classes`
- `goruby.object.ObjectTest.testHashGet` → `object.String.hashKey`
- `goruby.object.ObjectTest.testHashMap` → `object.String.hashKey`
- `goruby.object.ObjectTest.testHashSet` → `object.Hash.Set`
- `goruby.object.ObjectTest.testIntegerAdd` → `object.classes`
- `goruby.object.ObjectTest.testIntegerDiv` → `object.classes`
- `goruby.object.ObjectTest.testIntegerEq` → `object.classes`
- `goruby.object.ObjectTest.testIntegerGt` → `object.classes`
- `goruby.object.ObjectTest.testIntegerGte` → `object.classes`
- `goruby.object.ObjectTest.testIntegerHashKey` → `object.Integer.hashKey`
- `goruby.object.ObjectTest.testIntegerLt` → `object.classes`
- `goruby.object.ObjectTest.testIntegerLte` → `object.classes`
- `goruby.object.ObjectTest.testIntegerModulo` → `object.classes`
- `goruby.object.ObjectTest.testIntegerMul` → `object.classes`
- `goruby.object.ObjectTest.testIntegerNeq` → `object.classes`
- `goruby.object.ObjectTest.testIntegerSpaceship` → `object.classes`
- `goruby.object.ObjectTest.testIntegerSub` → `object.classes`
- `goruby.object.ObjectTest.testKernelBlockGiven` → `object.classes`
- `goruby.object.ObjectTest.testKernelClass` → `object.classes`
- `goruby.object.ObjectTest.testKernelExtend` → `object.classes`
- `goruby.object.ObjectTest.testKernelIsNil` → `object.classes`
- `goruby.object.ObjectTest.testKernelMethods` → `object.classes`
- `goruby.object.ObjectTest.testKernelRaise` → `object.classes`
- `goruby.object.ObjectTest.testKernelRequire` → `object.classes`
- `goruby.object.ObjectTest.testKernelTap` → `object.classes`
- `goruby.object.ObjectTest.testKernelToS` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardClone` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardGet` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardGetAll` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardSet` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardUnset` → `object.classes`
- `goruby.object.ObjectTest.testModuleAncestors` → `object.classes`
- `goruby.object.ObjectTest.testModuleAppendFeatures` → `object.classes`
- `goruby.object.ObjectTest.testModuleHashKey` → `object.Module.hashKey`
- `goruby.object.ObjectTest.testModuleInclude` → `object.classes`
- `goruby.object.ObjectTest.testModuleIncludedModules` → `object.classes`
- `goruby.object.ObjectTest.testModuleInstanceMethods` → `object.classes`
- `goruby.object.ObjectTest.testModuleToS` → `object.classes`
- `goruby.object.ObjectTest.testNewClass` → `object.classes`
- `goruby.object.ObjectTest.testNilIsNil` → `object.classes`
- `goruby.object.ObjectTest.testProcCall` → `object.classes`
- `goruby.object.ObjectTest.testSend` → `object.classes`
- `goruby.object.ObjectTest.testStringAdd` → `object.classes`
- `goruby.object.ObjectTest.testStringHashKey` → `object.String.hashKey`
- `goruby.object.ObjectTest.testStringify` → `object.classes`
- `goruby.object.ObjectTest.testSymbolHashKey` → `object.Symbol.hashKey`
- `goruby.object.ObjectTest.testSymbolToS` → `object.classes`
- `goruby.object.ObjectTest.testWithArity` → `object.classes`
- `goruby.object.ObjectTest.testWithScopedLocalVariables` → `object.classes`
- `goruby.parser.ParserTest.exampleParseExpr` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.exampleParseFile` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignmentOperator(String, String, Class, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBooleanExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpressionWithAlternative` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testContextCallExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testExceptionHandling` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionLiteralParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalAssignment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testInstanceVariable` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOF` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOFInsteadOfNewline` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testKeyword__FILE__` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testNilExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[15]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[16]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[17]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[18]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[19]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[20]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[21]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[22]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[23]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[24]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[25]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[26]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[27]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[28]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[29]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[30]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[31]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[32]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[33]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[34]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseComment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseHash` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingClassExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingIndexExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingInfixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testReturnStatements` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSelfExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testStringLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSymbolExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testVariableExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `evaluator.TestEvalIntegerExpression` · `evaluator/evaluator.go`: The first case {"5", 5} compares the evaluated literal against 5 but gets 6. → **caught**
- `evaluator.TestEvalIntegerExpression` · `evaluator/evaluator.go`: The {"-5", -5} case expects the minus prefix to negate its operand, but the operand is returned unchanged. → **caught**
- `evaluator.TestEvalIntegerExpression` · `evaluator/evaluator.go`: With the condition inverted, an ordinary infix expression such as "2 * 2 * 2 * 2 * 2" returns just the right operand (2) instead of the checked result 32. → **caught**
- `evaluator.TestGlobalAssignmentExpression` · `evaluator/evaluator.go`: The inverted condition makes reading a set global return NIL, so testIntegerObject fails on the expected values (5, 25, 5, 15). → **caught**
- `evaluator.TestGlobalAssignmentExpression` · `evaluator/evaluator.go`: Storing with Set instead of SetGlobal leaves $Foo in the enclosed env, so the test's outer.Get("$Foo") check fails. → **caught**
- `evaluator.TestGlobalAssignmentExpression` · `object/environment.go`: With no outer link, SetGlobal cannot reach the outer env, so outer.Get("$Foo") returns not ok and the test fails. → **caught**
- `evaluator.TestGlobalLiteral` · `evaluator/evaluator.go`: The test's str.Value != "bar" check fails because the string literal evaluates to an empty string. → **caught**
- `evaluator.TestGlobalLiteral` · `evaluator/evaluator.go`: The global is stored as NIL instead of the string, so the test's *object.String type assertion fails. → **caught**
- `evaluator.TestGlobalLiteral` · `evaluator/evaluator.go`: The inverted condition makes reading the assigned global return NIL, so the test's *object.String type assertion fails. → **caught**
- `evaluator.TestHashLiteral` · `evaluator/evaluator.go`: Inverting the boolean conversion makes the hash key `true` inspect as "false" and the `nil => true` value come out FALSE, so the test's reflect.DeepEqual against the expected map fails. → **caught**
- `evaluator.TestHashLiteral` · `evaluator/evaluator.go`: Swapping the arguments stores the evaluated value as the hash key, so the actual map inspected by the test has keys like "42" instead of "foo", failing reflect.DeepEqual. → **caught**
- `evaluator.TestHashLiteral` · `object/hash.go`: Returning the key as the value makes e.g. "foo" map to the String key rather than Integer 42, so the test's reflect.DeepEqual on the rebuilt map fails. → **caught**
- `evaluator.TestMultiAssignment` · `evaluator/evaluator.go`: The value-side-short tests expect missing right-hand values to become NIL, but this padding now uses FALSE, so the compared array elements differ. → **caught**
- `evaluator.TestMultiAssignment` · `evaluator/evaluator.go`: The global-assignment test expects $x to read back 1, but the inverted check returns NIL whenever the global is found. → **caught**
- `evaluator.TestMultiAssignment` · `evaluator/evaluator.go`: The array-index test reads x[0] and expects 1, but this return now always yields NIL. → **caught**
- `evaluator.TestReturnStatements` · `evaluator/evaluator.go`: Sending "+" instead of the parsed operator makes `2 * 5` evaluate to 7, so the expected value 10 in the multiplication cases fails. → **caught**
- `evaluator.TestReturnStatements` · `evaluator/evaluator.go`: Inverting this check stops the block from short-circuiting on a return value, so `return 10; 9;` yields 9 instead of the expected 10. → **caught**
- `evaluator.TestReturnStatements` · `evaluator/evaluator.go`: Returning the raw value without the ReturnValue wrapper means the block no longer recognizes the return, so `return 10; 9;` produces 9 rather than 10. → **caught**
- `evaluator.TestStringLiteral` · `evaluator/evaluator.go`: TestStringLiteral compares str.Value with "Hello World!", so appending an extra character makes that value check fail. → **caught**
- `evaluator.TestStringLiteral` · `evaluator/evaluator.go`: Skipping evaluation of the expression makes evaluated NIL, so the test's assertion to *object.String fails. → **caught**
- `evaluator.TestStringLiteral` · `evaluator/evaluator.go`: Returning an error for the program makes testEval return a non-nil error, which checkError rejects. → **caught**
- `evaluator.TestSymbolLiteral` · `evaluator/evaluator.go`: The test compares sym.Value with "foobar", so the prefixed value fails that check. → **caught**
- `evaluator.TestSymbolLiteral` · `evaluator/evaluator.go`: Skipping evaluation of the expression statement means the result is not a *object.Symbol, so the test's type assertion fails. → **caught**
- `evaluator.TestSymbolLiteral` · `evaluator/evaluator.go`: The test evaluates a parsed Program, so returning NIL instead of the program's value makes the assertion that the result is a *object.Symbol fail. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -107,3 +107,8 @@
 - Files the Go tests read from `./fixtures/` are (re)written by the test (`ensureFixtures()`, content copied from the originals) into `./fixtures/` under the working directory (`translated/`) before use, so tests do not depend on resource files. The generated `fixtures/` directory is not part of the sources.
 - Go `t.Skip()` as the first statement of a `t.Run` -> `sub(name, () -> { /* comment */ })`. `t.FailNow()` after a failed `ok` check -> `assertTrue/assertInstanceOf` (stops the test, accepted deviation). A Go type assertion `x.(*T)` where the Java name has a suffix (`String_`, `Class_`, `Module_`, `Boolean_`) -> `assertInstanceOf(T_.class, x, msg)`.
 - Go helper type `testRubyObject` -> nested `static final class TestRubyObject implements RubyObject` of the test class, with the same `go:` markers on the class and its methods.
+- Package `evaluator`: one class `src/test/java/goruby/evaluator/EvaluatorTest.java` (own copies of `sub`, `Result`/`call`, `cause`, `deepEqual`; test classes do not share helpers across packages). Go `testEval(input, env...)` -> `Result<RubyObject> testEval(String, Environment...)`: it catches only parser `Errors`/`IOException` (-> `Objects.newSyntaxError(e)` as the error) and Ruby/plain errors of `Evaluators.eval` via `call`; the TODO stub error propagates. Go `checkError(t, err)` -> `checkError(r.err())` (fails when non-null). `errors.Cause(err).(object.RubyObject)` -> `cause(err) instanceof RubyObject`.
+- Go `interface{}` expectations in evaluator tables: `int`/`int64` -> `Integer`/`Long` (both handled by `testObject`), `string` starting with `:` = symbol, `map[string]string` -> `Map<String,String>`, `[]string` -> `List<String>`, Go `nil` in a `{input, expected}` integer-or-nil table -> `null` (`instanceof Integer` else `testNilObject`).
+- Expected `object.NIL` elements in a `@MethodSource` table are carried as `null` in a `List<Integer>` and turned into `Objects.NIL` inside the test body. `evaluated != object.NIL` / `!= tt.output` pointer checks -> `assertSame(Objects.NIL, ..)`. `t.Logf`+`t.Fail()` -> `fail`/`assert*`; `t.Fatalf`/`t.FailNow` -> `assertInstanceOf`/`assertTrue`/`fail` (+ `return`).
+- Go `env.Get(k)` ignoring `ok` -> `.orElse(null)`; checked with `ok` -> `assertTrue(isPresent())`. Maps of `name -> Function.String()` compare with `assertEquals` on `Map<String,String>`. Go raw string inputs keep exact whitespace as escaped one-line Java literals.
+- Tables in a plain loop that contain project objects (`NewException`, `NewModule`, `Objects.NIL`) are built inside the test body, never in providers/static fields.

```

## interpreter, 2026-12-06T01:04:39+00:00

- **Status:** done; 8 tests; seed 105180
- **Mutation:** 6 of 6 kept breaks caught (2 sampled tests)
- **Cost:** $0.31 (forward $0.24, back $0.04, mutator $0.02)

### Tests

| Test | Back-translated, on the real code | Breaks caught | Status |
|---|---|---|---|
| `interpreter.TestInterpretClasses` | passed | – | verified |
| `interpreter.TestInterpretModules` | passed | 3/3 | verified |
| `interpreter.TestInterpreterInterpret` | passed | – | verified |
| `interpreter.TestKernelTap` | passed | – | verified |
| `interpreter.TestLoadPath` | passed | – | verified |
| `interpreter.TestMainMethodCalls` | passed | – | verified |
| `interpreter.TestMethodBlockLeakage` | passed | – | verified |
| `interpreter.TestModuleInEnv` | passed | 3/3 | verified |

### Forward translator summary

I wrote `src/test/java/goruby/interpreter/InterpreterTest.java` with all 8 tests, each marked `// go: interpreter.<Name>`. I also added an `interpreter` rule to the "Tests" section of `CONVENTIONS.md`.

I ran the test command for this class. All 10 tests (`TestMainMethodCalls` counts as 3, one per case) fail with `TODO: interpreter.New`, which is the expected stub error. Nothing passes and nothing fails for another reason.

- **Layout:** `TestMainMethodCalls` is a parameterized test with its three cases. The other tests use `sub(...)` blocks for their `t.Run` sub-cases, and every Ruby input is kept with its original whitespace.
- **Error handling:** `interpret(i, input)` catches only Ruby errors and `IllegalStateException`, so the stub error propagates. A Go `panic(err)` becomes a direct `i.interpret` call.
- **Error comparisons:** `NoBlockGiven` and `NoSuchFileLoad` are checked with `deepEqual` against the root cause. The uninitialized-constant error is compared by `getMessage()` of the cause, matching Go's `Error()` text comparison.
- **`TestLoadPath`:** it writes `example.rb` into a temp directory and removes the directory in a `finally` block.
- **`deepEqual`:** I copied it from `EvaluatorTest`, because test classes don't share helpers.
- **`Module_.name`:** it is package-private in `goruby.object`, so I check module names through `inspect()`.

The first line of my `CONVENTIONS.md` addition is chained onto the end of the existing last rule (line 114) with no blank line. I didn't check or fix this.

### Target tests: first stub each test reaches

- `goruby.ast.AstTest.testContains` → `ast.Contains`
- `goruby.ast.AstTest.testEqual(String, Node, Node, boolean)` → `token.tokens`
- `goruby.ast.AstTest.testParent` → `ast.Parent`
- `goruby.ast.AstTest.testPath` → `ast.Path`
- `goruby.ast.AstTest.testString` → `ast.Program.String`
- `goruby.ast.AstTest.testTreeToList` → `ast.treeToLinkedList`
- `goruby.evaluator.EvaluatorTest.testArrayIndexExpressions` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testArrayLiterals` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testAssignment` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testBangOperator` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testClassObject` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testConditionalExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testErrorHandling` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testEvalBooleanExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testEvalComment` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testEvalIntegerExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testExceptionHandlingBlock` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testFunctionApplication` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testFunctionObject` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testGlobalAssignmentExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testGlobalLiteral` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testHashIndexExpressions` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testHashLiteral` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testInstanceVariable` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testKeyword__File__` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMethodCalls` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testModuleObject` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[1]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[2]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[3]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[4]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testMultiAssignment(String, String, List)[5]` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testNilExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testReturnStatements` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testScopedIdentifierExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testSelfExpression` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testStringConcatenation` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testStringLiteral` → `object.classes`
- `goruby.evaluator.EvaluatorTest.testSymbolLiteral` → `object.classes`
- `goruby.interpreter.InterpreterTest.testInterpretClasses` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testInterpretModules` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testInterpreterInterpret` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testKernelTap` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testLoadPath` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testMainMethodCalls(String, String, long)[1]` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testMainMethodCalls(String, String, long)[2]` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testMainMethodCalls(String, String, long)[3]` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testMethodBlockLeakage` → `interpreter.New`
- `goruby.interpreter.InterpreterTest.testModuleInEnv` → `interpreter.New`
- `goruby.lexer.LexerTest.testLexerNextToken` → `lexer.New`
- `goruby.object.ObjectTest.testAddMethod` → `object.classes`
- `goruby.object.ObjectTest.testArrayPush` → `object.classes`
- `goruby.object.ObjectTest.testArrayUnshift` → `object.classes`
- `goruby.object.ObjectTest.testBasicObjectInitialize` → `object.classes`
- `goruby.object.ObjectTest.testBasicObjectMethodMissing` → `object.classes`
- `goruby.object.ObjectTest.testBooleanEq` → `object.classes`
- `goruby.object.ObjectTest.testBooleanHashKey` → `object.Boolean.hashKey`
- `goruby.object.ObjectTest.testBooleanNeq` → `object.classes`
- `goruby.object.ObjectTest.testClassClass` → `object.class.Class`
- `goruby.object.ObjectTest.testClassHashKey` → `object.class.hashKey`
- `goruby.object.ObjectTest.testClassInitialize` → `object.classes`
- `goruby.object.ObjectTest.testClassInspect` → `object.class.Inspect`
- `goruby.object.ObjectTest.testClassInstanceInspect` → `object.classInstance.Inspect`
- `goruby.object.ObjectTest.testClassMethods` → `object.classes`
- `goruby.object.ObjectTest.testClassNew` → `object.classes`
- `goruby.object.ObjectTest.testClassSuperClass` → `object.classes`
- `goruby.object.ObjectTest.testClassSuperclass` → `object.classes`
- `goruby.object.ObjectTest.testClassType` → `object.class.Type`
- `goruby.object.ObjectTest.testEnvStat` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentGet` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentSet` → `object.classes`
- `goruby.object.ObjectTest.testEnvironmentSetGlobal` → `object.classes`
- `goruby.object.ObjectTest.testExceptionClassException` → `object.classes`
- `goruby.object.ObjectTest.testExceptionException` → `object.classes`
- `goruby.object.ObjectTest.testExceptionInitialize` → `object.classes`
- `goruby.object.ObjectTest.testExceptionToS` → `object.classes`
- `goruby.object.ObjectTest.testExtractBlockFromArgs` → `object.classes`
- `goruby.object.ObjectTest.testFileDirname` → `object.classes`
- `goruby.object.ObjectTest.testFileExpandPath` → `object.classes`
- `goruby.object.ObjectTest.testFunctionCall` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[10]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[11]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[12]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[1]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[2]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[3]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[4]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[5]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[6]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[7]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[8]` → `object.classes`
- `goruby.object.ObjectTest.testGetMethods(String, boolean, MethodVisibility, boolean, List)[9]` → `object.classes`
- `goruby.object.ObjectTest.testHash` → `object.classes`
- `goruby.object.ObjectTest.testHashGet` → `object.String.hashKey`
- `goruby.object.ObjectTest.testHashMap` → `object.String.hashKey`
- `goruby.object.ObjectTest.testHashSet` → `object.Hash.Set`
- `goruby.object.ObjectTest.testIntegerAdd` → `object.classes`
- `goruby.object.ObjectTest.testIntegerDiv` → `object.classes`
- `goruby.object.ObjectTest.testIntegerEq` → `object.classes`
- `goruby.object.ObjectTest.testIntegerGt` → `object.classes`
- `goruby.object.ObjectTest.testIntegerGte` → `object.classes`
- `goruby.object.ObjectTest.testIntegerHashKey` → `object.Integer.hashKey`
- `goruby.object.ObjectTest.testIntegerLt` → `object.classes`
- `goruby.object.ObjectTest.testIntegerLte` → `object.classes`
- `goruby.object.ObjectTest.testIntegerModulo` → `object.classes`
- `goruby.object.ObjectTest.testIntegerMul` → `object.classes`
- `goruby.object.ObjectTest.testIntegerNeq` → `object.classes`
- `goruby.object.ObjectTest.testIntegerSpaceship` → `object.classes`
- `goruby.object.ObjectTest.testIntegerSub` → `object.classes`
- `goruby.object.ObjectTest.testKernelBlockGiven` → `object.classes`
- `goruby.object.ObjectTest.testKernelClass` → `object.classes`
- `goruby.object.ObjectTest.testKernelExtend` → `object.classes`
- `goruby.object.ObjectTest.testKernelIsNil` → `object.classes`
- `goruby.object.ObjectTest.testKernelMethods` → `object.classes`
- `goruby.object.ObjectTest.testKernelRaise` → `object.classes`
- `goruby.object.ObjectTest.testKernelRequire` → `object.classes`
- `goruby.object.ObjectTest.testKernelTap` → `object.classes`
- `goruby.object.ObjectTest.testKernelToS` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardClone` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardGet` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardGetAll` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardSet` → `object.classes`
- `goruby.object.ObjectTest.testLocalVariableGuardUnset` → `object.classes`
- `goruby.object.ObjectTest.testModuleAncestors` → `object.classes`
- `goruby.object.ObjectTest.testModuleAppendFeatures` → `object.classes`
- `goruby.object.ObjectTest.testModuleHashKey` → `object.Module.hashKey`
- `goruby.object.ObjectTest.testModuleInclude` → `object.classes`
- `goruby.object.ObjectTest.testModuleIncludedModules` → `object.classes`
- `goruby.object.ObjectTest.testModuleInstanceMethods` → `object.classes`
- `goruby.object.ObjectTest.testModuleToS` → `object.classes`
- `goruby.object.ObjectTest.testNewClass` → `object.classes`
- `goruby.object.ObjectTest.testNilIsNil` → `object.classes`
- `goruby.object.ObjectTest.testProcCall` → `object.classes`
- `goruby.object.ObjectTest.testSend` → `object.classes`
- `goruby.object.ObjectTest.testStringAdd` → `object.classes`
- `goruby.object.ObjectTest.testStringHashKey` → `object.String.hashKey`
- `goruby.object.ObjectTest.testStringify` → `object.classes`
- `goruby.object.ObjectTest.testSymbolHashKey` → `object.Symbol.hashKey`
- `goruby.object.ObjectTest.testSymbolToS` → `object.classes`
- `goruby.object.ObjectTest.testWithArity` → `object.classes`
- `goruby.object.ObjectTest.testWithScopedLocalVariables` → `object.classes`
- `goruby.parser.ParserTest.exampleParseExpr` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.exampleParseFile` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignment(String, String, Class, Class)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testAssignmentOperator(String, String, Class, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockCapture(String, String, Expression, Throwable)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockExpressionParsing(String, List, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBlockParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testBooleanExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testCallExpressionParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testConditionalExpressionWithAlternative` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testContextCallExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testExceptionHandling` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionLiteralParsing` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testFunctionParameterParsing(String, String, List)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalAssignment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testGlobalExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testInstanceVariable` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIntegerLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOF` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testIsEOFInsteadOfNewline` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testKeyword__FILE__` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testNilExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[10]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[11]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[12]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[13]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[14]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[15]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[16]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[17]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[18]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[19]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[20]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[21]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[22]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[23]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[24]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[25]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[26]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[27]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[28]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[29]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[30]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[31]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[32]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[33]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[34]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[6]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[7]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[8]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testOperatorPrecedenceParsing(String, String)[9]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseComment` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseHash` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[3]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[4]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParseMultiAssignment(String, List, List)[5]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingArrayLiterals` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingClassExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingIndexExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingInfixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingModuleExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testParsingPrefixExpressions` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testReturnStatements` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testScopedIdentifierExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSelfExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testStringLiteralExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testSymbolExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testVariableExpression` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[1]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testWhileExpression(String, String)[2]` → `parser.integerLiteralReplacer`
- `goruby.parser.ParserTest.testYieldExpression` → `parser.integerLiteralReplacer`

### Breaks

- `interpreter.TestInterpretModules` · `object/module.go`: Inverting the eigenclass check makes Class() return moduleClass, so Methods().Get("foo")/Get("bar") fail in the module-evaluation and merge subtests. → **caught**
- `interpreter.TestInterpretModules` · `object/environment.go`: Changing the top-level self name makes the 'self after module definition' subtest's self.Name != "main" check fail. → **caught**
- `interpreter.TestInterpretModules` · `object/module.go`: Hardcoding Inspect() makes the nested-module subtest's module.Inspect() != "Bar" check fail. → **caught**
- `interpreter.TestModuleInEnv` · `interpreter/interpreter.go`: With a bare NewEnvironment the "$:" global is never set, so New's unchecked *object.Array assertion panics during the test's New() call and TestModuleInEnv fails. → **caught**
- `interpreter.TestModuleInEnv` · `object/environment.go`: New's lookup of "$:" now yields a String, so its unchecked `.(*object.Array)` assertion panics when the test calls New, failing TestModuleInEnv. → **caught**
- `interpreter.TestModuleInEnv` · `interpreter/interpreter.go`: New now returns a nil Interpreter, so the test's `interpreter.Interpret(...)` call panics and TestModuleInEnv fails. → **caught**

### CONVENTIONS.md changes

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -112,3 +112,4 @@
 - Expected `object.NIL` elements in a `@MethodSource` table are carried as `null` in a `List<Integer>` and turned into `Objects.NIL` inside the test body. `evaluated != object.NIL` / `!= tt.output` pointer checks -> `assertSame(Objects.NIL, ..)`. `t.Logf`+`t.Fail()` -> `fail`/`assert*`; `t.Fatalf`/`t.FailNow` -> `assertInstanceOf`/`assertTrue`/`fail` (+ `return`).
 - Go `env.Get(k)` ignoring `ok` -> `.orElse(null)`; checked with `ok` -> `assertTrue(isPresent())`. Maps of `name -> Function.String()` compare with `assertEquals` on `Map<String,String>`. Go raw string inputs keep exact whitespace as escaped one-line Java literals.
 - Tables in a plain loop that contain project objects (`NewException`, `NewModule`, `Objects.NIL`) are built inside the test body, never in providers/static fields.
+- Package `interpreter`: one class `src/test/java/goruby/interpreter/InterpreterTest.java` (own copies of `sub`, `Result`, `cause`, `deepEqual`). Go `i.Interpret("", input)` -> helper `interpret(i, input)` returning `Result<RubyObject>`; it catches only Ruby errors (`RubyObject` runtime exceptions) and `IllegalStateException`; the TODO stub error propagates, `IOException` is declared. Go `if err != nil { Fail }` -> `fail(..)`; a Go `panic(err)` -> call `i.interpret` directly. Errors compared with `reflect.DeepEqual(expected, errors.Cause(err))` -> `deepEqual(expected, cause(r.err()))`; compared by `.Error()` text -> `assertEquals` on `getMessage()` of the cause. `New()` -> `Interpreters.new_()`. Temp dirs (`ioutil.TempDir`) -> `Files.createTempDirectory`, removed in `finally`. Go `module.Class().Methods().Get(n)` -> `module.class_().methods().get(n).isPresent()`; `.Name` of `Self` -> public field `name`.

```
