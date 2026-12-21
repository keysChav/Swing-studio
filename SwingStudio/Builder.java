import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.IdentityHashMap;
import java.util.Map;

/** Convierte el modelo (Node) en componentes Swing reales. Se usa en el lienzo y en la vista previa. */
public final class Builder {
    public final Map<Component, Node> compToNode = new IdentityHashMap<Component, Node>();
    public final Map<Node, Component> nodeToComp = new IdentityHashMap<Node, Component>();
    private final Project project;
    private final boolean design;

    /** design=true: modo editor (paneles vacíos visibles, nada se oculta). */
    public Builder(Project project, boolean design) {
        this.project = project;
        this.design = design;
    }

    public JComponent build(Node n) {
        JComponent c = create(n);
        compToNode.put(c, n);
        nodeToComp.put(n, c);
        c.setName(n.name);
        String tt = n.get("tooltip", "");
        if (!tt.isEmpty()) c.setToolTipText(tt);
        if (!n.getb("enabled", true)) c.setEnabled(false);
        if (!design && !n.getb("visible", true)) c.setVisible(false);
        fill(c, n);
        for (Style s : project.stylesFor(n)) s.apply(c);
        int pw = n.geti("prefW", 0), ph = n.geti("prefH", 0);
        if (pw > 0 || ph > 0) {
            Dimension d = c.getPreferredSize();
            c.setPreferredSize(new Dimension(pw > 0 ? pw : d.width, ph > 0 ? ph : d.height));
        } else if (design && n.isContainer() && n.children.isEmpty() && !n.isRoot()) {
            c.setPreferredSize(new Dimension(60, 40));
        }
        return c;
    }

    static String[] split(String s) { return s.isEmpty() ? new String[0] : s.split(";", -1); }

    static int align(String a) {
        return a.equals("Right") ? SwingConstants.RIGHT : a.equals("Center") ? SwingConstants.CENTER : SwingConstants.LEFT;
    }

    private JComponent create(Node n) {
        String t = n.get("text", "");
        switch (n.type) {
            case "JLabel": return new JLabel(t, align(n.get("align", "Left")));
            case "JButton": return new JButton(t);
            case "JToggleButton": return new JToggleButton(t, n.getb("selected", false));
            case "JCheckBox": return new JCheckBox(t, n.getb("selected", false));
            case "JRadioButton": return new JRadioButton(t, n.getb("selected", false));
            case "JTextField": return new JTextField(t, n.geti("columns", 10));
            case "JPasswordField": return new JPasswordField(t, n.geti("columns", 10));
            case "JTextArea": return new JTextArea(t, n.geti("rows", 5), n.geti("columns", 20));
            case "JComboBox": return new JComboBox<String>(split(n.get("items", "")));
            case "JList": return new JList<String>(split(n.get("items", "")));
            case "JTable": return new JTable(new DefaultTableModel(split(n.get("columns", "A;B;C")), Math.max(0, n.geti("rows", 3))));
            case "JSlider": return new JSlider(n.geti("min", 0), n.geti("max", 100), n.geti("value", 50));
            case "JProgressBar": {
                JProgressBar p = new JProgressBar(n.geti("min", 0), n.geti("max", 100));
                p.setValue(n.geti("value", 40));
                return p;
            }
            case "JSpinner": {
                JSpinner s = new JSpinner();
                s.setValue(Integer.valueOf(n.geti("value", 0)));
                return s;
            }
            case "JSeparator": return new JSeparator(n.get("orientation", "Horizontal").equals("Vertical") ? SwingConstants.VERTICAL : SwingConstants.HORIZONTAL);
            case "JScrollPane": return new JScrollPane();
            case "JTabbedPane": return new JTabbedPane(Registry.constant(JTabbedPane.class, n.get("tabPlacement", "Top"), SwingConstants.TOP));
            case "JSplitPane": return new JSplitPane(n.get("orientation", "Horizontal").equals("Vertical") ? JSplitPane.VERTICAL_SPLIT : JSplitPane.HORIZONTAL_SPLIT);
            default: return new JPanel(); // JPanel y la raíz (contentPane)
        }
    }

    private void fill(JComponent c, Node n) {
        switch (n.type) {
            case "JScrollPane":
                if (!n.children.isEmpty()) ((JScrollPane) c).setViewportView(build(n.children.get(0)));
                return;
            case "JTabbedPane": {
                JTabbedPane tp = (JTabbedPane) c;
                for (Node ch : n.children) tp.addTab(ch.get("tabTitle", ch.name), build(ch));
                if (!n.children.isEmpty()) tp.setSelectedIndex(Math.max(0, Math.min(n.tabSel, n.children.size() - 1)));
                return;
            }
            case "JSplitPane": {
                JSplitPane sp = (JSplitPane) c;
                sp.setLeftComponent(n.children.size() > 0 ? build(n.children.get(0)) : new JPanel());
                sp.setRightComponent(n.children.size() > 1 ? build(n.children.get(1)) : new JPanel());
                sp.setDividerLocation(n.geti("dividerLocation", 150));
                return;
            }
            case "JPanel":
            case "JFrame":
                break;
            default:
                return;
        }
        setLayout(c, n);
        String l = n.layout();
        for (Node ch : n.children) {
            JComponent cc = build(ch);
            if (l.equals("Absolute")) {
                cc.setBounds(ch.x, ch.y, ch.w, ch.h);
                c.add(cc);
            } else if (l.equals("Border")) {
                c.add(cc, ch.get("region", "Center"));
            } else if (l.equals("GridBag")) {
                c.add(cc, gbc(ch));
            } else c.add(cc);
        }
    }

    public static GridBagConstraints gbc(Node ch) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = ch.geti("gridx", 0);
        g.gridy = ch.geti("gridy", 0);
        g.gridwidth = Math.max(1, ch.geti("gridwidth", 1));
        g.gridheight = Math.max(1, ch.geti("gridheight", 1));
        g.fill = Registry.constant(GridBagConstraints.class, ch.get("fill", "None"), GridBagConstraints.NONE);
        g.anchor = Registry.constant(GridBagConstraints.class, ch.get("anchor", "Center"), GridBagConstraints.CENTER);
        g.weightx = ch.getd("weightx", 0);
        g.weighty = ch.getd("weighty", 0);
        int i = ch.geti("insets", 3);
        g.insets = new Insets(i, i, i, i);
        g.ipadx = ch.geti("ipadx", 0);
        g.ipady = ch.geti("ipady", 0);
        return g;
    }

    private void setLayout(JComponent c, Node n) {
        String l = n.layout();
        int hg = n.geti("hgap", 5), vg = n.geti("vgap", 5);
        if (l.equals("Absolute")) c.setLayout(null);
        else if (l.equals("Border")) c.setLayout(new BorderLayout(hg, vg));
        else if (l.equals("Grid")) {
            int r = n.geti("rows", 1), co = n.geti("cols", 0);
            if (r == 0 && co == 0) r = 1;
            c.setLayout(new GridLayout(r, co, hg, vg));
        } else if (l.equals("GridBag")) c.setLayout(new GridBagLayout());
        else if (l.equals("BoxX")) c.setLayout(new BoxLayout(c, BoxLayout.X_AXIS));
        else if (l.equals("BoxY")) c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        else {
            String a = n.get("align", "Center");
            c.setLayout(new FlowLayout(a.equals("Left") ? FlowLayout.LEFT : a.equals("Right") ? FlowLayout.RIGHT : FlowLayout.CENTER, hg, vg));
        }
    }
}
