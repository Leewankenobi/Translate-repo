// graphdump reads a Go project (GOPATH layout) with Go's own parser and type
// checker and prints its declarations and dependencies as JSON on stdout.
//
// Usage (GOPATH and GO111MODULE=off must be set by the caller):
//
//	go run main.go <project_dir> <import_path>
//
// It uses only the standard library. Every edge carries evidence: a file, a
// 1-based line and a piece of text that literally appears on that line.
package main

import (
	"encoding/json"
	"fmt"
	"go/ast"
	"go/build"
	"go/importer"
	"go/parser"
	"go/token"
	"go/types"
	"os"
	"path/filepath"
	"sort"
	"strings"
)

type Evidence struct {
	File string `json:"file"`
	Line int    `json:"line"`
	Text string `json:"text"`
}

type Node struct {
	ID        string `json:"id"`
	Kind      string `json:"kind"`
	Package   string `json:"package"`
	File      string `json:"file"`
	Line      int    `json:"line"`
	EndLine   int    `json:"end_line"`
	Loc       int    `json:"loc"`
	Test      bool   `json:"test"`
	Receiver  string `json:"receiver,omitempty"`
	Signature string `json:"signature,omitempty"`
	// lines holding the body's statements (funcs/methods with a non-empty body)
	BodyLine    int `json:"body_line,omitempty"`
	BodyEndLine int `json:"body_end_line,omitempty"`
	// code that runs on its own when the package is loaded (Go: func init)
	Setup bool `json:"setup,omitempty"`
	// packages: import paths from outside the project (standard library and
	// third-party), imported by the package's non-test files
	ExternalImports []string `json:"external_imports,omitempty"`

	key string // position of the declared name: "file:line:col"
}

type Edge struct {
	From     string   `json:"from"`
	To       string   `json:"to"`
	Kind     string   `json:"kind"`
	Evidence Evidence `json:"evidence"`
}

// pkgInfo is one directory of the project.
type pkgInfo struct {
	rel        string // directory relative to the root, "." for the root
	importPath string
	dir        string
	bp         *build.Package // nil if the directory has no buildable files
	files      map[string]*ast.File
}

// declaration in the AST, tied to the node(s) it produces.
type decl struct {
	nodes []*Node
	root  ast.Node   // what to walk for references
	embed []ast.Expr // embedded field / interface types (for "embeds" edges)
}

var (
	fset     = token.NewFileSet()
	root     string
	nodes    []*Node
	byKey    = map[string]*Node{}   // declared-name position -> node
	byFile   = map[string][]*Node{} // file -> nodes (for "inside which type" lookups)
	edges    = map[[3]string]Edge{}
	typeErrs int
)

func main() {
	if len(os.Args) != 3 {
		fmt.Fprintln(os.Stderr, "usage: graphdump <project_dir> <import_path>")
		os.Exit(2)
	}
	var err error
	root, err = filepath.Abs(os.Args[1])
	check(err)
	importPath := os.Args[2]

	pkgs := findPackages(importPath)
	decls := map[*pkgInfo]map[string][]decl{} // pkg -> file -> decls
	for _, p := range pkgs {
		decls[p] = collectNodes(p)
	}
	assignIDs()

	imp := importer.ForCompiler(fset, "source", nil).(types.ImporterFrom)
	for _, p := range pkgs {
		if p.bp == nil {
			continue
		}
		importEdges(p)
		// Package files + in-package test files are checked together; the
		// external _test package is checked on its own.
		typeCheck(p, imp, append(append([]string{}, p.bp.GoFiles...), p.bp.TestGoFiles...), decls[p])
		if len(p.bp.XTestGoFiles) > 0 {
			typeCheck(p, imp, p.bp.XTestGoFiles, decls[p])
		}
	}
	implementsEdges(pkgs, imp)

	if typeErrs > 0 {
		fmt.Fprintf(os.Stderr, "graphdump: %d type errors (ignored; edges may be incomplete)\n", typeErrs)
	}
	out := struct {
		Nodes []*Node `json:"nodes"`
		Edges []Edge  `json:"edges"`
	}{nodes, sortedEdges()}
	sort.Slice(out.Nodes, func(i, j int) bool { return out.Nodes[i].ID < out.Nodes[j].ID })
	enc := json.NewEncoder(os.Stdout)
	check(enc.Encode(out))
}

func check(err error) {
	if err != nil {
		fmt.Fprintln(os.Stderr, "graphdump:", err)
		os.Exit(1)
	}
}

// ------------------------------------------------------------- packages --

func findPackages(importPath string) []*pkgInfo {
	var pkgs []*pkgInfo
	err := filepath.WalkDir(root, func(path string, d os.DirEntry, err error) error {
		if err != nil {
			return err
		}
		if !d.IsDir() {
			return nil
		}
		name := d.Name()
		if path != root && (name == "vendor" || name == "testdata" ||
			strings.HasPrefix(name, ".") || strings.HasPrefix(name, "_")) {
			return filepath.SkipDir
		}
		goFiles, _ := filepath.Glob(filepath.Join(path, "*.go"))
		if len(goFiles) == 0 {
			return nil
		}
		rel, _ := filepath.Rel(root, path)
		rel = filepath.ToSlash(rel)
		p := &pkgInfo{rel: rel, dir: path, importPath: importPath, files: map[string]*ast.File{}}
		if rel != "." {
			p.importPath = importPath + "/" + rel
		}
		if bp, err := build.Default.ImportDir(path, 0); err == nil {
			p.bp = bp
		}
		sort.Strings(goFiles)
		for _, f := range goFiles {
			af, err := parser.ParseFile(fset, f, nil, parser.ParseComments)
			check(err)
			p.files[filepath.Base(f)] = af
		}
		pkgs = append(pkgs, p)
		return nil
	})
	check(err)
	sort.Slice(pkgs, func(i, j int) bool { return pkgs[i].rel < pkgs[j].rel })
	return pkgs
}

func relFile(pos token.Pos) string {
	r, err := filepath.Rel(root, fset.Position(pos).Filename)
	if err != nil {
		return ""
	}
	return filepath.ToSlash(r)
}

func posKey(pos token.Pos) string {
	p := fset.Position(pos)
	return fmt.Sprintf("%s:%d:%d", relFile(pos), p.Line, p.Column)
}

func line(pos token.Pos) int { return fset.Position(pos).Line }

// ---------------------------------------------------------------- nodes --

func collectNodes(p *pkgInfo) map[string][]decl {
	out := map[string][]decl{}
	loc := 0
	names := make([]string, 0, len(p.files))
	for n := range p.files {
		names = append(names, n)
	}
	sort.Strings(names)
	for _, fname := range names {
		f := p.files[fname]
		test := strings.HasSuffix(fname, "_test.go")
		if !test {
			loc += fset.File(f.Pos()).LineCount()
		}
		add := func(kind, name string, nameID *ast.Ident, from, to token.Pos) *Node {
			n := &Node{Kind: kind, Package: p.rel, File: relFile(f.Pos()),
				Line: line(from), EndLine: line(to), Test: test, ID: p.rel + "." + name,
				key: posKey(nameID.Pos())}
			n.Loc = n.EndLine - n.Line + 1
			nodes = append(nodes, n)
			byKey[n.key] = n
			byFile[n.File] = append(byFile[n.File], n)
			return n
		}
		for _, d := range f.Decls {
			switch d := d.(type) {
			case *ast.FuncDecl:
				name, kind, recv := d.Name.Name, "func", ""
				if d.Recv != nil && len(d.Recv.List) > 0 {
					recv, kind = receiverName(d.Recv.List[0].Type), "method"
					name = recv + "." + name
				}
				n := add(kind, name, d.Name, d.Pos(), d.End())
				n.Receiver = recv
				n.Setup = d.Recv == nil && d.Name.Name == "init"
				if d.Body != nil {
					lb, rb := line(d.Body.Lbrace), line(d.Body.Rbrace)
					if lb == rb { // one-line function: its line
						n.BodyLine, n.BodyEndLine = lb, rb
					} else if rb-lb >= 2 { // the lines between { and }
						n.BodyLine, n.BodyEndLine = lb+1, rb-1
					}
				}
				out[fname] = append(out[fname], decl{nodes: []*Node{n}, root: d})
			case *ast.GenDecl:
				if d.Tok == token.IMPORT {
					continue
				}
				grouped := d.Lparen.IsValid()
				for _, s := range d.Specs {
					from, to := d.Pos(), d.End()
					if grouped {
						from, to = s.Pos(), s.End()
					}
					switch s := s.(type) {
					case *ast.TypeSpec:
						n := add("type", s.Name.Name, s.Name, from, to)
						out[fname] = append(out[fname], decl{nodes: []*Node{n}, root: s.Type, embed: embedded(s.Type)})
					case *ast.ValueSpec:
						kind := "var"
						if d.Tok == token.CONST {
							kind = "const"
						}
						var ns []*Node
						for _, id := range s.Names {
							ns = append(ns, add(kind, id.Name, id, from, to))
						}
						var walk ast.Node = s
						out[fname] = append(out[fname], decl{nodes: ns, root: walk})
					}
				}
			}
		}
	}
	pn := &Node{ID: "pkg:" + p.rel, Kind: "package", Package: p.rel, File: p.rel, Loc: loc}
	nodes = append(nodes, pn)
	return out
}

func receiverName(e ast.Expr) string {
	for {
		switch t := e.(type) {
		case *ast.StarExpr:
			e = t.X
		case *ast.ParenExpr:
			e = t.X
		case *ast.IndexExpr:
			e = t.X
		case *ast.IndexListExpr:
			e = t.X
		case *ast.Ident:
			return t.Name
		default:
			return "?"
		}
	}
}

func embedded(t ast.Expr) []ast.Expr {
	var out []ast.Expr
	var fields *ast.FieldList
	switch t := t.(type) {
	case *ast.StructType:
		fields = t.Fields
	case *ast.InterfaceType:
		fields = t.Methods
	}
	if fields != nil {
		for _, f := range fields.List {
			if len(f.Names) == 0 {
				out = append(out, f.Type)
			}
		}
	}
	return out
}

// assignIDs makes clashing ids (init functions, blank vars, a test helper
// with the same name in package and external test package) unique.
func assignIDs() {
	count := map[string]int{}
	for _, n := range nodes {
		count[n.ID]++
	}
	for _, n := range nodes {
		if count[n.ID] > 1 && n.Kind != "package" {
			n.ID = fmt.Sprintf("%s#%s:%d", n.ID, n.File, n.Line)
		}
	}
}

// ---------------------------------------------------------------- edges --

func addEdge(from, to *Node, kind string, pos token.Pos, text string) {
	if from == nil || to == nil || from == to {
		return
	}
	k := [3]string{from.ID, to.ID, kind}
	ev := Evidence{File: relFile(pos), Line: line(pos), Text: text}
	if old, ok := edges[k]; ok && (old.Evidence.File < ev.File ||
		(old.Evidence.File == ev.File && old.Evidence.Line <= ev.Line)) {
		return // keep the first occurrence
	}
	edges[k] = Edge{From: from.ID, To: to.ID, Kind: kind, Evidence: ev}
}

func sortedEdges() []Edge {
	out := make([]Edge, 0, len(edges))
	for _, e := range edges {
		out = append(out, e)
	}
	sort.Slice(out, func(i, j int) bool {
		a, b := out[i], out[j]
		if a.From != b.From {
			return a.From < b.From
		}
		if a.To != b.To {
			return a.To < b.To
		}
		return a.Kind < b.Kind
	})
	return out
}

func pkgNode(rel string) *Node {
	for _, n := range nodes {
		if n.Kind == "package" && n.Package == rel {
			return n
		}
	}
	return nil
}

// importEdges: package -> internal package, from non-test files only (what
// `go list` reports as Imports). Imports from outside the project (standard
// library, third-party) become the package node's ExternalImports.
func importEdges(p *pkgInfo) {
	from := pkgNode(p.rel)
	prefix := strings.TrimSuffix(p.importPath, "/"+p.rel)
	if p.rel == "." {
		prefix = p.importPath
	}
	external := map[string]bool{}
	for _, fname := range append(append([]string{}, p.bp.GoFiles...), p.bp.CgoFiles...) {
		for _, is := range p.files[fname].Imports {
			path := strings.Trim(is.Path.Value, "\"`")
			if !strings.HasPrefix(path, prefix+"/") || strings.Contains(path, "/vendor/") {
				if path != "C" {
					external[path] = true
				}
				continue
			}
			addEdge(from, pkgNode(strings.TrimPrefix(path, prefix+"/")), "imports", is.Path.Pos(), is.Path.Value)
		}
	}
	for path := range external {
		from.ExternalImports = append(from.ExternalImports, path)
	}
	sort.Strings(from.ExternalImports)
}

// target maps a referenced object to the node it belongs to, and the edge kind.
func target(obj types.Object) (*Node, string) {
	if obj == nil || !obj.Pos().IsValid() {
		return nil, ""
	}
	switch o := obj.(type) {
	case *types.Func:
		if n := byKey[posKey(o.Pos())]; n != nil {
			return n, "calls"
		}
		// Interface method: depend on the interface type that declares it.
		return enclosingType(o.Pos()), "uses_type"
	case *types.TypeName:
		return byKey[posKey(o.Pos())], "uses_type"
	case *types.Const:
		return byKey[posKey(o.Pos())], "uses_value"
	case *types.Var:
		if o.IsField() {
			return enclosingType(o.Pos()), "uses_type"
		}
		return byKey[posKey(o.Pos())], "uses_value"
	}
	return nil, ""
}

func enclosingType(pos token.Pos) *Node {
	f, l := relFile(pos), line(pos)
	var best *Node
	for _, n := range byFile[f] {
		if n.Kind == "type" && n.Line <= l && l <= n.EndLine &&
			(best == nil || n.EndLine-n.Line < best.EndLine-best.Line) {
			best = n
		}
	}
	return best
}

func typeCheck(p *pkgInfo, imp types.ImporterFrom, fileNames []string, decls map[string][]decl) {
	var files []*ast.File
	for _, n := range fileNames {
		files = append(files, p.files[n])
	}
	info := &types.Info{
		Uses:  map[*ast.Ident]types.Object{},
		Defs:  map[*ast.Ident]types.Object{},
		Types: map[ast.Expr]types.TypeAndValue{},
	}
	conf := types.Config{
		Importer: imp,
		Error:    func(error) { typeErrs++ },
	}
	pkgPath := p.importPath
	if len(files) > 0 && strings.HasSuffix(files[0].Name.Name, "_test") {
		pkgPath += "_test"
	}
	tpkg, _ := conf.Check(pkgPath, fset, files, info)

	for _, n := range fileNames {
		for _, d := range decls[n] {
			embeds := map[*ast.Ident]bool{}
			for _, e := range d.embed {
				embeds[lastIdent(e)] = true
			}
			for _, from := range d.nodes {
				if from.Kind == "func" || from.Kind == "method" {
					if fd, ok := d.root.(*ast.FuncDecl); ok {
						if obj, ok := info.Defs[fd.Name].(*types.Func); ok {
							from.Signature = types.TypeString(obj.Type(), types.RelativeTo(tpkg))
						}
					}
				}
				ast.Inspect(d.root, func(x ast.Node) bool {
					id, ok := x.(*ast.Ident)
					if !ok {
						return true
					}
					to, kind := target(info.Uses[id])
					if embeds[id] {
						kind = "embeds"
					}
					addEdge(from, to, kind, id.Pos(), id.Name)
					return true
				})
			}
		}
	}
}

func lastIdent(e ast.Expr) *ast.Ident {
	for {
		switch t := e.(type) {
		case *ast.StarExpr:
			e = t.X
		case *ast.SelectorExpr:
			return t.Sel
		case *ast.IndexExpr:
			e = t.X
		case *ast.Ident:
			return t
		default:
			return nil
		}
	}
}

// implementsEdges: concrete type -> internal interface it satisfies (T or *T).
// Uses the importer's view of the non-test packages, so all types come from
// one consistent universe.
func implementsEdges(pkgs []*pkgInfo, imp types.ImporterFrom) {
	type named struct {
		node *Node
		t    types.Type
	}
	var concrete, ifaces []named
	for _, p := range pkgs {
		if p.bp == nil || len(p.bp.GoFiles) == 0 || p.bp.Name == "main" {
			continue
		}
		tp, err := imp.ImportFrom(p.importPath, p.dir, 0)
		if err != nil || tp == nil {
			continue
		}
		scope := tp.Scope()
		for _, name := range scope.Names() {
			tn, ok := scope.Lookup(name).(*types.TypeName)
			if !ok {
				continue
			}
			n := byKey[posKey(tn.Pos())]
			if n == nil {
				continue
			}
			if it, ok := tn.Type().Underlying().(*types.Interface); ok {
				if it.NumMethods() > 0 {
					ifaces = append(ifaces, named{n, it})
				}
			} else {
				concrete = append(concrete, named{n, tn.Type()})
			}
		}
	}
	for _, c := range concrete {
		for _, i := range ifaces {
			it := i.t.(*types.Interface)
			if types.Implements(c.t, it) || types.Implements(types.NewPointer(c.t), it) {
				name := c.node.ID[strings.LastIndex(c.node.ID, ".")+1:]
				name = strings.SplitN(name, "#", 2)[0]
				addEdgeAt(c.node, i.node, "implements", c.node.File, c.node.Line, name)
			}
		}
	}
}

func addEdgeAt(from, to *Node, kind, file string, ln int, text string) {
	if from == nil || to == nil || from == to {
		return
	}
	k := [3]string{from.ID, to.ID, kind}
	if _, ok := edges[k]; !ok {
		edges[k] = Edge{From: from.ID, To: to.ID, Kind: kind, Evidence: Evidence{File: file, Line: ln, Text: text}}
	}
}
