package ast;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Package-level declarations of Go package ast. */
public final class AstPackage {
    private AstPackage() {}

    // go: ast.IsLiteral
    public static boolean isLiteral(Node n) {
        return n instanceof literal;
    }

    // go: ast.Equal
    public static boolean equal(Node a, Node b) {
        if (a == b) {
            return true;
        }
        // reflect.DeepEqual(a, b) is not needed: structurally equal nodes have the same type and
        // the same string form, so the checks below give the same answer.
        if (a == null || b == null || a.getClass() != b.getClass()) {
            return false;
        }

        if (a instanceof literal) {
            return a.string().equals(b.string());
        }
        return compareTrees(a, b);
    }

    // go: ast.compareTrees
    static boolean compareTrees(Node a, Node b) {
        Iterator<Node> ch1 = walkEmit(a);
        Iterator<Node> ch2 = walkEmit(b);
        while (true) {
            boolean ok1 = ch1.hasNext();
            Node x = ok1 ? ch1.next() : null;
            boolean ok2 = ch2.hasNext();
            Node y = ok2 ? ch2.next() : null;
            if (!ok1 && !ok2) {
                break;
            }
            if (!compare(x, y)) {
                return false;
            }
        }
        return true;
    }

    // go: ast.compare
    static boolean compare(Node... nodes) {
        if (nodes.length < 2) {
            return false;
        }
        Node prev = null;
        Node next = null;
        for (Node n : nodes) {
            if (prev == null) {
                prev = n;
                continue;
            }
            if (next != null) {
                prev = next;
            }
            next = n;
            Class<?> nextClass = next == null ? null : next.getClass();
            if (prev.getClass() != nextClass) {
                return false;
            }
            if (!prev.string().equals(next.string())) {
                return false;
            }
        }
        return true;
    }

    // go: ast.NotNilFilter
    public static boolean notNilFilter(String ignored, Object v) {
        // nil-able kinds (chan, func, interface, map, pointer, slice) are null in Java; others never are
        return v != null;
    }

    // go: ast.Fprint
    public static void fprint(Writer w, Object x, FieldFilter f) {
        // go/ast.Fprint(w, nil, x, filter): reflection based dump of the value
        new Fprinter(w, f).run(x);
    }

    /** Port of the printer in go/ast/print.go, working on public fields (Go: exported fields). */
    private static final class Fprinter {
        private final Writer output;
        private final FieldFilter filter;
        private final Map<Object, Integer> ptrmap = new IdentityHashMap<>();
        private int indent = 0;
        private char last = '\n';
        private int line = 1;

        Fprinter(Writer output, FieldFilter filter) {
            this.output = output;
            this.filter = filter;
        }

        void run(Object x) {
            if (x == null) {
                write("nil\n");
                return;
            }
            print(x, x.getClass());
            write("\n");
        }

        private void write(String data) {
            try {
                int n = 0;
                for (int i = 0; i < data.length(); i++) {
                    char b = data.charAt(i);
                    if (b == '\n') {
                        output.write(data, n, i + 1 - n);
                        n = i + 1;
                        line++;
                    } else if (last == '\n') {
                        output.write(String.format("%6d  ", line));
                        for (int j = indent; j > 0; j--) {
                            output.write(". ");
                        }
                    }
                    last = b;
                }
                if (data.length() > n) {
                    output.write(data, n, data.length() - n);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        private static String pkgName(Class<?> c) {
            String p = c.getPackageName();
            return p.substring(p.lastIndexOf('.') + 1);
        }

        private static String simpleName(Class<?> c) {
            String n = c.getSimpleName();
            return n.endsWith("_") ? n.substring(0, n.length() - 1) : n;
        }

        private static String typeName(Type t) {
            if (t instanceof ParameterizedType pt && pt.getRawType() instanceof Class<?> raw) {
                Type[] args = pt.getActualTypeArguments();
                if (List.class.isAssignableFrom(raw) && args.length == 1) {
                    return "[]" + typeName(args[0]);
                }
                if (Map.class.isAssignableFrom(raw) && args.length == 2) {
                    return "map[" + typeName(args[0]) + "]" + typeName(args[1]);
                }
                return typeName(raw);
            }
            if (!(t instanceof Class<?> c)) {
                return "interface {}";
            }
            if (c == int.class || c == Integer.class) {
                return "int";
            }
            if (c == boolean.class || c == Boolean.class) {
                return "bool";
            }
            if (c == String.class) {
                return "string";
            }
            if (c == ExpressionList.class) {
                return "ast.ExpressionList";
            }
            if (List.class.isAssignableFrom(c)) {
                return "[]interface {}";
            }
            if (Map.class.isAssignableFrom(c)) {
                return "map[interface {}]interface {}";
            }
            if (c.isInterface() || c.isRecord()) {
                return pkgName(c) + "." + simpleName(c);
            }
            return "*" + pkgName(c) + "." + simpleName(c);
        }

        private static String goName(String javaName) {
            String n = javaName.endsWith("_") ? javaName.substring(0, javaName.length() - 1) : javaName;
            return Character.toUpperCase(n.charAt(0)) + n.substring(1);
        }

        private static String quote(String s) {
            StringBuilder sb = new StringBuilder("\"");
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '\n' -> sb.append("\\n");
                    case '\t' -> sb.append("\\t");
                    case '\r' -> sb.append("\\r");
                    default -> sb.append(c);
                }
            }
            return sb.append('"').toString();
        }

        private void print(Object x, Type declared) {
            if (x == null) {
                write("nil");
                return;
            }
            if (x instanceof List<?> list) {
                Type t = x instanceof ExpressionList ? ExpressionList.class : declared;
                write(typeName(t) + " (len = " + list.size() + ") {");
                if (!list.isEmpty()) {
                    indent++;
                    write("\n");
                    Type elem = declared instanceof ParameterizedType pt
                            && pt.getActualTypeArguments().length == 1
                            ? pt.getActualTypeArguments()[0]
                            : Object.class;
                    int i = 0;
                    for (Object e : list) {
                        write(i + ": ");
                        print(e, elem);
                        write("\n");
                        i++;
                    }
                    indent--;
                }
                write("}");
            } else if (x instanceof Map<?, ?> map) {
                write(typeName(declared) + " (len = " + map.size() + ") {");
                if (!map.isEmpty()) {
                    indent++;
                    write("\n");
                    Type keyType = Object.class;
                    Type valueType = Object.class;
                    if (declared instanceof ParameterizedType pt && pt.getActualTypeArguments().length == 2) {
                        keyType = pt.getActualTypeArguments()[0];
                        valueType = pt.getActualTypeArguments()[1];
                    }
                    for (Map.Entry<?, ?> e : map.entrySet()) {
                        print(e.getKey(), keyType);
                        write(": ");
                        print(e.getValue(), valueType);
                        write("\n");
                    }
                    indent--;
                }
                write("}");
            } else if (x instanceof String s) {
                write(quote(s));
            } else if (x instanceof Number || x instanceof Boolean || x instanceof Character) {
                write(String.valueOf(x));
            } else if (x.getClass().isRecord()) {
                printStruct(x);
            } else {
                write("*");
                Integer seen = ptrmap.get(x);
                if (seen != null) {
                    write("(obj @ " + seen + ")");
                } else {
                    ptrmap.put(x, line);
                    printStruct(x);
                }
            }
        }

        private void printStruct(Object x) {
            Class<?> c = x.getClass();
            write(pkgName(c) + "." + simpleName(c) + " {");
            indent++;
            boolean first = true;
            try {
                if (c.isRecord()) {
                    for (RecordComponent rc : c.getRecordComponents()) {
                        String name = goName(rc.getName());
                        Object value = rc.getAccessor().invoke(x);
                        first = printField(name, value, rc.getGenericType(), first);
                    }
                } else {
                    for (Field fld : c.getDeclaredFields()) {
                        int mod = fld.getModifiers();
                        // exclude non-exported (non-public) and static fields
                        if (!Modifier.isPublic(mod) || Modifier.isStatic(mod)) {
                            continue;
                        }
                        first = printField(goName(fld.getName()), fld.get(x), fld.getGenericType(), first);
                    }
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            indent--;
            write("}");
        }

        private boolean printField(String name, Object value, Type type, boolean first) {
            if (filter == null || filter.invoke(name, value)) {
                if (first) {
                    write("\n");
                    first = false;
                }
                write(name + ": ");
                print(value, type);
                write("\n");
            }
            return first;
        }
    }

    // go: ast.Print
    public static void print(Object x) {
        Writer out = new OutputStreamWriter(System.out);
        fprint(out, x, AstPackage::notNilFilter);
        try {
            out.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // go: ast.Parent
    public static Optional<Node> parent(Node root, Node child) {
        if (root == child) {
            return Optional.empty();
        }
        if (!contains(root, child)) {
            return Optional.empty();
        }
        Optional<LinkedList<Node>> path = path(root, child);
        if (path.isEmpty()) {
            return Optional.empty();
        }
        LinkedList<Node> nodes = path.get();
        // path.Back().Prev(): the element before the last one
        if (nodes.size() < 2) {
            return Optional.empty();
        }
        Node parent = nodes.get(nodes.size() - 2);
        if (parent == null) {
            return Optional.empty();
        }
        return Optional.of(parent);
    }

    // go: ast.Path
    public static Optional<LinkedList<Node>> path(Node root, Node child) {
        if (!contains(root, child)) {
            return Optional.empty();
        }
        LinkedList<Node> childTree = new LinkedList<>();
        LinkedList<Node> l = treeToLinkedList(root);
        for (Node n : l) {
            if (contains(n, child)) {
                childTree.addLast(n);
            }
        }
        return Optional.of(childTree);
    }

    // go: ast.treeToLinkedList
    static LinkedList<Node> treeToLinkedList(Node node) {
        LinkedList<Node> list = new LinkedList<>();
        Iterator<Node> it = walkEmit(node);
        while (it.hasNext()) {
            Node n = it.next();
            if (n != null) {
                list.addLast(n);
            }
        }
        return list;
    }

    // go: ast.Contains
    public static boolean contains(Node root, Node child) {
        boolean[] contains = new boolean[1];
        Predicate<Node> filter = n -> {
            if (n == child) {
                contains[0] = true;
            }
            return !contains[0];
        };
        inspect(root, filter);
        return contains[0];
    }

    // go: ast.WalkEmit
    public static Iterator<Node> walkEmit(Node root) {
        // The walk runs to completion first and the emitted nodes (including the nil
        // emitted by the closing Visit(nil) calls) are replayed by the iterator.
        List<Node> out = new ArrayList<>();
        Visitor[] visitor = new Visitor[1];
        visitor[0] = new VisitorFunc(n -> {
            out.add(n);
            return visitor[0];
        });
        walk(visitor[0], root);
        return out.iterator();
    }

    // go: ast.walkParameterList
    static void walkParameterList(Visitor v, List<FunctionParameter> list) {
        if (list == null) {
            return;
        }
        for (FunctionParameter x : list) {
            walk(v, x);
        }
    }

    // go: ast.walkIdentifierList
    static void walkIdentifierList(Visitor v, List<Identifier> list) {
        if (list == null) {
            return;
        }
        for (Identifier x : list) {
            walk(v, x);
        }
    }

    // go: ast.walkExprList
    static void walkExprList(Visitor v, List<Expression> list) {
        if (list == null) {
            return;
        }
        for (Expression x : list) {
            walk(v, x);
        }
    }

    // go: ast.walkStmtList
    static void walkStmtList(Visitor v, List<Statement> list) {
        if (list == null) {
            return;
        }
        for (Statement x : list) {
            walk(v, x);
        }
    }

    // go: ast.Walk
    public static void walk(Visitor v, Node node) {
        v = v.visit(node);
        if (v == null) {
            return;
        }

        // go+: examine
        // walk children
        // (the order of the cases matches the order of the corresponding node types in ast.go)
        if (node == null) {
            // nothing to do
        } else if (node instanceof Identifier
                || node instanceof Global
                || node instanceof IntegerLiteral
                || node instanceof StringLiteral
                || node instanceof SymbolLiteral
                || node instanceof Boolean_
                || node instanceof Nil
                || node instanceof Self
                || node instanceof BlockCapture
                || node instanceof Keyword__FILE__
                || node instanceof Comment) {
            // nothing to do
        } else if (node instanceof BlockExpression n) {
            walkParameterList(v, n.parameters);
            walk(v, n.body);
        } else if (node instanceof ExceptionHandlingBlock n) {
            walk(v, n.tryBody);
            if (n.rescues != null) {
                for (RescueBlock r : n.rescues) {
                    walk(v, r);
                }
            }
        } else if (node instanceof RescueBlock n) {
            if (n.exceptionClasses != null && !n.exceptionClasses.isEmpty()) {
                for (Identifier e : n.exceptionClasses) {
                    walk(v, e);
                }
            }
            if (n.exception != null) {
                walk(v, n.exception);
            }
            walk(v, n.body);
        } else if (node instanceof FunctionLiteral n) {
            if (n.receiver != null) {
                walk(v, n.receiver);
            }
            walk(v, n.name);
            walkParameterList(v, n.parameters);
            if (n.capturedBlock != null) {
                walk(v, n.capturedBlock);
            }
            walk(v, n.body);
            if (n.rescues != null) {
                for (RescueBlock r : n.rescues) {
                    walk(v, r);
                }
            }
        } else if (node instanceof FunctionParameter n) {
            walk(v, n.name);
            walk(v, n.default_);
        } else if (node instanceof IndexExpression n) {
            walk(v, n.left);
            walk(v, n.index);
            if (n.length != null) {
                walk(v, n.length);
            }
        } else if (node instanceof ContextCallExpression n) {
            walk(v, n.context);
            walk(v, n.function);
            walkExprList(v, n.arguments);
            // (original note: examine why walking the block is not working)
            // Walk(v, n.Block)
        } else if (node instanceof ModuleExpression n) {
            walk(v, n.name);
            walk(v, n.body);
        } else if (node instanceof ClassExpression n) {
            walk(v, n.name);
            if (n.superClass != null) {
                walk(v, n.superClass);
            }
            walk(v, n.body);
        } else if (node instanceof YieldExpression n) {
            walkExprList(v, n.arguments);
        } else if (node instanceof PrefixExpression n) {
            walk(v, n.right);
        } else if (node instanceof InfixExpression n) {
            walk(v, n.left);
            walk(v, n.right);
        } else if (node instanceof MultiAssignment n) {
            walkIdentifierList(v, n.variables);
            walkExprList(v, n.values);
        } else if (node instanceof ExpressionList n) {
            walkExprList(v, n);
        // Types
        } else if (node instanceof ArrayLiteral n) {
            walkExprList(v, n.elements);
        } else if (node instanceof HashLiteral n) {
            if (n.map != null) {
                for (Map.Entry<Expression, Expression> e : n.map.entrySet()) {
                    walk(v, e.getKey());
                    walk(v, e.getValue());
                }
            }
        } else if (node instanceof ExpressionStatement n) {
            walk(v, n.expression);
        } else if (node instanceof InstanceVariable n) {
            walk(v, n.name);
        } else if (node instanceof Assignment n) {
            walk(v, n.left);
            walk(v, n.right);
        } else if (node instanceof ReturnStatement n) {
            walk(v, n.returnValue);
        } else if (node instanceof BlockStatement n) {
            walkStmtList(v, n.statements);
        } else if (node instanceof ScopedIdentifier n) {
            walk(v, n.outer);
            walk(v, n.inner);
        } else if (node instanceof ConditionalExpression n) {
            walk(v, n.condition);
            walk(v, n.consequence);
            if (n.alternative != null) {
                walk(v, n.alternative);
            }
        } else if (node instanceof LoopExpression n) {
            walk(v, n.condition);
            walk(v, n.block);
        // Program
        } else if (node instanceof Program n) {
            walkStmtList(v, n.statements);
        } else {
            throw new IllegalStateException(
                    "ast.Walk: unexpected node type *ast." + node.getClass().getSimpleName());
        }

        v.visit(null);
    }

    // go: ast.Inspect
    public static void inspect(Node node, Predicate<Node> f) {
        walk(new inspector(f), node);
    }

    // go: ast.encloseInParensIfNeeded
    static String encloseInParensIfNeeded(Expression expr) {
        String val = expr.string();
        boolean hasParens = val.startsWith("(") && val.endsWith(")");
        boolean isLiteral = expr instanceof literal;
        if (!isLiteral && !hasParens) {
            val = "(" + val + ")";
        }
        return val;
    }
}
