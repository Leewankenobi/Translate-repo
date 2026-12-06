package goruby.ast;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Package-level functions of Go package ast. */
public final class Asts {
    private Asts() {}

    // go: ast.IsLiteral
    public static boolean isLiteral(Node n) {
        return n instanceof Literal;
    }

    // go: ast.encloseInParensIfNeeded
    static String encloseInParensIfNeeded(Expression expr) {
        String val = expr.toString();
        boolean hasParens = val.startsWith("(") && val.endsWith(")");
        boolean isLiteral = expr instanceof Literal;
        if (!isLiteral && !hasParens) {
            val = "(" + val + ")";
        }
        return val;
    }

    // go: ast.Equal
    public static boolean equal(Node a, Node b) {
        if (a == b) {
            return true;
        }
        // reflect.DeepEqual is not replicated: deeply equal trees yield equal
        // walks and strings, so the comparison below gives the same answer.
        if (a == null || b == null || a.getClass() != b.getClass()) {
            return false;
        }
        if (a instanceof Literal) {
            return a.toString().equals(b.toString());
        }
        return compareTrees(a, b);
    }

    // go: ast.compareTrees
    static boolean compareTrees(Node a, Node b) {
        List<Node> ch1 = walkEmit(a).toList();
        List<Node> ch2 = walkEmit(b).toList();
        for (int i = 0; ; i++) {
            boolean ok1 = i < ch1.size();
            boolean ok2 = i < ch2.size();
            Node x = ok1 ? ch1.get(i) : null;
            Node y = ok2 ? ch2.get(i) : null;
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
            Class<?> prevType = prev.getClass();
            Class<?> nextType = next == null ? null : next.getClass();
            if (prevType != nextType) {
                return false;
            }
            if (!prev.toString().equals(next.toString())) {
                return false;
            }
        }
        return true;
    }

    // go: ast.NotNilFilter
    public static boolean notNilFilter(String name, Object v) {
        return v != null;
    }

    // go: ast.Fprint
    public static void fprint(Writer w, Object x, FieldFilter f) throws IOException {
        // Reflective printer modelled on go/ast.Fprint.
        final class Printer {
            final StringBuilder out = new StringBuilder();
            final java.util.Map<Object, Integer> ptrmap = new java.util.IdentityHashMap<>();
            int line = 0;
            int indent = 0;
            boolean atStart = true;

            void printf(String s) {
                for (int i = 0; i < s.length(); i++) {
                    char c = s.charAt(i);
                    if (c == '\n') {
                        out.append('\n');
                        atStart = true;
                        line++;
                    } else {
                        if (atStart) {
                            out.append(String.format("%6d  ", line));
                            out.append(".  ".repeat(indent));
                            atStart = false;
                        }
                        out.append(c);
                    }
                }
            }

            String typeName(java.lang.reflect.Type t) {
                if (t instanceof java.lang.reflect.ParameterizedType pt) {
                    java.lang.reflect.Type[] args = pt.getActualTypeArguments();
                    Class<?> raw = (Class<?>) pt.getRawType();
                    if (java.util.Map.class.isAssignableFrom(raw)) {
                        return "map[" + typeName(args[0]) + "]" + typeName(args[1]);
                    }
                    return "[]" + typeName(args[0]);
                }
                if (t instanceof Class<?> c) {
                    if (c == String.class) {
                        return "string";
                    }
                    if (c.isPrimitive()) {
                        return c.getName();
                    }
                    String pkg = c.getPackageName();
                    pkg = pkg.substring(pkg.lastIndexOf('.') + 1);
                    String name = c.getSimpleName();
                    while (name.endsWith("_")) {
                        name = name.substring(0, name.length() - 1);
                    }
                    return pkg + "." + name;
                }
                return String.valueOf(t);
            }

            String quote(String s) {
                StringBuilder sb = new StringBuilder("\"");
                for (char c : s.toCharArray()) {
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

            String goName(String javaName) {
                String n = javaName;
                while (n.endsWith("_")) {
                    n = n.substring(0, n.length() - 1);
                }
                return Character.toUpperCase(n.charAt(0)) + n.substring(1);
            }

            void printList(String type, List<?> l, java.lang.reflect.Type elemType) {
                printf(type + " (len = " + l.size() + ") {");
                if (!l.isEmpty()) {
                    indent++;
                    printf("\n");
                    for (int i = 0; i < l.size(); i++) {
                        printf(i + ": ");
                        print(l.get(i), elemType);
                        printf("\n");
                    }
                    indent--;
                }
                printf("}");
            }

            void printStruct(String type, String[] names, Object[] values, java.lang.reflect.Type[] types) {
                printf(type + " {");
                indent++;
                boolean first = true;
                for (int i = 0; i < names.length; i++) {
                    if (f == null || f.apply(names[i], values[i])) {
                        if (first) {
                            printf("\n");
                            first = false;
                        }
                        printf(names[i] + ": ");
                        print(values[i], types[i]);
                        printf("\n");
                    }
                }
                indent--;
                printf("}");
            }

            void print(Object v, java.lang.reflect.Type declared) {
                try {
                    if (v == null) {
                        printf("nil");
                    } else if (v instanceof String s) {
                        printf(quote(s));
                    } else if (v instanceof ExpressionList l) {
                        printList("ast.ExpressionList", l, Expression.class);
                    } else if (v instanceof List<?> l) {
                        java.lang.reflect.Type elem = Object.class;
                        if (declared instanceof java.lang.reflect.ParameterizedType pt) {
                            elem = pt.getActualTypeArguments()[0];
                        }
                        printList(typeName(declared), l, elem);
                    } else if (v instanceof java.util.Map<?, ?> m) {
                        java.lang.reflect.Type kt = Object.class;
                        java.lang.reflect.Type vt = Object.class;
                        if (declared instanceof java.lang.reflect.ParameterizedType pt) {
                            kt = pt.getActualTypeArguments()[0];
                            vt = pt.getActualTypeArguments()[1];
                        }
                        printf(typeName(declared) + " (len = " + m.size() + ") {");
                        if (!m.isEmpty()) {
                            indent++;
                            printf("\n");
                            for (java.util.Map.Entry<?, ?> e : m.entrySet()) {
                                print(e.getKey(), kt);
                                printf(": ");
                                print(e.getValue(), vt);
                                printf("\n");
                            }
                            indent--;
                        }
                        printf("}");
                    } else if (v instanceof Record r) {
                        Class<?> rc = r.getClass();
                        if (rc.getSimpleName().equals("Type")) {
                            printf(r.toString());
                            return;
                        }
                        var comps = rc.getRecordComponents();
                        String[] names = new String[comps.length];
                        Object[] values = new Object[comps.length];
                        java.lang.reflect.Type[] types = new java.lang.reflect.Type[comps.length];
                        for (int i = 0; i < comps.length; i++) {
                            names[i] = goName(comps[i].getName());
                            values[i] = comps[i].getAccessor().invoke(r);
                            types[i] = comps[i].getGenericType();
                        }
                        printStruct(typeName(rc), names, values, types);
                    } else if (v instanceof Node) {
                        printf("*");
                        Integer seen = ptrmap.get(v);
                        if (seen != null) {
                            printf("(obj @ " + seen + ")");
                            return;
                        }
                        ptrmap.put(v, line);
                        List<java.lang.reflect.Field> fields = new ArrayList<>();
                        for (java.lang.reflect.Field fld : v.getClass().getDeclaredFields()) {
                            int mod = fld.getModifiers();
                            if (java.lang.reflect.Modifier.isPublic(mod) && !java.lang.reflect.Modifier.isStatic(mod)) {
                                fields.add(fld);
                            }
                        }
                        String[] names = new String[fields.size()];
                        Object[] values = new Object[fields.size()];
                        java.lang.reflect.Type[] types = new java.lang.reflect.Type[fields.size()];
                        for (int i = 0; i < names.length; i++) {
                            names[i] = goName(fields.get(i).getName());
                            values[i] = fields.get(i).get(v);
                            types[i] = fields.get(i).getGenericType();
                        }
                        printStruct(typeName(v.getClass()), names, values, types);
                    } else {
                        printf(String.valueOf(v));
                    }
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e.getMessage(), e);
                }
            }
        }
        Printer p = new Printer();
        p.print(x, Object.class);
        p.printf("\n");
        w.write(p.out.toString());
    }

    // go: ast.Print
    public static void print(Object x) throws IOException {
        java.io.OutputStreamWriter w = new java.io.OutputStreamWriter(System.out);
        fprint(w, x, Asts::notNilFilter);
        w.flush();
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
        LinkedList<Node> p = path.get();
        if (p.size() < 2) {
            return Optional.empty();
        }
        return Optional.ofNullable(p.get(p.size() - 2));
    }

    // go: ast.Path
    public static Optional<LinkedList<Node>> path(Node root, Node child) {
        if (!contains(root, child)) {
            return Optional.empty();
        }
        LinkedList<Node> childTree = new LinkedList<>();
        LinkedList<Node> l = treeToLinkedList(root);
        for (Node n : l) {
            if (n == null) {
                continue;
            }
            if (contains(n, child)) {
                childTree.addLast(n);
            }
        }
        return Optional.of(childTree);
    }

    // go: ast.treeToLinkedList
    static LinkedList<Node> treeToLinkedList(Node node) {
        LinkedList<Node> list = new LinkedList<>();
        for (Node n : walkEmit(node).toList()) {
            if (n != null) {
                list.addLast(n);
            }
        }
        return list;
    }

    // go: ast.Contains
    public static boolean contains(Node root, Node child) {
        boolean[] contains = {false};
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
    public static Stream<Node> walkEmit(Node root) {
        // The Go version streams through a channel fed by a goroutine; here the
        // traversal runs eagerly and the emitted nodes (including the nil
        // end-of-children markers) are returned as a stream.
        List<Node> out = new java.util.ArrayList<>();
        Visitor[] visitor = new Visitor[1];
        visitor[0] = n -> {
            out.add(n);
            return visitor[0];
        };
        walk(visitor[0], root);
        return out.stream();
    }

    // go: ast.walkParameterList
    static void walkParameterList(Visitor v, List<FunctionParameter> list) {
        for (FunctionParameter x : list) {
            walk(v, x);
        }
    }

    // go: ast.walkIdentifierList
    static void walkIdentifierList(Visitor v, List<Identifier> list) {
        for (Identifier x : list) {
            walk(v, x);
        }
    }

    // go: ast.walkExprList
    static void walkExprList(Visitor v, List<Expression> list) {
        for (Expression x : list) {
            walk(v, x);
        }
    }

    // go: ast.walkStmtList
    static void walkStmtList(Visitor v, List<Statement> list) {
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

        switch (node) {
            // Expressions
            case Identifier n -> { }
            case Global n -> { }
            case IntegerLiteral n -> { }
            case StringLiteral n -> { }
            case SymbolLiteral n -> { }
            case Boolean_ n -> { }
            case Nil n -> { }
            case Self n -> { }
            case BlockCapture n -> { }
            case Keyword__FILE__ n -> { }
            case Comment n -> { }

            case BlockExpression n -> {
                walkParameterList(v, n.parameters);
                walk(v, n.body);
            }
            case ExceptionHandlingBlock n -> {
                walk(v, n.tryBody);
                for (RescueBlock r : n.rescues) {
                    walk(v, r);
                }
            }
            case RescueBlock n -> {
                if (!n.exceptionClasses.isEmpty()) {
                    for (Identifier e : n.exceptionClasses) {
                        walk(v, e);
                    }
                }
                if (n.exception != null) {
                    walk(v, n.exception);
                }
                walk(v, n.body);
            }
            case FunctionLiteral n -> {
                if (n.receiver != null) {
                    walk(v, n.receiver);
                }
                walk(v, n.name);
                walkParameterList(v, n.parameters);
                if (n.capturedBlock != null) {
                    walk(v, n.capturedBlock);
                }
                walk(v, n.body);
                for (RescueBlock r : n.rescues) {
                    walk(v, r);
                }
            }
            case FunctionParameter n -> {
                walk(v, n.name);
                walk(v, n.default_);
            }
            case IndexExpression n -> {
                walk(v, n.left);
                walk(v, n.index);
                if (n.length != null) {
                    walk(v, n.length);
                }
            }
            case ContextCallExpression n -> {
                walk(v, n.context);
                walk(v, n.function);
                walkExprList(v, n.arguments);
                // TODO (original): examine why walking n.block is not working
            }
            case ModuleExpression n -> {
                walk(v, n.name);
                walk(v, n.body);
            }
            case ClassExpression n -> {
                walk(v, n.name);
                if (n.superClass != null) {
                    walk(v, n.superClass);
                }
                walk(v, n.body);
            }
            case YieldExpression n -> walkExprList(v, n.arguments);
            case PrefixExpression n -> walk(v, n.right);
            case InfixExpression n -> {
                walk(v, n.left);
                walk(v, n.right);
            }
            case MultiAssignment n -> {
                walkIdentifierList(v, n.variables);
                walkExprList(v, n.values);
            }
            case ExpressionList n -> walkExprList(v, n);

            // Types
            case ArrayLiteral n -> walkExprList(v, n.elements);
            case HashLiteral n -> {
                for (java.util.Map.Entry<Expression, Expression> e : n.map.entrySet()) {
                    walk(v, e.getKey());
                    walk(v, e.getValue());
                }
            }
            case ExpressionStatement n -> walk(v, n.expression);
            case InstanceVariable n -> walk(v, n.name);
            case Assignment n -> {
                walk(v, n.left);
                walk(v, n.right);
            }
            case ReturnStatement n -> walk(v, n.returnValue);
            case BlockStatement n -> walkStmtList(v, n.statements);
            case ScopedIdentifier n -> {
                walk(v, n.outer);
                walk(v, n.inner);
            }
            case ConditionalExpression n -> {
                walk(v, n.condition);
                walk(v, n.consequence);
                if (n.alternative != null) {
                    walk(v, n.alternative);
                }
            }
            case LoopExpression n -> {
                walk(v, n.condition);
                walk(v, n.block);
            }

            // Program
            case Program n -> walkStmtList(v, n.statements);

            case null -> { }

            default -> throw new IllegalStateException(
                    "ast.Walk: unexpected node type *ast." + node.getClass().getSimpleName());
        }

        v.visit(null);
    }

    // go: ast.Inspect
    public static void inspect(Node node, Predicate<Node> f) {
        walk(new Inspector(f), node);
    }
}
