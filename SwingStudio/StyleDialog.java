import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/** Editor de DISEÑO: crea estilos (colores, fuente, borde) y los aplica en vivo. Se guardan en el archivo de tema. */
public final class StyleDialog extends JDialog {
    private static final String[] FONT_STYLES = {"(igual)", "Normal", "Negrita", "Cursiva", "Negrita cursiva"};
    private static final String[] FONT_CODES = {"", "plain", "bold", "italic", "bolditalic"};
    private static final String[] BORDERS = {"(igual)", "Ninguno", "Línea", "Vacío", "Hundido", "Elevado"};
    private static final String[] BORDER_CODES = {"", "none", "line", "empty", "lowered", "raised"};

    private final Project project;
    private final DefaultListModel<String> listModel = new DefaultListModel<String>();
    private final JList<String> list = new JList<String>(listModel);
    private boolean updating;

    private final ColorField bg = new ColorField("Fondo"), fg = new ColorField("Texto"), bc = new ColorField("Color del borde");
    private final JComboBox<String> family = new JComboBox<String>();
    private final JSpinner size = new JSpinner(new SpinnerNumberModel(0, 0, 200, 1));
    private final JComboBox<String> fstyle = new JComboBox<String>(FONT_STYLES);
    private final JComboBox<String> border = new JComboBox<String>(BORDERS);
    private final JSpinner bwidth = new JSpinner(new SpinnerNumberModel(1, 0, 20, 1));
    private final JSpinner padding = new JSpinner(new SpinnerNumberModel(0, 0, 60, 1));
    private final JLabel info = new JLabel(" ");

    public StyleDialog(Frame owner, Project p) {
        super(owner, "Editor de estilos (diseño)", false);
        this.project = p;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        project.begin();

        family.addItem("(igual)");
        for (String f : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) family.addItem(f);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(new ListSelectionListener() {
            public void valueChanged(ListSelectionEvent e) { if (!e.getValueIsAdjusting()) load(); }
        });
        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.add(new JLabel("Estilos del tema"), BorderLayout.NORTH);
        left.add(new JScrollPane(list), BorderLayout.CENTER);
        JPanel lb = new JPanel(new GridLayout(2, 3, 3, 3));
        lb.add(btn("Nuevo", new ActionListener() { public void actionPerformed(ActionEvent e) { create(); } }));
        lb.add(btn("Duplicar", new ActionListener() { public void actionPerformed(ActionEvent e) { duplicate(); } }));
        lb.add(btn("Renombrar", new ActionListener() { public void actionPerformed(ActionEvent e) { rename(); } }));
        lb.add(btn("Eliminar", new ActionListener() { public void actionPerformed(ActionEvent e) { delete(); } }));
        lb.add(btn("Aplicar al seleccionado", new ActionListener() { public void actionPerformed(ActionEvent e) { assign(); } }));
        left.add(lb, BorderLayout.SOUTH);
        left.setPreferredSize(new Dimension(230, 400));

        JPanel form = new JPanel(new GridBagLayout());
        int y = 0;
        y = addRow(form, y, "Fondo", bg);
        y = addRow(form, y, "Texto", fg);
        y = addRow(form, y, "Fuente", family);
        y = addRow(form, y, "Tamaño (0 = igual)", size);
        y = addRow(form, y, "Estilo de fuente", fstyle);
        y = addRow(form, y, "Borde", border);
        y = addRow(form, y, "Color del borde", bc);
        y = addRow(form, y, "Grosor", bwidth);
        y = addRow(form, y, "Relleno interior", padding);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = y; g.gridwidth = 2; g.insets = new Insets(12, 4, 4, 4); g.anchor = GridBagConstraints.WEST;
        info.setForeground(Color.GRAY);
        form.add(info, g);
        g.gridy = y + 1; g.weighty = 1;
        form.add(new JLabel("<html><body style='width:300px'>Un estilo llamado <b>JButton</b>, <b>JLabel</b>, <b>JPanel</b>… se aplica a todos los componentes de ese tipo. "
            + "Los demás (p. ej. <b>primario</b>) se asignan a un componente desde la tabla de propiedades.</body></html>"), g);

        ActionListener change = new ActionListener() { public void actionPerformed(ActionEvent e) { store(); } };
        bg.onChange = change; fg.onChange = change; bc.onChange = change;
        family.addActionListener(change); fstyle.addActionListener(change); border.addActionListener(change);
        javax.swing.event.ChangeListener cl = new javax.swing.event.ChangeListener() { public void stateChanged(javax.swing.event.ChangeEvent e) { store(); } };
        size.addChangeListener(cl); bwidth.addChangeListener(cl); padding.addChangeListener(cl);

        JPanel content = new JPanel(new BorderLayout(10, 0));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(left, BorderLayout.WEST);
        content.add(form, BorderLayout.CENTER);
        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
        refreshList(null);
    }

    private static JButton btn(String t, ActionListener l) {
        JButton b = new JButton(t);
        b.addActionListener(l);
        b.setMargin(new Insets(2, 4, 2, 4));
        return b;
    }

    private int addRow(JPanel p, int y, String label, JComponent c) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = y; g.insets = new Insets(3, 4, 3, 8); g.anchor = GridBagConstraints.WEST;
        p.add(new JLabel(label), g);
        g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        p.add(c, g);
        return y + 1;
    }

    private Style current() {
        String n = list.getSelectedValue();
        return n == null ? null : project.styles.get(n);
    }

    private void refreshList(String select) {
        updating = true;
        listModel.clear();
        for (String s : project.styles.keySet()) listModel.addElement(s);
        updating = false;
        if (select != null) list.setSelectedValue(select, true);
        else if (listModel.size() > 0) list.setSelectedIndex(0);
        load();
    }

    private void load() {
        Style s = current();
        updating = true;
        boolean on = s != null;
        for (JComponent c : new JComponent[]{bg, fg, bc, family, size, fstyle, border, bwidth, padding}) c.setEnabled(on);
        if (on) {
            bg.setColor(s.bg); fg.setColor(s.fg); bc.setColor(s.borderColor);
            family.setSelectedItem(s.fontFamily.isEmpty() ? "(igual)" : s.fontFamily);
            size.setValue(s.fontSize);
            fstyle.setSelectedIndex(Math.max(0, indexOf(FONT_CODES, s.fontStyle)));
            border.setSelectedIndex(Math.max(0, indexOf(BORDER_CODES, s.borderKind)));
            bwidth.setValue(s.borderWidth);
            padding.setValue(s.padding);
            info.setText(isType(s.name) ? "Se aplica a todos los componentes de tipo " + s.name : "Estilo con nombre: asígnalo a componentes concretos");
        }
        updating = false;
    }

    private static boolean isType(String n) {
        if (n.equals("JFrame")) return true;
        for (String t : Registry.CONTAINERS) if (t.equals(n)) return true;
        for (String t : Registry.CONTROLS) if (t.equals(n)) return true;
        return false;
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return 0;
    }

    private void store() {
        if (updating) return;
        Style s = current();
        if (s == null) return;
        s.bg = bg.getColor(); s.fg = fg.getColor(); s.borderColor = bc.getColor();
        Object f = family.getSelectedItem();
        s.fontFamily = f == null || f.equals("(igual)") ? "" : f.toString();
        s.fontSize = (Integer) size.getValue();
        s.fontStyle = FONT_CODES[Math.max(0, fstyle.getSelectedIndex())];
        s.borderKind = BORDER_CODES[Math.max(0, border.getSelectedIndex())];
        s.borderWidth = (Integer) bwidth.getValue();
        s.padding = (Integer) padding.getValue();
        project.dirty = true;
        project.fire(true);
    }

    private String askName(String title, String def) {
        String n = (String) JOptionPane.showInputDialog(this, "Nombre del estilo.\nUsa JButton, JLabel, JPanel… para aplicarlo por tipo.", title, JOptionPane.PLAIN_MESSAGE, null, null, def);
        if (n == null) return null;
        n = n.trim();
        if (n.isEmpty()) return null;
        return n;
    }

    private void create() {
        String n = askName("Nuevo estilo", "miEstilo");
        if (n == null) return;
        if (project.styles.containsKey(n)) { JOptionPane.showMessageDialog(this, "Ya existe ese estilo."); return; }
        project.styles.put(n, new Style(n));
        project.fire(true);
        refreshList(n);
    }

    private void duplicate() {
        Style s = current();
        if (s == null) return;
        String n = askName("Duplicar estilo", s.name + "2");
        if (n == null || project.styles.containsKey(n)) return;
        project.styles.put(n, s.copy(n));
        project.fire(true);
        refreshList(n);
    }

    private void rename() {
        final Style s = current();
        if (s == null) return;
        final String old = s.name;
        String n = askName("Renombrar estilo", old);
        if (n == null || n.equals(old) || project.styles.containsKey(n)) return;
        List<Style> all = new ArrayList<Style>(project.styles.values());
        project.styles.clear();
        for (Style x : all) {
            if (x == s) x.name = n;
            project.styles.put(x.name, x);
        }
        final String nn = n;
        project.root.walk(new java.util.function.Consumer<Node>() { public void accept(Node x) { if (x.style.equals(old)) x.style = nn; } });
        project.fire(true);
        refreshList(n);
    }

    private void delete() {
        Style s = current();
        if (s == null) return;
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar el estilo «" + s.name + "»?", "Eliminar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        final String nm = s.name;
        project.styles.remove(nm);
        project.root.walk(new java.util.function.Consumer<Node>() { public void accept(Node x) { if (x.style.equals(nm)) x.style = ""; } });
        project.fire(true);
        refreshList(null);
    }

    private void assign() {
        Style s = current();
        Node n = project.selected;
        if (s == null || n == null) return;
        n.style = isType(s.name) ? "" : s.name;
        project.fire(true);
        info.setText(isType(s.name) ? "«" + s.name + "» ya se aplica por tipo" : "«" + s.name + "» asignado a " + n.name);
    }

    /** Botón con muestra de color + quitar. */
    private static final class ColorField extends JPanel {
        private Color color;
        private final JButton pick = new JButton("(igual)");
        ActionListener onChange;

        ColorField(final String title) {
            super(new BorderLayout(4, 0));
            pick.setHorizontalAlignment(SwingConstants.LEFT);
            JButton clear = new JButton("✕");
            clear.setMargin(new Insets(1, 5, 1, 5));
            clear.setToolTipText("Quitar (usar el valor por defecto)");
            add(pick, BorderLayout.CENTER);
            add(clear, BorderLayout.EAST);
            pick.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    Color c = JColorChooser.showDialog(ColorField.this, title, color != null ? color : Color.WHITE);
                    if (c != null) { setColor(c); fireChange(); }
                }
            });
            clear.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { setColor(null); fireChange(); } });
        }

        private void fireChange() { if (onChange != null) onChange.actionPerformed(new ActionEvent(this, 0, "color")); }

        Color getColor() { return color; }

        void setColor(Color c) {
            color = c;
            pick.setText(c == null ? "(igual)" : Style.hex(c));
            pick.setIcon(c == null ? null : new Icon() {
                public void paintIcon(Component cc, Graphics g, int x, int y) { g.setColor(color); g.fillRect(x, y, 14, 14); g.setColor(Color.GRAY); g.drawRect(x, y, 14, 14); }
                public int getIconWidth() { return 15; }
                public int getIconHeight() { return 15; }
            });
        }

        @Override public void setEnabled(boolean b) {
            super.setEnabled(b);
            for (Component c : getComponents()) c.setEnabled(b);
        }
    }
}
