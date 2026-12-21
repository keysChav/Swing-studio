import java.util.*;
import java.util.function.Consumer;

/** Un componente del diseño (modelo). Solo guarda ESTRUCTURA; el aspecto vive en Style. */
public class Node {
    public String type, name;
    /** Nombre del estilo asignado (el diseño vive aparte, en el tema). */
    public String style = "";
    /** Posición/tamaño: se usa con layout Absolute (y como tamaño de la ventana en la raíz). */
    public int x = 10, y = 10, w = 100, h = 30;
    public final Map<String, String> props = new LinkedHashMap<String, String>();
    public final List<Node> children = new ArrayList<Node>();
    public Node parent;
    /** Solo editor: pestaña visible de un JTabbedPane. */
    public int tabSel;

    public Node(String type, String name) {
        this.type = type;
        this.name = name;
    }

    public String get(String k, String def) { String v = props.get(k); return v == null ? def : v; }

    public int geti(String k, int def) {
        try { return Integer.parseInt(get(k, "").trim()); } catch (Exception e) { return def; }
    }

    public double getd(String k, double def) {
        try { return Double.parseDouble(get(k, "").trim()); } catch (Exception e) { return def; }
    }

    public boolean getb(String k, boolean def) { String v = props.get(k); return v == null ? def : v.equals("true"); }

    public void set(String k, String v) { props.put(k, v); }

    public void add(Node c) { add(children.size(), c); }

    public void add(int i, Node c) {
        if (c.parent != null) {
            int old = c.parent.children.indexOf(c);
            c.parent.children.remove(c);
            if (c.parent == this && old >= 0 && old < i) i--;
        }
        c.parent = this;
        children.add(Math.max(0, Math.min(i, children.size())), c);
    }

    public void removeFromParent() {
        if (parent != null) { parent.children.remove(this); parent = null; }
    }

    public boolean isContainer() { return Registry.isContainer(type); }
    public boolean isRoot() { return parent == null; }
    public boolean takesLayout() { return type.equals("JPanel") || type.equals("JFrame"); }
    public String layout() { return get("layout", "Flow"); }
    public boolean isAbsoluteChild() { return parent != null && parent.takesLayout() && parent.layout().equals("Absolute"); }

    /** true si this es n o un ancestro de n. */
    public boolean isAncestorOf(Node n) {
        for (Node p = n; p != null; p = p.parent) if (p == this) return true;
        return false;
    }

    public void walk(Consumer<Node> f) {
        f.accept(this);
        for (Node c : new ArrayList<Node>(children)) c.walk(f);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("type", type);
        m.put("name", name);
        if (!style.isEmpty()) m.put("style", style);
        m.put("x", x); m.put("y", y); m.put("w", w); m.put("h", h);
        m.put("props", new LinkedHashMap<String, Object>(props));
        List<Object> ch = new ArrayList<Object>();
        for (Node c : children) ch.add(c.toMap());
        m.put("children", ch);
        return m;
    }

    @SuppressWarnings("unchecked")
    public static Node fromMap(Map<String, Object> m) {
        Node n = new Node((String) m.get("type"), (String) m.get("name"));
        Object st = m.get("style");
        if (st != null) n.style = (String) st;
        n.x = num(m.get("x"), 10); n.y = num(m.get("y"), 10);
        n.w = num(m.get("w"), 100); n.h = num(m.get("h"), 30);
        Object pr = m.get("props");
        if (pr instanceof Map) for (Map.Entry<String, Object> e : ((Map<String, Object>) pr).entrySet()) n.props.put(e.getKey(), String.valueOf(e.getValue()));
        Object ch = m.get("children");
        if (ch instanceof List) for (Object o : (List<Object>) ch) n.add(fromMap((Map<String, Object>) o));
        return n;
    }

    private static int num(Object o, int def) { return o instanceof Number ? ((Number) o).intValue() : def; }

    public Node copy() { return fromMap(toMap()); }

    @Override public String toString() { return name; }
}
