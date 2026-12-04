# Conventions

## Build and layout

- **Tool:** Apache Maven 3.9.9 via the committed Maven Wrapper (`./mvnw`, script-only). It downloads Maven itself on first use; nothing needs to be installed globally.
- **Java:** 21 (`maven.compiler.release=21`).
- **Test framework:** JUnit Jupiter 5.11.4 (surefire 3.5.2).
- **Coordinates:** `goruby:goruby:1.0-SNAPSHOT`, single module.
- **Layout (standard Maven):**
  - `src/main/java/` – translated code, one Java package per Go package
  - `src/test/java/` – translated tests (added later)
  - `target/` – build output (git-ignored)
- **Commands (run from `translated/`):**
  - Compile: `./mvnw -B -q compile`
  - Test: `./mvnw -B test`
- `build.json` holds these commands for the pipeline. `.gitattributes` keeps `mvnw` with LF line endings.

## Skeleton conventions

- **Java package** = Go package name (`token` → `package token;`), under `src/main/java/<pkg>/`.
- **Package-level declarations** (consts, vars, funcs, init) go in one `final` class `<Pkg>Package` (e.g. `TokenPackage`) with a private constructor; one file per Go package-level holder, other types get their own file named after the type.
- **Marker**: `// go: <id>` on the line directly above each declaration (methods, fields, constants, static blocks included).
- **Names**: exported Go funcs/methods/fields → lowerCamelCase (`LookupIdent` → `lookupIdent`, `String` → `string`, so no clash with `toString`); all Go consts (exported or not) → UPPER_SNAKE (`literal_beg` → `LITERAL_BEG`, `MaxDepth` → `MAX_DEPTH`; names already UPPER_CASE stay unchanged); package vars → lowerCamelCase; unexported funcs/methods/fields keep their Go name; types keep their name. Go identifiers that are Java keywords/reserved get a trailing `_`.
- **Visibility**: exported → `public`; unexported → package-private (Go package scope = Java package scope).
- **Named scalar type** (`type T int`, or any other named bool/number/string type): use the primitive (`int`, `String`, …) everywhere; the Go type becomes a `final` utility class `T` with private constructor, its methods become `public static` methods taking the value as first parameter `(int tok)`. Reason: arbitrary values, arithmetic, zero value 0 and use as slice/map elements stay identical to Go.
- **iota constants**: `static final int` written as `PREV + 1` chains starting at `0`, so they stay compile-time constants and keep Go's values and order.
- **Struct** (value type): Java `record` with lowerCamelCase components in field order; gives value equality, hashing (map keys) and copy-by-value. Use a mutable class with explicit copy only if Go code assigns to the struct's fields. The record overrides `toString` to mirror Go's `%v` (`{f1 f2 ...}`, using `T.string` for fields of types with a String method).
- **Constructor funcs** (`NewX`) → `public static` method `newX` on the package class.
- **Package vars**: `static` non-final field with the Go zero value (nil map/slice → `null`); literal values filled in directly (via a private static builder when it needs indexed assignment). Go `[...]string{K: v}` → `String[]` sized max-index+1, unset entries are filled with the element's zero value (`""` for strings, `0`, `false`; reference elements stay `null`), so readers never see `null` where Go has a zero value.
- **Go `init()`**: private static method `init()` in the package class that throws `new Error("TODO: <pkg>.init")`, invoked from a `static { init(); }` block placed after all field declarations. `Error` (not `RuntimeException`) so Java does not wrap it in `ExceptionInInitializerError` and the message stays exact.
- **TODO bodies**: `throw new Error("TODO: <id>");` — nothing else in the body.
- **Return/bool/string**: `bool` → `boolean`, `string` → `String`, `int` → `int`.

### Added by package `ast`

- **Pointer structs** (rule for choosing: a Go struct is a *pointer struct* if `&T{…}`, `new(T)` or `*T` appears anywhere in the Go source; otherwise it is a value struct and follows the record rule above): `public final class` with public mutable fields in lowerCamelCase (unexported field → package-private), **no** `equals`/`hashCode` (identity, like Go pointer equality and pointer map keys). Reason: records would give value equality and immutability. Fields of struct-value type start at the Go zero value (`new Token(0, "", 0)`), strings `""`, numbers `0`, bool `false`; pointer/interface/slice/map fields stay `null`. Default no-arg constructor only.
- **`String()` on a type** → `string()`; additionally `toString()` returns `string()` (Go's fmt calls `String`).
- **Interfaces**: Java `interface`, methods lowerCamelCase; unexported interface → package-private interface; unexported methods that satisfy an interface stay Go-named but must be `public` (Java interface methods are public). Embedded interface → `extends`. Interface methods get no marker (no id); implementing methods do.
- **Type names clashing with `java.lang`** (`Boolean`, `String`, `Object`, …) get a trailing `_` (`Boolean_`); the marker keeps the Go id. Same trailing `_` for keyword-named fields/params (`Default` → `default_`).
- **Blank param `_`** → `ignored`.
- **Slices** → `java.util.List<T>`; nil slice → `null`. **Maps** → `java.util.Map<K,V>`; nil → `null`. Variadic `...T` → `T...`. `interface{}` → `Object`. `[]*T` → `List<T>`.
- **Named slice type with methods** → `final` class extending `ArrayList<Elem>` implementing the interfaces.
- **Named func type**: without methods → `@FunctionalInterface` interface with single method `invoke`; with methods → `final` class wrapping the function in field `f` (type from `java.util.function`: `Function`, `BiFunction`, `Predicate`, `BiPredicate`, `Supplier`, `Consumer`, … when one matches the signature; otherwise a `@FunctionalInterface` with single method `invoke`), constructor takes `f`. Anonymous `func(Node) bool` params → `Predicate<Node>`.
- **Multiple results**: `(T, bool)` comma-ok → `Optional<T>`; sole `error` result → `void`, failure thrown as unchecked exception.
- **Channels**: receive-only `<-chan T` → `java.util.Iterator<T>` (end of iteration = closed channel; `null` elements allowed); send-only or bidirectional chan T → `java.util.concurrent.BlockingQueue<T>`.
- **Go stdlib types** → Java stdlib counterpart when one exists (`io.Writer` → `java.io.Writer`, `*list.List` → `LinkedList`, `reflect.Value` → `Object`); otherwise an empty stub class in Java package `go.<import path with dots>` (`go/token.File` → `go.token.File`), with no marker.
- **Empty methods** (marker methods like `expressionNode() {}`) still get the `TODO` body.

### Added by package `lexer`

- **`rune`** → `int` (code point; keeps `-1` sentinels like `eof` and arithmetic); `byte` → `byte`. Reason: Java `char` is 16-bit and unsigned.
- **Go func named like a Java keyword** (`New`): keep the lowerCamel rule and append `_` (`new_`) — it is not `newLexer`, so every package's `New` is uniformly `new_` on its package class.
- **Package var holding a function** (`var X = f`): static non-final field of the matching functional interface, initialised with a method reference `Pkg::f` (no logic runs).
- **Channel `chan T`** (see ast rule for the receive-only form; send-only or bidirectional → `BlockingQueue<T>`) as a field: `null` until `make` is translated (Go nil channel); `make(chan T, n)` → `new ArrayBlockingQueue<>(n)` (capacity 0 → `SynchronousQueue`).
- **Printf-style funcs** (`errorf(format, args ...interface{})`) → `(String format, Object... args)`.
- **Go strings and byte offsets**: `string` is always `String`. `len(s)`, `s[i:j]`, indices and positions derived from them (e.g. token `Pos`) count UTF-16 chars, not UTF-8 bytes; decoding a rune (`utf8.DecodeRuneInString`) → `s.codePointAt(i)` with width `Character.charCount(cp)`. This is the one accepted deviation from Go for non-ASCII input; do not invent per-case byte handling.

### Added by package `parser`

- **Blank `_` package var/const**: private static field `_blank<line>` (Go source line), zero value (`null`/`0`); for `_ int = iota` it is `0` and starts the `PREV + 1` chain. Reason: Java has no blank identifier, the marker needs a field.
- **`error` as a value** (field, param, slice element, variadic) → `Throwable`; **a type implementing `error`** → `final class … extends RuntimeException` with `error()` method (Go `Error`) and `toString()` returning `error()`. Reason: unchecked, identity semantics like Go error pointers.
- **`(T, error)` results** → `T`; failure thrown as unchecked exception (extends the ast rule for sole `error`). **`(A, B, bool)`** → `Optional<Map.Entry<A, B>>`.
- **Unsigned ints** (`uint`, `uint32`) → signed `int` (`uint64` → `long`); the named type still becomes a utility class (`Mode`), flag consts `1 << iota` → `1 << 0`, `1 << 1`, … . Reason: same width, no unsigned type in Java.
- **`go/token.Pos`** → `int`; `go/token.Position`, `FileSet`, `File` → stub classes in `go.token`.
- **Third-party packages** (`github.com/pkg/errors`): no stub unless a signature needs the type; calls are inside TODO bodies.
- **Go `[]byte`** → `byte[]`; `src interface{}` → `Object`.
- **Literal package maps/slices** → immutable `Map.of`/`Map.ofEntries`/`List.of` (never mutated in the Go source); otherwise a mutable field with a TODO builder.
- **Unexported type with exported methods** (`parser.ParseProgram`) → type package-private, methods `public`, lowerCamelCase (`parseProgram`, `errors()`).
- **Package var whose initializer runs logic** (a function/method call such as `strings.NewReplacer(...)`, `make` with computed size, …; not a literal): the field is initialised by a private static method `build<VarName>()` whose body is `throw new Error("TODO: <id>")`, so loading the package class fails loudly (like `init`, as an `Error`). Field type = closest Java type (`UnaryOperator<String>` for a replacer). The var's marker stays on the field.
- **Map index `m[k]`** on a missing key yields the zero value of the element type in Go: translate as `getOrDefault(k, zero)`, never a bare `get` that can return `null` (and unbox-NPE).

### Added by package `object`

- **Name collisions get a trailing `_`**, applied to the *unexported* side: (a) Java keyword (`class` → `class_`, method `Class()` → `class_()`, param `class` → `class_`); (b) exported name lowerCamel-ed equals an unexported name in the same scope (`NewClass`→`newClass`, unexported `newClass`→`newClass_`; `Clone`→`clone`, unexported `clone`→`clone_`); (c) two types/files differing only in case (`environment` vs `Environment` → `environment_`, also `callContext_`, `methodSet_`, `envEntryInfo_`; Maven/Windows need case-distinct files). Reason: one mechanical rule, Java overloading is not used to separate Go names. Type clashes with `java.lang` (`String`, `Object`, `Integer`, `Boolean`, `Exception`, `Module`) → `String_`, … as in `ast`.
- **All-caps identifiers** (`TRUE`, `NIL`) keep their name for vars/funcs too (the lowerCamel rule applies only to mixed-case names).
- **Several `init()`**: private static method `init_<file stem>()` (`init_basic_object`), body `throw new Error("TODO: <id>")` with the full id (`object.init#object/array.go:16`); the single `static {}` block calls them in Go order (file name order, then source order). Supersedes the `TODO: <pkg>.init` text for such packages.
- **Package var order = Go initialization order** (dependency-sorted over the whole package, computed with `go/types` `Info.InitOrder`), not source order; fields are declared in that order so Java static init matches. Consts come first.
- **Var initialiser kinds**: empty map/slice literal → `new HashMap<>()` (mutable; Go maps stay mutable); `&T{}` of a field-less struct → `new T()`; func literal → lambda throwing `TODO: <id>`; struct literal whose field values are all literals/constants (`&Boolean{Value: true}`) → `build<VarName>()` that really constructs it and sets the fields (data, like the `token.tokens` table); anything else (calls, field values that are other vars/calls, populated maps handed to mutating code) → `build<VarName>()` throwing `TODO: <id>`.
- **Embedded field** (`struct { Environment; … }`): public field named lowerCamel of the type (`environment`, `rubyObject`), and the Java class `implements` the same interfaces Go's method set satisfies. Promoted methods that are not shadowed are real one-line forwarders to the field (no marker, no TODO: they are decided by the frame, and type switches/instanceof depend on them). Shadowed ones are the type's own marked methods.
- **Blank `_` struct field** (uniqueness padding): omitted; a comment says so. Java objects are always distinct.
- **Struct choice** continues the `ast` rule; `hashKey`, `hashPair` are value structs → package-private records (`hashKey(String type, long value)`; `uint64` → `long`, printed unsigned).
- **Go interface embedding `error`**: the Java interface declares `String error()`. Types implementing `error` *and* another interface (exceptions here) `extends RuntimeException implements RubyObject, exception`, `toString()` returns `error()`.
- **Interface methods with comma-ok** (`Get(k) (v, bool)`) → `Optional<V>` (also `EnvStat`). A `nil` stored value cannot be told from absent — accepted.
- **Multiple results the caller reads even when `ok` is false, or two plain values** (`extractBlockFromArgs`, `separateDefaultParams`): package-private record `<funcName>Result` with components `v0, v1, …` in order (named Go results keep their names). Reason: Optional would drop the values Go returns on failure.
- **Anonymous func types without a `java.util.function` match** (variadic, …): package-private `@FunctionalInterface` named by role + `Func` (`BuilderFunc`, `MethodFunc`), single method `invoke`; reuse one interface per distinct signature. Matching ones use `BiFunction` etc.
- **Go `New` method** (`RubyClass.New`) → `new_` (as the func rule); `Error()` → `error()`; `Class()` → `class_()`.
- **Dependent-package types** are referenced fully qualified (`ast.Node`, `ast.BlockStatement`, `ast.FunctionParameter`) — `object.FunctionParameter` shares the name with `ast.FunctionParameter`, so no imports of them.
- **Go `%p` / pointer identity**: pointer structs keep Java identity (`==`, no `equals`/`hashCode`); `value == obj` on interfaces → `==`.

### Added by package `evaluator`

- **Identifiers with a leading underscore** (`_runtime`) are valid Java names and are kept unchanged (only a bare `_` is replaced, see the blank-identifier rules).
- **Value struct with a `String` method** (`frame`): record whose `toString()` returns `string()` (the `String` method wins over the `{f1 f2}` default).
- **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule; the field may share the class's name.
- Everything else in this package is covered by the earlier rules (pointer structs, `error` types, named slices implementing interfaces, sole-`error` results → `void`, exported/unexported function visibility).

### Added by package `main`

- **`func main()`** → `public static void main(String[] args)` on `MainPackage`; the Go command-line args come from `args` (what `flag.Args()`/`os.Args[1:]` read). Reason: the Java entry point signature.
- **Java package of a Go package** = its path relative to the module root with `/` → `.` (`token` → `token`, `cmd/girb` → `cmd.girb`, class `GirbPackage` named after the last path element); the root Go `main` package is Java package `main`. Marker ids keep the id's own spelling (`// go: ..name` for the root package, `// go: cmd/girb.main` for nested ones).
- **Zero value of a named slice type with methods** (package var, struct field, local): a non-null empty instance (`new multiString()`), not `null`, because Go methods work on a nil slice and `&v` of such a var is always valid; the instance itself plays the pointer. Plain slices (`[]T`) stay `null`/`List` as before. This is the exception to the "nil slice → `null`" rule.
- **Pointer-receiver method on a named slice type** (`func (m *multiString) Set`) mutates the instance itself (`this.add(...)`, `this.clear()`); the Java method returns `void` where Go has a sole `error` result.

### Added by package `repl`

- **`io.EOF`** → `java.io.UncheckedIOException` whose cause is a `java.io.EOFException`; a Go `(string, error)` reader method stays `String` and throws it. Callers compare with `err == io.EOF` by checking that cause. Reason: keeps the unchecked `(T, error)` rule and keeps EOF distinguishable from other errors.
- **Named func type with methods that satisfies an interface** (`PromptFunc`) → the wrapper class from the `ast` rule additionally `implements` that interface; the method is the marked override.
- **Cross-package access in code**: a project class from another Java package is referenced in method bodies only through an `import` of the class (`import interpreter.InterpreterPackage;` then `InterpreterPackage.new_()`), never as a package-qualified expression (`interpreter.InterpreterPackage.new_()`). Reason: a field, parameter or local named like a Go package (`interpreter`, `object`, `token`) obscures the package name in Java expressions. Qualified names in type positions (field/parameter types) are fine.

### Added by package `cmd/girb`

- **Third-party stubs** (`github.com/goruby/readline`): classes in `go.<import path with dots>` (`go.github.com.goruby.readline.Instance`) with only the methods the frame's forwarders need; their bodies throw `new Error("TODO: stub <Type>.<Method>")`, no marker.
- **A type used as `io.Writer`** (here via an embedded writer) `extends java.io.Writer` and implements `write(char[], int, int)`, `flush()`, `close()` (forwarders when promoted from an embedded field, otherwise TODO bodies).

## Tests

- **Location/naming:** `src/test/java/<java package>/<Pkg>Test.java` (`ast.AstTest`), one package-private class per Go package (several Go test files of a package go into it), in the *same Java package* as the code so package-private declarations are reachable. Test methods keep the Go test function name exactly (`TestString`, `Test_Equal`), not lowerCamel-ed. Marker `// go: <pkg>.<TestName>` directly above the annotation of each test (and helper).
- **Sub-cases:** `t.Run(name, …)` and table cases → `@TestFactory` returning `Stream<DynamicTest>`, one `dynamicTest(<Go name/desc>, …)` per case, same order, same names. Tables are a private `record` (`EqualCase`) whose node fields are `Supplier`s, so building a case (which may call stubs) fails inside its own dynamic test. Tests without sub-cases use `@Test`.
- **Assertions:** JUnit `Assertions`; Go `t.Errorf(...)` + continue → assert (fail on first mismatch is fine). Exact values with `assertEquals(expected, actual)`.
- **Go composite literals** of pointer structs → small private static builder helpers in the test class (`intLit`, `ident`, `exprStmt`, …) setting public fields; slices of interfaces use `ArrayList` (so `nil` elements are allowed).
- **`reflect.DeepEqual` on pointer structs/slices/lists:** private `deepEqual` helper (reflection over all non-static fields, lists elementwise with equal size, `null` ≠ non-null, same class required, other values via `equals`); `assertDeepEqual`. Never `assertSame` unless Go compares pointers (`==`).
- **Comma-ok results** (`Optional`): `ok == false` → `assertTrue(opt.isEmpty())`; `ok == true` → `assertTrue(opt.isPresent())` then compare `opt.get()`.
- **Pointer identity** (`Contains` "not the same pointer"): construct a distinct equal object; rely on identity (no `equals` on pointer structs).
- Never catch or expect the `TODO:` errors.
- **Token-stream tests (lexer):** a Go table of `{type, literal}` checked in a loop with `t.Fail` → private `record Case(int expectedType, String expectedLiteral)` array and a loop asserting type and literal with `assertEquals`, ending the test on the first mismatch. Multi-line Go raw-string inputs are built with `String.join("\n", "line", …)` (explicit `\t`, backslashes escaped), never a text block (keeps tabs and trailing whitespace exact). `t.FailNow` on a premature end → `assertTrue(lexer.hasNext(), …)`.
- **Nested `t.Run`** → `dynamicContainer(name, Stream<DynamicTest>)` inside a `@TestFactory` returning `Stream<DynamicNode>` (`Stream.<DynamicNode>of(…)`). A loop over a table *without* `t.Run` stays one `@Test` (or one dynamic test) with a `for` loop that ends the test at the first mismatch; only `t.Run` makes cases. Local `record Case(…)` inside the test method is fine; node-valued fields stay `Supplier`s. Empty `t.Run` bodies (check nothing) are left out with a comment; `t.Skip` → `assumeTrue(false, reason)`.
- **Helpers returning `bool` after `t.Errorf`** (`testIdentifier`, `testInfixExpression`, …): `fail(…)` immediately (Java cannot continue after a failed assertion; pass/fail is the same), and `return false` only where Go merely `t.Logf`s and returns false (`testHashLiteral`, `testArrayLiteral` content mismatch): there the Java helper must **not** fail, and callers keep `if (!helper(…)) return;` exactly as in Go. Likewise a Go `t.Logf` without `t.Fail` is only logged (`System.out`), never asserted — asserting would be stricter than the original and can fail on correct code.
- **`(T, error)` helpers** (`parseSource`, `parseExpression`): a record `Parsed(program, err)` / `ParsedExpr(expr, err)`; the translated call throws, so the helper catches **only** `Errors` (never `Error`/`TODO` stubs, never other exceptions) and returns it in `err`; `checkParserErrors(err)` fails if `err != null`. A call whose error is only checked for failure (`ParseFile` → `checkParserErrors`) is called directly and lets the exception fail the test.
- **Go `len(s)` / `range s` of a possibly nil slice**: helpers `len(List)` (null → 0) and `orEmpty(List)`. `reflect.DeepEqual` on `[]string`/maps → `assertEquals` of `List`/`Map` (nil `null` vs empty list stays different: keep Go's nil-vs-empty in expected values). `reflect.TypeOf(x) == reflect.TypeOf(&T{})` → `assertEquals(T.class, typeOf(x))` with `typeOf(null) == null`. Type assertion `x.(*T)` → `assertInstanceOf(T.class, x)` (null fails like Go's `!ok`); `%T` only in messages (`getClass().getSimpleName()`).
- **Assertion messages** that call project code (`toString`/`string()`) are lazy (`Supplier`) so a passing assertion never runs them.
- **`interface{}` expected values** (`testLiteralExpression(exp, expected)`): `Object` with Go's type switch as `instanceof` chain: `Integer`/`Long` (Go `int`/`int64`), `String` (":" prefix = symbol), `Boolean`, `Map<String,String>`, `List<String>`, `null` (Go `nil`: always true, checks nothing — keep it). A small `record infix(Object left, String operator, Object right)` mirrors the Go struct.
- **`github.com/pkg/errors` in tests**: `errors.New`/`fmt.Errorf(msg)` → `new RuntimeException(msg)`; `errors.Wrap(e, msg)` → `new RuntimeException(msg, e)`; `errors.WithStack(e)` → `new RuntimeException(e)`; `errors.Cause(e)` → follow `getCause()` to the innermost. `err.Error()` on any of these → helper `errorString(Throwable)` (`Errors.error()` / `unexpectedTokenError.error()`, else `getMessage()`). `reflect.DeepEqual(err1, err2)` on plain errors → same class, same message, equal causes (`errorsDeepEqual`).
- **Go `TestMain` / flags**: a package-private static helper `TestMain()` (marker kept, not a test) reading the system property of the same name as the flag (`parser.mode`), called lazily by the parse helpers; the flag's variable is a static field (`parseMode`).
- **`Example…` functions**: one `@Test` named like the Go function; stdout is collected in a `StringBuilder` and compared (`strip()`ed, like Go) with the `// output:` text; Go `%T` of an AST node → `"*ast." + getClass().getSimpleName()`.
- **Shared prelude helpers** with no Go counterpart (`singleExprStmt`, `firstExprStmt`, `singleCall`, AST builders `ident`, `list`, …) carry no marker.

### Added by package `object` (tests)

- **One class** `src/test/java/object/ObjectTest.java` (`class ObjectTest`) for all Go test files of the package, in file-name order; the shared helpers (`Result`/`call`, `deepEqual`/`assertDeepEqual`, builders `integer`, `str`, `sym`, `bool`, `arrayOf`, `callContext`, and the Go helpers `mustCall`, `checkError`, `checkResult`, `toString`, `testRubyObject`) sit at the top.
- **`(T, error)` calls** (the translated call returns `T` and throws on error): `Result r = call(() -> f(…))`, then `r.result()` / `r.err()` (`err == null` ⇔ Go `err == nil`). `call` catches **only** `RuntimeException` (the translated Go errors), never `Error`, so stubs still fail the test. When Go uses `mustCall(f())`/panics on error, or ignores the error but only needs the value, call directly (`mustCall(f())`): an error then fails the test just as the panic would. When Go reads `result, _ := f()` and the call may fail, use `call` (result is `null` on error).
- **Go `nil`** (`RubyObject`, `error`, `Environment`) → `null`. Go `error` values → `Throwable`: expected errors are built with the real constructors (`ObjectPackage.newZeroDivisionError()`, …); `fmt.Errorf("x")`/`errors.New("x")` → `new RuntimeException("x")`; an eval/method func literal `return nil, err` → `throw err` (as `RuntimeException`), `return x, nil` → `return x`, `return nil, nil` → `return null`.
- **`reflect.DeepEqual`** → `deepEqual`/`assertDeepEqual` (same class, all declared instance fields recursively up the hierarchy, lists/maps elementwise whatever the concrete collection class, `Optional`, arrays, cycles allowed, boxed values/`String` by `equals`, errors by class + fields (`java.*` throwables by message + cause), lambdas never equal unless identical, as in Go). `checkError`/`checkResult` use it. Pointer equality (`==`, `assertNotSame`/`assertSame`) only where Go compares pointers. A Go `t.Logf` + `t.Fail()` → fail with the same text.
- **Go literals** `&Integer{Value: 1}`, `&String{"x"}`, `&Symbol{…}`, `&Boolean{…}`, `&Array{Elements: …}` → the `integer`, `str`, `sym`, `bool`, `arrayOf` helpers (they do not call project code); `NewInteger(1)`, `NewArray(...)`, `TRUE`, `NIL` → the real `ObjectPackage.newInteger(1)`, `ObjectPackage.newArray(...)`, `ObjectPackage.TRUE`, … . Other pointer-struct literals (`&Function{…}`, `&Proc{…}`, `&Self{…}`, `&Hash{}`, `&callContext{…}`) → `new T()` + field assignments inline (or the `callContext(env, eval, receiver)` helper). Unexported Go package vars/funcs are reached as package-private statics of `ObjectPackage` (`ObjectPackage.objectClass`, `ObjectPackage.integerAdd(ctx, args)`).
- **Closures that assign a captured Go variable** (`var actualEvalNode ast.Node` set inside `eval`) → a one-element array holder (`Object[] holder = new Object[1]`) or `AtomicReference`; Go `nil` initial value = `null`.
- **Go `ok` checks with `t.FailNow()`** (`actual, ok := env.Get(k); if !ok {FailNow}`) → `assertTrue(opt.isPresent(), …)` then compare `opt.get()`; `ok` expected false → `assertTrue(opt.isEmpty())`.
- **Table tests without `t.Run`** → one `@Test` with a loop over a local `record Case`; **with `t.Run`** → `@TestFactory` with one `dynamicTest(<Go name>, …)` per case (see above), nested `t.Run` → `dynamicContainer`. Cases whose inputs call project code are built inside the dynamic test (`Supplier`s), never when the table is declared.
- **Go `map[string]RubyMethod{…}`** literals → `Map<String, RubyMethod>` (`new HashMap<>()` + `put`, or `Map.of` when never mutated); Go func literals of type `MethodFunc` → lambdas `(context, args) -> …` (`args` is `RubyObject[]`).
- **Helper classes/names** that exist only inside one group of tests must start with a prefix naming the Go test file (`class_…`, `kernel_…`) so every helper is unique in the single class.
- **Go `%p` of a pointer in an expected string**: Java has no addresses. Where the Go test formats the *same* object it inspects (`#<Module:%p>`), expected text is `"0x" + Long.toHexString(System.identityHashCode(obj))` (helpers `module_pointer`/`kernel_pointer`), so the implementation must format identity the same way; where the object is created inside the code under test (`TestClassInstanceInspect`), match with the regex `0x[0-9a-fA-F]+`.
- **Fixture files** that Go tests read from `./fixtures` (`kernelRequire`) are (re)created by the test under the working directory (`kernel_fixtures()`) with the original contents before the call.
- **Static-init failures:** after the first test hits the failing `ObjectPackage` static initialiser, later tests show `NoClassDefFoundError`; this comes from the skeleton, not the tests.

### Added by package `evaluator` (tests)

- **One class** `src/test/java/evaluator/EvaluatorTest.java` (`class EvaluatorTest`); test methods keep the Go names (`TestKeyword__File__`), helpers carry `// go: evaluator.<helper>`.
- **`testEval(input, context...)`** (`(RubyObject, error)`) → `record Evaluated(obj, err)`; it catches **only** `RuntimeException` (a parse failure becomes `ObjectPackage.newSyntaxError(e)` like Go), never `Error`/TODO stubs. `checkError(Throwable)` fails when `err != null`. Direct calls of `(T, error)` functions (`ParseFile`, `Eval` in `TestKeyword__File__`) are not wrapped: a thrown error fails the test.
- **`errors.Cause(err)`** → helper `errorsCause`: follows `stackError.cause()` / `getCause()` to the innermost (null stays null). `.(object.RubyObject)` on it → `assertInstanceOf(RubyObject.class, …)`.
- **Table loops without `t.Run`** → one `@Test` with a local `record Case` and a `for` loop; **with `t.Run`** → `@TestFactory` (`Stream<DynamicTest>`, or `Stream<DynamicNode>` with `dynamicContainer` when `t.Run` nests). A `t.Run` whose body loops is one dynamic test with the loop inside. Tables built inside a dynamic test body may call project code directly; tables of a `@TestFactory` whose cases are named by `t.Run` use `Supplier`s for project-code values.
- **`interface{}` expected values** (`testObject`): `Integer`/`Long` (Go `int`/`int64`), `String` (":" prefix = symbol), `Boolean`, `Map<String,String>`, `List<String>`, `null` (always true). `tt.expected.(int)` → `instanceof Integer`, else nil check.
- **Helpers returning `bool`** (`testIntegerObject`, …): assert/fail immediately and return `true`; Go `t.Errorf` + `return false` is not needed since the test already ended.
- **Pointer comparison** (`evaluated != tt.output`, `obj != object.NIL`) → `!=` on the objects; `reflect.DeepEqual` → local `deepEqual` (same semantics as in `ObjectTest`); methods maps → `Map<String,String>` built from `Function.string()`.
- **Go `env.Get(k)` ignored ok** (`self, _ := env.Get("self")`) → `.orElse(null)` (Go would panic on nil use); checked ok → `assertTrue(opt.isPresent())`. `mustGet(obj, ok)` → `mustGet(Optional)` throwing `IllegalStateException`.
- **Go raw strings** keep tabs/newlines exactly as explicit `\t`/`\n` escapes in ordinary Java strings.

### Added by package `interpreter` (tests)

- **One class** `src/test/java/interpreter/InterpreterTest.java` (`class InterpreterTest`) for all Go test files (internal and external `interpreter_test`); test methods keep Go names, with `// go: interpreter.<Name>` above.
- **`Interpret` results:** `record Result(RubyObject result, RuntimeException err)` via `call(Supplier)` (catches only `RuntimeException`, never `Error`/TODO). `interpretOk(input)` = New + Interpret that fails on an error (Go "Expected no error"). Go `panic(err)` → call directly. `Interpret("", input)` passes the Go string as `String`.
- **`errors.Cause(err)`** → `errorsCause` (follows `getCause()` to the innermost); `Cause(err).Error()` → `errorString` (`NameError.error()`, else `getMessage()`); `reflect.DeepEqual(expectedErr, Cause(err))` → `assertDeepEqual` (copy of the `object` tests' `deepEqual`; a null `err` fails).
- **Class/module checks:** `evaluated.(*object.Module)` → `assertInstanceOf(Module_.class, …)`; `object.RubyClassObject` → `assertInstanceOf(RubyClassObject.class, …)`; `.Methods().Get("x")` ok → `assertTrue(….get("x").isPresent())`.
- **Temp files:** a Go test that creates a temp dir once for all `t.Run`s creates and removes its own temp dir inside each dynamic test (dynamic tests run after the factory returns).
- **Go raw strings** are `String.join("\n", …)` with explicit `\t` (exact whitespace preserved).
