import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Tabla de propiedades del componente seleccionado: INTERFAZ arriba y DISEÑO (estilo) abajo. */
public final class PropertiesPanel extends JPanel {
    private static final String NONE = "(ninguno)";

    private static final class Row {
        String label, kind = "text";
        String[] choices = new String[0];
        boolean header, readOnly;
        Supplier<Object> get;
        Function<String, Boolean> set;
    }

    private final Project project;
    private final List<Row> rows = new ArrayList<Row>();
    private final JTable table;
    private final AbstractTableModel model;

    public PropertiesPanel(Project p, final Runnable openStyles) {
        super(new BorderLayout());
        this.project = p;
        model = new AbstractTableModel() {
            public int getRowCount() { return rows.size(); }
            public int getColumnCount() { return 2; }
            public String getColumnName(int c) { return c == 0 ? "Propiedad" : "Valor"; }
            public Object getValueAt(int r, int c) {
                Row row = rows.get(r);
                if (c == 0) return row.label;
                return row.header ? "" : row.get.get();
            }
            @Override public boolean isCellEditable(int r, int c) {
                Row row = rows.get(r);
                return c == 1 && !row.header && !row.readOnly;
            }
            @Override public void setValueAt(Object v, int r, int c) {
                Row row = rows.get(r);
                if (row.header || row.readOnly || row.set == null) return;
                String s = String.valueOf(v);
                if (s.equals(String.valueOf(row.get.get()))) return;
                project.begin();
                if (row.set.apply(s)) project.fire(true);
                else project.cancelBegin();
                SwingUtilities.invokeLater(new Runnable() { public void run() { reload(); } });
            }
        };
        table = new JTable(model) {
            private final Rend rend = new Rend();
            @Override public TableCellRenderer getCellRenderer(int r, int c) { return rend; }
            @Override public TableCellEditor getCellEditor(int r, int c) {
                if (c != 1 || r >= rows.size()) return super.getCellEditor(r, c);
                Row row = rows.get(r);
                if (row.kind.equals("choice")) {
                    JComboBox<String> cb = new JComboBox<String>(row.choices);
                    cb.setBackground(Ui.FIELD);
                    cb.setForeground(Ui.FG);
                    return new DefaultCellEditor(cb);
                }
                if (row.kind.equals("bool")) {
                    JCheckBox ck = new JCheckBox();
                    ck.setBackground(Ui.FIELD);
                    ck.setHorizontalAlignment(SwingConstants.LEFT);
                    DefaultCellEditor ed = new DefaultCellEditor(ck);
                    ed.setClickCountToStart(1);
                    return ed;
                }
                JTextField tf = new JTextField();
                tf.setBackground(new Color(0x45494A));
                tf.setForeground(Color.WHITE);
                tf.setCaretColor(Color.WHITE);
                tf.setBorder(BorderFactory.createEmptyBorder(0, 3, 0, 3));
                return new DefaultCellEditor(tf);
            }
        };
        table.setBackground(Ui.FIELD);
        table.setForeground(Ui.FG);
        table.setGridColor(Ui.LINE);
        table.setRowHeight(20);
        table.setRowSelectionAllowed(false);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(Ui.SECTION);
        table.getTableHeader().setForeground(Ui.FG);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        sp.getViewport().setBackground(Ui.FIELD);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        bottom.setBackground(Ui.BG);
        bottom.add(Ui.button("Editar estilos…", "Abrir el editor de diseño (colores, fuentes, bordes)", new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) { openStyles.run(); }
        }));
        add(StructurePanel.header("Properties"), BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        project.addListener(new Project.Listener() {
            public void changed(boolean structure) {
                SwingUtilities.invokeLater(new Runnable() { public void run() { reload(); } });
            }
        });
        reload();
    }

    private final class Rend implements TableCellRenderer {
        private final JLabel label = new JLabel();
        private final JCheckBox check = new JCheckBox();

        Rend() {
            label.setOpaque(true);
            label.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
            check.setOpaque(true);
        }

        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            Row row = rows.get(r);
            if (row.header) {
                label.setText(c == 0 ? row.label : "");
                label.setBackground(Ui.SECTION);
                label.setForeground(Ui.FG);
                label.setFont(t.getFont().deriveFont(Font.BOLD));
                return label;
            }
            label.setFont(t.getFont());
            if (c == 1 && v instanceof Boolean) {
                check.setSelected((Boolean) v);
                check.setBackground(Ui.FIELD);
                return check;
            }
            label.setText(String.valueOf(v));
            label.setBackground(Ui.FIELD);
            label.setForeground(c == 0 ? Ui.FG : row.readOnly ? Ui.MUTED : new Color(0x7FB2FF));
            return label;
        }
    }

    // ------------------------------------------------------------------ filas
    private Row header(String t) {
        Row r = new Row();
        r.label = t;
        r.header = true;
        rows.add(r);
        return r;
    }

    private Row row(String label, String kind, Supplier<Object> get, Function<String, Boolean> set) {
        Row r = new Row();
        r.label = label;
        r.kind = kind;
        r.get = get;
        r.set = set;
        rows.add(r);
        return r;
    }

    private Row propRow(final Node n, final Registry.Prop p) {
        Supplier<Object> get;
        if (p.kind.equals("bool")) get = new Supplier<Object>() { public Object get() { return Boolean.valueOf(n.getb(p.key, p.def.equals("true"))); } };
        else get = new Supplier<Object>() { public Object get() { return n.get(p.key, p.def); } };
        Function<String, Boolean> set = new Function<String, Boolean>() {
            public Boolean apply(String s) {
                if (p.kind.equals("int")) {
                    try { Integer.parseInt(s.trim()); } catch (Exception e) { return false; }
                    s = s.trim();
                } else if (p.key.equals("weightx") || p.key.equals("weighty")) {
                    try { Double.parseDouble(s.trim()); } catch (Exception e) { return false; }
                    s = s.trim();
                }
                n.set(p.key, s);
                return true;
            }
        };
        Row r = row(p.label, p.kind, get, set);
        r.choices = p.choices;
        return r;
    }

    private Row intField(String label, final java.util.function.IntSupplier get, final java.util.function.IntConsumer set, final int min) {
        return row(label, "int", new Supplier<Object>() { public Object get2() { return null; } public Object get() { return String.valueOf(get.getAsInt()); } },
            new Function<String, Boolean>() {
                public Boolean apply(String s) {
                    try { set.accept(Math.max(min, Integer.parseInt(s.trim()))); return true; } catch (Exception e) { return false; }
                }
            });
    }

    public void reload() {
        if (table.isEditing() && table.getCellEditor() != null) table.getCellEditor().cancelCellEditing();
        rows.clear();
        final Node n = project.selected;
        if (n != null) {
            header("Componente");
            row("Variable", "text", new Supplier<Object>() { public Object get() { return n.name; } }, new Function<String, Boolean>() {
                public Boolean apply(String s) {
                    s = s.trim();
                    if (!Registry.isIdent(s)) { JOptionPane.showMessageDialog(PropertiesPanel.this, "«" + s + "» no es un nombre de variable Java válido."); return false; }
                    if (project.nameTaken(s, n)) { JOptionPane.showMessageDialog(PropertiesPanel.this, "Ya existe un componente llamado «" + s + "»."); return false; }
                    n.name = s;
                    return true;
                }
            });
            row("Clase", "text", new Supplier<Object>() { public Object get() { return "javax.swing." + n.type; } }, null).readOnly = true;

            if (n.isRoot()) {
                header("Ventana");
                intField("Ancho", new java.util.function.IntSupplier() { public int getAsInt() { return n.w; } }, new java.util.function.IntConsumer() { public void accept(int v) { n.w = v; } }, 100);
                intField("Alto", new java.util.function.IntSupplier() { public int getAsInt() { return n.h; } }, new java.util.function.IntConsumer() { public void accept(int v) { n.h = v; } }, 100);
            } else if (n.isAbsoluteChild()) {
                header("Posición (Absolute layout)");
                intField("x", new java.util.function.IntSupplier() { public int getAsInt() { return n.x; } }, new java.util.function.IntConsumer() { public void accept(int v) { n.x = v; } }, -5000);
                intField("y", new java.util.function.IntSupplier() { public int getAsInt() { return n.y; } }, new java.util.function.IntConsumer() { public void accept(int v) { n.y = v; } }, -5000);
                intField("Ancho", new java.util.function.IntSupplier() { public int getAsInt() { return n.w; } }, new java.util.function.IntConsumer() { public void accept(int v) { n.w = v; } }, 1);
                intField("Alto", new java.util.function.IntSupplier() { public int getAsInt() { return n.h; } }, new java.util.function.IntConsumer() { public void accept(int v) { n.h = v; } }, 1);
            } else {
                List<Registry.Prop> cp = Registry.constraintProps(n);
                if (!cp.isEmpty()) {
                    header("Restricciones (" + (n.parent.type.equals("JTabbedPane") ? "pestaña" : n.parent.layout()) + ")");
                    for (Registry.Prop p : cp) propRow(n, p);
                }
            }

            header("Propiedades");
            for (Registry.Prop p : Registry.typeProps(n.type)) propRow(n, p);
            for (Registry.Prop p : Registry.layoutProps(n.type)) if (p.visibleFor(n)) propRow(n, p);
            for (Registry.Prop p : Registry.commonProps(n.type)) propRow(n, p);

            header("Diseño (se guarda en el tema)");
            List<String> names = new ArrayList<String>();
            names.add(NONE);
            for (String s : project.styles.keySet()) if (!Registry.isContainer(s) && !isTypeName(s)) names.add(s);
            Row st = row("Estilo", "choice", new Supplier<Object>() { public Object get() { return n.style.isEmpty() ? NONE : n.style; } }, new Function<String, Boolean>() {
                public Boolean apply(String s) { n.style = s.equals(NONE) ? "" : s; return true; }
            });
            st.choices = names.toArray(new String[0]);
            row("Estilo por tipo", "text", new Supplier<Object>() {
                public Object get() { return project.styles.containsKey(n.type) ? n.type + "  ✔" : "— (crea un estilo llamado " + n.type + ")"; }
            }, null).readOnly = true;
        }
        model.fireTableDataChanged();
    }

    private static boolean isTypeName(String s) {
        if (s.equals("JFrame")) return true;
        for (String t : Registry.CONTAINERS) if (t.equals(s)) return true;
        for (String t : Registry.CONTROLS) if (t.equals(s)) return true;
        return false;
    }
}
