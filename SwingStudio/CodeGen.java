import java.util.*;

/** Genera dos clases Java: la INTERFAZ (X.java) y el DISEÑO (XTheme.java), independientes entre sí. */
public final class CodeGen {
    private CodeGen() {}

    static String esc(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    static String q(String s) { return "\"" + esc(s) + "\""; }

    static String arr(String s) {
        if (s.isEmpty()) return "new String[0]";
        StringBuilder sb = new StringBuilder("new String[]{");
        String[] p = s.split(";", -1);
        for (int i = 0; i < p.length; i++) sb.append(i > 0 ? ", " : "").append(q(p[i]));
        return sb.append("}").toString();
    }

    private static String alignConst(String a) {
        return a.equals("Right") ? "SwingConstants.RIGHT" : a.equals("Center") ? "SwingConstants.CENTER" : "SwingConstants.LEFT";
    }

    private static String declType(Node n) {
        switch (n.type) {
            case "JComboBox": return "JComboBox<String>";
            case "JList": return "JList<String>";
            case "JFrame": return null;
            default: return n.type;
        }
    }

    private static String createExpr(Node n) {
        String t = q(n.get("text", ""));
        switch (n.type) {
            case "JLabel": return "new JLabel(" + t + ", " + alignConst(n.get("align", "Left")) + ")";
            case "JButton": return "new JButton(" + t + ")";
            case "JToggleButton": return "new JToggleButton(" + t + ", " + n.getb("selected", false) + ")";
            case "JCheckBox": return "new JCheckBox(" + t + ", " + n.getb("selected", false) + ")";
            case "JRadioButton": return "new JRadioButton(" + t + ", " + n.getb("selected", false) + ")";
            case "JTextField": return "new JTextField(" + t + ", " + n.geti("columns", 10) + ")";
            case "JPasswordField": return "new JPasswordField(" + t + ", " + n.geti("columns", 10) + ")";
            case "JTextArea": return "new JTextArea(" + t + ", " + n.geti("rows", 5) + ", " + n.geti("columns", 20) + ")";
            case "JComboBox": return "new JComboBox<>(" + arr(n.get("items", "")) + ")";
            case "JList": return "new JList<>(" + arr(n.get("items", "")) + ")";
            case "JTable": return "new JTable(new DefaultTableModel(" + arr(n.get("columns", "A;B;C")) + ", " + Math.max(0, n.geti("rows", 3)) + "))";
            case "JSlider": return "new JSlider(" + n.geti("min", 0) + ", " + n.geti("max", 100) + ", " + n.geti("value", 50) + ")";
            case "JProgressBar": return "new JProgressBar(" + n.geti("min", 0) + ", " + n.geti("max", 100) + ")";
            case "JSpinner": return "new JSpinner()";
            case "JSeparator": return "new JSeparator(" + (n.get("orientation", "Horizontal").equals("Vertical") ? "SwingConstants.VERTICAL" : "SwingConstants.HORIZONTAL") + ")";
            case "JScrollPane": return "new JScrollPane()";
            case "JTabbedPane": return "new JTabbedPane(JTabbedPane." + n.get("tabPlacement", "Top").toUpperCase() + ")";
            case "JSplitPane": return "new JSplitPane(JSplitPane." + (n.get("orientation", "Horizontal").equals("Vertical") ? "VERTICAL_SPLIT" : "HORIZONTAL_SPLIT") + ")";
            default: return "new JPanel()";
        }
    }

    private static String layoutExpr(Node n, String containerExpr) {
        String l = n.layout();
        int hg = n.geti("hgap", 5), vg = n.geti("vgap", 5);
        if (l.equals("Absolute")) return "null";
        if (l.equals("Border")) return "new BorderLayout(" + hg + ", " + vg + ")";
        if (l.equals("Grid")) {
            int r = n.geti("rows", 1), c = n.geti("cols", 0);
            if (r == 0 && c == 0) r = 1;
            return "new GridLayout(" + r + ", " + c + ", " + hg + ", " + vg + ")";
        }
        if (l.equals("GridBag")) return "new GridBagLayout()";
        if (l.equals("BoxX")) return "new BoxLayout(" + containerExpr + ", BoxLayout.X_AXIS)";
        if (l.equals("BoxY")) return "new BoxLayout(" + containerExpr + ", BoxLayout.Y_AXIS)";
        String a = n.get("align", "Center");
        return "new FlowLayout(FlowLayout." + (a.equals("Left") ? "LEFT" : a.equals("Right") ? "RIGHT" : "CENTER") + ", " + hg + ", " + vg + ")";
    }

    public static String view(Project p) {
        Node root = p.root;
        String cls = root.name;
        List<Node> all = new ArrayList<Node>();
        collect(root, all);
        boolean hasModel = false;
        for (Node n : all) if (n.type.equals("JTable")) hasModel = true;
        StringBuilder sb = new StringBuilder();
        sb.append("import javax.swing.*;\nimport java.awt.*;\n");
        if (hasModel) sb.append("import javax.swing.table.DefaultTableModel;\n");
        sb.append("\n/**\n * INTERFAZ generada por Swing Studio: solo estructura (qué componentes hay y dónde).\n");
        sb.append(" * El aspecto (colores, fuentes, bordes) está en ").append(cls).append("Theme.java.\n */\n");
        sb.append("public class ").append(cls).append(" extends JFrame {\n\n");
        for (Node n : all) {
            if (n == root) continue;
            sb.append("    private ").append(declType(n)).append(" ").append(n.name).append(";\n");
        }
        sb.append("\n    public ").append(cls).append("() {\n        initComponents();\n        ").append(cls).append("Theme.apply(this);\n    }\n\n");
        sb.append("    private void initComponents() {\n");
        sb.append("        setTitle(").append(q(root.get("title", cls))).append(");\n");
        sb.append("        setDefaultCloseOperation(EXIT_ON_CLOSE);\n");
        sb.append("        setResizable(").append(root.getb("resizable", true)).append(");\n");
        sb.append("        getContentPane().setName(").append(q(root.name)).append(");\n");
        boolean gb = false;
        for (Node n : all) if (n.takesLayout() && n.layout().equals("GridBag") && !n.children.isEmpty()) gb = true;
        if (gb) sb.append("        GridBagConstraints gbc;\n");
        sb.append("        getContentPane().setLayout(").append(layoutExpr(root, "getContentPane()")).append(");\n");
        for (Node ch : root.children) gen(ch, root, "getContentPane()", sb);
        sb.append("        setSize(").append(root.w).append(", ").append(root.h).append(");\n");
        sb.append("        setLocationRelativeTo(null);\n    }\n\n");
        sb.append("    public static void main(String[] args) {\n");
        sb.append("        SwingUtilities.invokeLater(() -> new ").append(cls).append("().setVisible(true));\n    }\n}\n");
        return sb.toString();
    }

    private static void collect(Node n, List<Node> out) {
        out.add(n);
        for (Node c : n.children) collect(c, out);
    }

    private static void gen(Node n, Node parent, String pv, StringBuilder sb) {
        String v = n.name;
        sb.append("\n        ").append(v).append(" = ").append(createExpr(n)).append(";\n");
        sb.append("        ").append(v).append(".setName(").append(q(v)).append(");\n");
        if (n.type.equals("JSpinner") && n.geti("value", 0) != 0) sb.append("        ").append(v).append(".setValue(").append(n.geti("value", 0)).append(");\n");
        if (n.type.equals("JProgressBar")) sb.append("        ").append(v).append(".setValue(").append(n.geti("value", 40)).append(");\n");
        if (n.type.equals("JSplitPane")) sb.append("        ").append(v).append(".setDividerLocation(").append(n.geti("dividerLocation", 150)).append(");\n");
        if (!n.get("tooltip", "").isEmpty()) sb.append("        ").append(v).append(".setToolTipText(").append(q(n.get("tooltip", ""))).append(");\n");
        if (!n.getb("enabled", true)) sb.append("        ").append(v).append(".setEnabled(false);\n");
        if (!n.getb("visible", true)) sb.append("        ").append(v).append(".setVisible(false);\n");
        int pw = n.geti("prefW", 0), ph = n.geti("prefH", 0);
        if (pw > 0 || ph > 0) {
            sb.append("        ").append(v).append(".setPreferredSize(new Dimension(")
              .append(pw > 0 ? String.valueOf(pw) : v + ".getPreferredSize().width").append(", ")
              .append(ph > 0 ? String.valueOf(ph) : v + ".getPreferredSize().height").append("));\n");
        }
        if (n.takesLayout()) sb.append("        ").append(v).append(".setLayout(").append(layoutExpr(n, v)).append(");\n");
        for (int i = 0; i < n.children.size(); i++) gen(n.children.get(i), n, v, sb);
        // añadir al padre
        String pt = parent.type;
        int idx = parent.children.indexOf(n);
        if (pt.equals("JScrollPane")) sb.append("        ").append(pv).append(".setViewportView(").append(v).append(");\n");
        else if (pt.equals("JTabbedPane")) sb.append("        ").append(pv).append(".addTab(").append(q(n.get("tabTitle", n.name))).append(", ").append(v).append(");\n");
        else if (pt.equals("JSplitPane")) sb.append("        ").append(pv).append(idx == 0 ? ".setLeftComponent(" : ".setRightComponent(").append(v).append(");\n");
        else {
            String l = parent.layout();
            if (l.equals("Absolute")) {
                sb.append("        ").append(v).append(".setBounds(").append(n.x).append(", ").append(n.y).append(", ").append(n.w).append(", ").append(n.h).append(");\n");
                sb.append("        ").append(pv).append(".add(").append(v).append(");\n");
            } else if (l.equals("Border")) {
                sb.append("        ").append(pv).append(".add(").append(v).append(", BorderLayout.").append(n.get("region", "Center").toUpperCase()).append(");\n");
            } else if (l.equals("GridBag")) {
                sb.append("        gbc = new GridBagConstraints();\n");
                sb.append("        gbc.gridx = ").append(n.geti("gridx", 0)).append("; gbc.gridy = ").append(n.geti("gridy", 0)).append(";\n");
                if (n.geti("gridwidth", 1) != 1 || n.geti("gridheight", 1) != 1)
                    sb.append("        gbc.gridwidth = ").append(n.geti("gridwidth", 1)).append("; gbc.gridheight = ").append(n.geti("gridheight", 1)).append(";\n");
                if (!n.get("fill", "None").equals("None")) sb.append("        gbc.fill = GridBagConstraints.").append(n.get("fill", "None").toUpperCase()).append(";\n");
                if (!n.get("anchor", "Center").equals("Center")) sb.append("        gbc.anchor = GridBagConstraints.").append(n.get("anchor", "Center").toUpperCase()).append(";\n");
                if (n.getd("weightx", 0) != 0 || n.getd("weighty", 0) != 0)
                    sb.append("        gbc.weightx = ").append(n.getd("weightx", 0)).append("; gbc.weighty = ").append(n.getd("weighty", 0)).append(";\n");
                int in = n.geti("insets", 3);
                if (in > 0) sb.append("        gbc.insets = new Insets(").append(in).append(", ").append(in).append(", ").append(in).append(", ").append(in).append(");\n");
                if (n.geti("ipadx", 0) != 0 || n.geti("ipady", 0) != 0)
                    sb.append("        gbc.ipadx = ").append(n.geti("ipadx", 0)).append("; gbc.ipady = ").append(n.geti("ipady", 0)).append(";\n");
                sb.append("        ").append(pv).append(".add(").append(v).append(", gbc);\n");
            } else sb.append("        ").append(pv).append(".add(").append(v).append(");\n");
        }
    }

    // ------------------------------------------------------------------ TEMA

    private static String rgb(java.awt.Color c) { return c == null ? "null" : String.format("0x%06X", c.getRGB() & 0xFFFFFF); }

    public static String theme(Project p) {
        String cls = p.root.name + "Theme";
        StringBuilder sb = new StringBuilder();
        sb.append("import javax.swing.*;\nimport javax.swing.border.Border;\nimport java.awt.*;\nimport java.util.*;\n\n");
        sb.append("/**\n * DISEÑO generado por Swing Studio: colores, fuentes y bordes.\n");
        sb.append(" * No contiene componentes: si cambias este archivo cambia el aspecto sin tocar la interfaz.\n");
        sb.append(" * Un estilo con el nombre de una clase (JButton, JLabel...) se aplica a todos los de ese tipo;\n");
        sb.append(" * los demás se asignan por el nombre del componente en ASSIGN.\n */\n");
        sb.append("public final class ").append(cls).append(" {\n    private ").append(cls).append("() {}\n\n");
        sb.append("    /** nombre del componente -> nombre del estilo */\n");
        sb.append("    private static final Map<String, String> ASSIGN = new HashMap<>();\n    static {\n");
        final StringBuilder as = new StringBuilder();
        p.root.walk(new java.util.function.Consumer<Node>() {
            public void accept(Node n) {
                if (!n.style.isEmpty() && !n.style.equals(n.type)) as.append("        ASSIGN.put(").append(q(n.name)).append(", ").append(q(n.style)).append(");\n");
            }
        });
        sb.append(as).append("    }\n\n");
        sb.append("    public static void apply(JFrame frame) {\n        walk(frame.getContentPane(), \"JFrame\");\n    }\n\n");
        sb.append("    private static void walk(Component c, String type) {\n");
        sb.append("        if (type == null) type = c.getClass().getSimpleName();\n");
        sb.append("        style(c, type);\n        style(c, ASSIGN.get(c.getName()));\n");
        sb.append("        if (c instanceof Container) for (Component k : ((Container) c).getComponents()) walk(k, null);\n    }\n\n");
        sb.append("    private static void style(Component c, String name) {\n        if (name == null) return;\n        switch (name) {\n");
        for (Style s : p.styles.values()) {
            sb.append("            case ").append(q(s.name)).append(":\n                paint(c, ").append(rgb(s.bg)).append(", ").append(rgb(s.fg)).append(", ")
              .append(q(s.fontFamily)).append(", ").append(s.fontSize).append(", ").append(q(s.fontStyle)).append(", ")
              .append(q(s.borderKind)).append(", ").append(rgb(s.borderColor)).append(", ").append(s.borderWidth).append(", ").append(s.padding).append(");\n                break;\n");
        }
        sb.append("            default:\n        }\n    }\n\n");
        sb.append(PAINT.replace("@@", cls));
        sb.append("}\n");
        return sb.toString();
    }

    private static final String PAINT =
        "    private static void paint(Component c, Integer bg, Integer fg, String family, int size, String fontStyle,\n" +
        "                              String borderKind, Integer borderColor, int borderWidth, int padding) {\n" +
        "        if (bg != null) {\n" +
        "            c.setBackground(new Color(bg));\n" +
        "            if (c instanceof JComponent && !(c instanceof JScrollPane)) ((JComponent) c).setOpaque(true);\n" +
        "            if (c instanceof AbstractButton) ((AbstractButton) c).setContentAreaFilled(true);\n" +
        "        }\n" +
        "        if (fg != null) c.setForeground(new Color(fg));\n" +
        "        if (!family.isEmpty() || size > 0 || !fontStyle.isEmpty()) {\n" +
        "            Font f = c.getFont();\n" +
        "            String fam = family.isEmpty() ? f.getFamily() : family;\n" +
        "            int sz = size > 0 ? size : f.getSize();\n" +
        "            int st = f.getStyle();\n" +
        "            switch (fontStyle) {\n" +
        "                case \"plain\": st = Font.PLAIN; break;\n" +
        "                case \"bold\": st = Font.BOLD; break;\n" +
        "                case \"italic\": st = Font.ITALIC; break;\n" +
        "                case \"bolditalic\": st = Font.BOLD | Font.ITALIC; break;\n" +
        "                default:\n" +
        "            }\n" +
        "            c.setFont(new Font(fam, st, sz));\n" +
        "        }\n" +
        "        if (c instanceof JComponent && (!borderKind.isEmpty() || padding > 0)) {\n" +
        "            Border b = null;\n" +
        "            Color bc = borderColor != null ? new Color(borderColor) : Color.GRAY;\n" +
        "            switch (borderKind) {\n" +
        "                case \"line\": b = BorderFactory.createLineBorder(bc, Math.max(1, borderWidth)); break;\n" +
        "                case \"empty\": b = BorderFactory.createEmptyBorder(borderWidth, borderWidth, borderWidth, borderWidth); break;\n" +
        "                case \"lowered\": b = BorderFactory.createLoweredBevelBorder(); break;\n" +
        "                case \"raised\": b = BorderFactory.createRaisedBevelBorder(); break;\n" +
        "                default:\n" +
        "            }\n" +
        "            if (padding > 0) {\n" +
        "                Border pad = BorderFactory.createEmptyBorder(padding, padding, padding, padding);\n" +
        "                b = b == null ? pad : BorderFactory.createCompoundBorder(b, pad);\n" +
        "            }\n" +
        "            ((JComponent) c).setBorder(b);\n" +
        "        }\n" +
        "    }\n";
}
