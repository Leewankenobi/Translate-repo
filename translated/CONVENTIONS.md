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
