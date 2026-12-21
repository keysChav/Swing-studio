import java.awt.Dimension;
import java.util.*;

/** Catálogo de componentes: propiedades, tamaños por defecto y creación de nodos nuevos. */
public final class Registry {
    private Registry() {}

    public static final class Prop {
        public final String key, label, kind, def;
        public final String[] choices;
        public String[] only;

        Prop(String key, String label, String kind, String def, String... choices) {
            this.key = key; this.label = label; this.kind = kind; this.def = def; this.choices = choices;
        }

        Prop only(String... l) { only = l; return this; }

        public boolean visibleFor(Node n) {
            if (only == null) return true;
            String l = n.layout();
            for (String s : only) if (s.equals(l)) return true;
            return false;
        }
    }

    static Prop text(String k, String l, String d) { return new Prop(k, l, "text", d); }
    static Prop integer(String k, String l, int d) { return new Prop(k, l, "int", String.valueOf(d)); }
    static Prop number(String k, String l, String d) { return new Prop(k, l, "text", d); }
    static Prop bool(String k, String l, boolean d) { return new Prop(k, l, "bool", String.valueOf(d)); }
    static Prop choice(String k, String l, String d, String... c) { return new Prop(k, l, "choice", d, c); }
    private static List<Prop> L(Prop... p) { return Arrays.asList(p); }

    public static final String[] CONTAINERS = {"JPanel", "JScrollPane", "JTabbedPane", "JSplitPane"};
    public static final String[] CONTROLS = {"JLabel", "JButton", "JToggleButton", "JCheckBox", "JRadioButton", "JTextField",
        "JPasswordField", "JTextArea", "JComboBox", "JList", "JTable", "JSlider", "JProgressBar", "JSpinner", "JSeparator"};
    public static final String[] LAYOUTS = {"Absolute", "Flow", "Border", "Grid", "GridBag", "BoxX", "BoxY"};
    public static final String[] ALIGN = {"Left", "Center", "Right"};
    public static final String[] REGIONS = {"North", "South", "West", "East", "Center"};
    public static final String[] FILLS = {"None", "Horizontal", "Vertical", "Both"};
    public static final String[] ANCHORS = {"Center", "North", "South", "East", "West", "NorthEast", "NorthWest", "SouthEast", "SouthWest"};

    private static final Map<String, List<Prop>> TYPE_PROPS = new HashMap<String, List<Prop>>();
    private static final Map<String, Dimension> SIZES = new HashMap<String, Dimension>();

    private static final List<Prop> LAYOUT_PROPS = L(
        choice("layout", "Layout", "Absolute", LAYOUTS),
        integer("hgap", "Espacio horizontal", 5).only("Flow", "Border", "Grid"),
        integer("vgap", "Espacio vertical", 5).only("Flow", "Border", "Grid"),
        integer("rows", "Filas", 1).only("Grid"),
        integer("cols", "Columnas", 0).only("Grid"),
        choice("align", "Alineación", "Center", ALIGN).only("Flow"));

    private static final List<Prop> COMMON = L(
        bool("enabled", "Habilitado", true), bool("visible", "Visible", true),
        text("tooltip", "Tooltip", ""), integer("prefW", "Ancho preferido (0=auto)", 0), integer("prefH", "Alto preferido (0=auto)", 0));

    /** Propiedades de restricción de un hijo en un GridBagLayout. */
    public static final List<Prop> GRIDBAG_PROPS = L(
        integer("gridx", "gridx", 0), integer("gridy", "gridy", 0), integer("gridwidth", "gridwidth", 1), integer("gridheight", "gridheight", 1),
        choice("fill", "fill", "None", FILLS), number("weightx", "weightx", "0"), number("weighty", "weighty", "0"),
        choice("anchor", "anchor", "Center", ANCHORS), integer("insets", "insets", 3), integer("ipadx", "ipadx", 0), integer("ipady", "ipady", 0));

    static {
        TYPE_PROPS.put("JFrame", L(text("title", "Título", "Ventana"), bool("resizable", "Redimensionable", true)));
        TYPE_PROPS.put("JPanel", L());
        TYPE_PROPS.put("JScrollPane", L());
        TYPE_PROPS.put("JTabbedPane", L(choice("tabPlacement", "Posición pestañas", "Top", "Top", "Bottom", "Left", "Right")));
        TYPE_PROPS.put("JSplitPane", L(choice("orientation", "Orientación", "Horizontal", "Horizontal", "Vertical"), integer("dividerLocation", "Divisor", 150)));
        TYPE_PROPS.put("JLabel", L(text("text", "Texto", "Etiqueta"), choice("align", "Alineación", "Left", ALIGN)));
        TYPE_PROPS.put("JButton", L(text("text", "Texto", "Botón")));
        TYPE_PROPS.put("JToggleButton", L(text("text", "Texto", "Alternar"), bool("selected", "Seleccionado", false)));
        TYPE_PROPS.put("JCheckBox", L(text("text", "Texto", "Casilla"), bool("selected", "Seleccionado", false)));
        TYPE_PROPS.put("JRadioButton", L(text("text", "Texto", "Opción"), bool("selected", "Seleccionado", false)));
        TYPE_PROPS.put("JTextField", L(text("text", "Texto", ""), integer("columns", "Columnas", 10)));
        TYPE_PROPS.put("JPasswordField", L(text("text", "Texto", ""), integer("columns", "Columnas", 10)));
        TYPE_PROPS.put("JTextArea", L(text("text", "Texto", ""), integer("rows", "Filas", 5), integer("columns", "Columnas", 20)));
        TYPE_PROPS.put("JComboBox", L(text("items", "Elementos (a;b;c)", "Uno;Dos;Tres")));
        TYPE_PROPS.put("JList", L(text("items", "Elementos (a;b;c)", "Elemento 1;Elemento 2;Elemento 3")));
        TYPE_PROPS.put("JTable", L(text("columns", "Columnas (A;B;C)", "A;B;C"), integer("rows", "Filas", 3)));
        TYPE_PROPS.put("JSlider", L(integer("min", "Mínimo", 0), integer("max", "Máximo", 100), integer("value", "Valor", 50)));
        TYPE_PROPS.put("JProgressBar", L(integer("min", "Mínimo", 0), integer("max", "Máximo", 100), integer("value", "Valor", 40)));
        TYPE_PROPS.put("JSpinner", L(integer("value", "Valor", 0)));
        TYPE_PROPS.put("JSeparator", L(choice("orientation", "Orientación", "Horizontal", "Horizontal", "Vertical")));

        size("JFrame", 640, 480); size("JPanel", 200, 150); size("JScrollPane", 200, 150); size("JTabbedPane", 260, 180);
        size("JSplitPane", 260, 150); size("JLabel", 90, 24); size("JButton", 100, 30); size("JToggleButton", 110, 30);
        size("JCheckBox", 120, 24); size("JRadioButton", 120, 24); size("JTextField", 140, 28); size("JPasswordField", 140, 28);
        size("JTextArea", 200, 100); size("JComboBox", 140, 28); size("JList", 140, 100); size("JTable", 260, 120);
        size("JSlider", 160, 36); size("JProgressBar", 160, 22); size("JSpinner", 80, 28); size("JSeparator", 120, 6);
    }

    private static void size(String t, int w, int h) { SIZES.put(t, new Dimension(w, h)); }

    public static boolean isContainer(String t) {
        return t.equals("JFrame") || t.equals("JPanel") || t.equals("JScrollPane") || t.equals("JTabbedPane") || t.equals("JSplitPane");
    }

    public static int maxChildren(String t) {
        if (t.equals("JScrollPane")) return 1;
        if (t.equals("JSplitPane")) return 2;
        return isContainer(t) ? Integer.MAX_VALUE : 0;
    }

    public static boolean wrapsInScroll(String t) { return t.equals("JTable") || t.equals("JList") || t.equals("JTextArea"); }

    /** Propiedades propias del tipo (sin las comunes). */
    public static List<Prop> typeProps(String t) {
        List<Prop> l = TYPE_PROPS.get(t);
        return l == null ? new ArrayList<Prop>() : l;
    }

    public static List<Prop> layoutProps(String t) {
        return (t.equals("JPanel") || t.equals("JFrame")) ? LAYOUT_PROPS : new ArrayList<Prop>();
    }

    public static List<Prop> commonProps(String t) { return t.equals("JFrame") ? new ArrayList<Prop>() : COMMON; }

    public static List<Prop> allProps(String t) {
        List<Prop> l = new ArrayList<Prop>(typeProps(t));
        l.addAll(layoutProps(t));
        l.addAll(commonProps(t));
        return l;
    }

    public static Dimension defaultSize(String t) {
        Dimension d = SIZES.get(t);
        return d == null ? new Dimension(100, 30) : new Dimension(d);
    }

    public static boolean isIdent(String s) {
        if (s == null || s.isEmpty() || !Character.isJavaIdentifierStart(s.charAt(0))) return false;
        for (int i = 1; i < s.length(); i++) if (!Character.isJavaIdentifierPart(s.charAt(i))) return false;
        return !JAVA_KEYWORDS.contains(s);
    }

    private static final Set<String> JAVA_KEYWORDS = new HashSet<String>(Arrays.asList(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue", "default", "do", "double",
        "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int", "interface",
        "long", "native", "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp", "super", "switch",
        "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false", "null"));

    public static String baseName(String type) {
        String b = type.startsWith("J") ? type.substring(1) : type;
        return Character.toLowerCase(b.charAt(0)) + b.substring(1);
    }

    public static String uniqueName(Node root, String base) {
        final Set<String> used = new HashSet<String>();
        if (root != null) root.walk(new java.util.function.Consumer<Node>() { public void accept(Node n) { used.add(n.name); } });
        for (int i = 1; ; i++) if (!used.contains(base + i)) return base + i;
    }

    private static void defaults(Node n) {
        for (Prop p : allProps(n.type)) if (p.def != null) n.props.put(p.key, p.def);
    }

    public static Node create(String type, Node root) {
        Node n = new Node(type, uniqueName(root, baseName(type)));
        Dimension d = defaultSize(type);
        n.w = d.width;
        n.h = d.height;
        defaults(n);
        return n;
    }

    public static Node createRoot(String name) {
        Node n = new Node("JFrame", name);
        n.w = 640;
        n.h = 480;
        defaults(n);
        return n;
    }

    /** Propiedades de restricción del hijo según el layout del padre. */
    public static List<Prop> constraintProps(Node n) {
        List<Prop> l = new ArrayList<Prop>();
        if (n.parent == null) return l;
        Node p = n.parent;
        if (p.type.equals("JTabbedPane")) l.add(text("tabTitle", "Título de pestaña", n.name));
        else if (p.takesLayout()) {
            if (p.layout().equals("Border")) l.add(choice("region", "Región", "Center", REGIONS));
            else if (p.layout().equals("GridBag")) l.addAll(GRIDBAG_PROPS);
        }
        return l;
    }

    public static int constant(Class<?> c, String name, int def) {
        try { return c.getField(name.toUpperCase()).getInt(null); } catch (Exception e) { return def; }
    }
}
