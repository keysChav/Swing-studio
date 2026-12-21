import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Proyecto abierto: INTERFAZ (árbol de Nodes) + DISEÑO (estilos), con deshacer/rehacer y guardado en 2 archivos. */
public class Project {
    public Node root;
    public final Map<String, Style> styles = new LinkedHashMap<String, Style>();
    public Node selected;
    public File uiFile;
    public boolean dirty;
    private Node clipboard;

    public interface Listener { void changed(boolean structure); }

    private final List<Listener> listeners = new ArrayList<Listener>();
    private final ArrayDeque<String> undo = new ArrayDeque<String>(), redo = new ArrayDeque<String>();

    public Project() { newBlank(); }

    public void addListener(Listener l) { listeners.add(l); }

    public void fire(boolean structure) {
        for (Listener l : new ArrayList<Listener>(listeners)) l.changed(structure);
    }

    public void newBlank() {
        root = Registry.createRoot("VentanaPrincipal");
        styles.clear();
        Themes.apply(this, "Claro");
        selected = root;
        undo.clear(); redo.clear();
        uiFile = null; dirty = false;
        fire(true);
    }

    // ---------- selección ----------
    public void select(Node n) {
        if (n == selected) return;
        selected = n;
        fire(false);
    }

    // ---------- deshacer / rehacer ----------
    private String snap() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("root", root.toMap());
        m.put("styles", Style.listToMaps(styles.values()));
        m.put("sel", pathOf(selected));
        return Json.write(m);
    }

    @SuppressWarnings("unchecked")
    private void restore(String s) {
        Map<String, Object> m = (Map<String, Object>) Json.parse(s);
        root = Node.fromMap((Map<String, Object>) m.get("root"));
        loadStyles((List<Object>) m.get("styles"));
        selected = byPath(root, (List<Object>) m.get("sel"));
    }

    private static List<Object> pathOf(Node n) {
        LinkedList<Object> p = new LinkedList<Object>();
        for (Node c = n; c != null && c.parent != null; c = c.parent) p.addFirst(c.parent.children.indexOf(c));
        return p;
    }

    private static Node byPath(Node root, List<Object> p) {
        Node n = root;
        if (p != null) for (Object o : p) {
            int i = ((Number) o).intValue();
            if (i < 0 || i >= n.children.size()) break;
            n = n.children.get(i);
        }
        return n;
    }

    /** Llamar ANTES de cambiar algo para poder deshacerlo. */
    public void begin() {
        undo.push(snap());
        while (undo.size() > 200) undo.removeLast();
        redo.clear();
        dirty = true;
    }

    /** Descarta el último begin() (cuando la edición fue rechazada). */
    public void cancelBegin() { if (!undo.isEmpty()) undo.pop(); }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }

    public void undo() {
        if (undo.isEmpty()) return;
        redo.push(snap());
        restore(undo.pop());
        dirty = true;
        fire(true);
    }

    public void redo() {
        if (redo.isEmpty()) return;
        undo.push(snap());
        restore(redo.pop());
        dirty = true;
        fire(true);
    }

    // ---------- estilos ----------
    public List<Style> stylesFor(Node n) {
        List<Style> l = new ArrayList<Style>();
        Style t = styles.get(n.type);
        if (t != null) l.add(t);
        if (!n.style.isEmpty() && !n.style.equals(n.type)) {
            Style s = styles.get(n.style);
            if (s != null) l.add(s);
        }
        return l;
    }

    @SuppressWarnings("unchecked")
    private void loadStyles(List<Object> l) {
        styles.clear();
        if (l != null) for (Object o : l) {
            Style s = Style.fromMap((Map<String, Object>) o);
            styles.put(s.name, s);
        }
    }

    // ---------- edición del árbol ----------
    public void deleteSelected() {
        Node n = selected;
        if (n == null || n.isRoot()) return;
        begin();
        Node p = n.parent;
        int i = p.children.indexOf(n);
        n.removeFromParent();
        selected = p.children.isEmpty() ? p : p.children.get(Math.min(i, p.children.size() - 1));
        fire(true);
    }

    public void duplicateSelected() {
        Node n = selected;
        if (n == null || n.isRoot()) return;
        begin();
        Node c = n.copy();
        renameAll(c);
        if (n.isAbsoluteChild()) { c.x += 12; c.y += 12; }
        n.parent.add(n.parent.children.indexOf(n) + 1, c);
        selected = c;
        fire(true);
    }

    public void moveSelected(int delta) {
        Node n = selected;
        if (n == null || n.isRoot()) return;
        int i = n.parent.children.indexOf(n), j = i + delta;
        if (j < 0 || j >= n.parent.children.size()) return;
        begin();
        n.parent.children.remove(i);
        n.parent.children.add(j, n);
        fire(true);
    }

    public void copySelected() {
        if (selected != null && !selected.isRoot()) clipboard = selected.copy();
    }

    public void cutSelected() {
        if (selected == null || selected.isRoot()) return;
        copySelected();
        deleteSelected();
    }

    public boolean canPaste() { return clipboard != null; }

    public void paste() {
        if (clipboard == null || selected == null) return;
        Node target = selected;
        while (target != null && !(target.isContainer() && target.children.size() < Registry.maxChildren(target.type))) target = target.parent;
        if (target == null) target = root;
        begin();
        Node c = clipboard.copy();
        renameAll(c);
        if (target.type.equals("JTabbedPane")) c.set("tabTitle", c.name);
        target.add(c);
        selected = c;
        fire(true);
    }

    /** Da nombres únicos a n y a todo su subárbol (respecto al proyecto actual). */
    public void renameAll(Node n) {
        final Set<String> used = new HashSet<String>();
        root.walk(new java.util.function.Consumer<Node>() { public void accept(Node x) { used.add(x.name); } });
        n.walk(new java.util.function.Consumer<Node>() {
            public void accept(Node x) {
                String base = Registry.baseName(x.type);
                int i = 1;
                while (used.contains(base + i)) i++;
                x.name = base + i;
                used.add(x.name);
            }
        });
    }

    public boolean nameTaken(String name, Node except) {
        final boolean[] r = {false};
        final String nm = name;
        final Node ex = except;
        root.walk(new java.util.function.Consumer<Node>() { public void accept(Node x) { if (x != ex && x.name.equals(nm)) r[0] = true; } });
        return r[0];
    }

    /** Cambia el layout de un contenedor y reparte las restricciones de los hijos para que no queden apilados. */
    public void applyLayout(Node n, String code) {
        n.set("layout", code);
        String[] regs = {"Center", "North", "South", "West", "East"};
        for (int i = 0; i < n.children.size(); i++) {
            Node c = n.children.get(i);
            if (code.equals("Border")) c.set("region", i < regs.length ? regs[i] : "Center");
            else if (code.equals("GridBag")) { c.set("gridx", "0"); c.set("gridy", String.valueOf(i)); }
        }
    }

    // ---------- archivos ----------
    private static String baseOf(File f) {
        String n = f.getName();
        return n.endsWith(".ui.json") ? n.substring(0, n.length() - 8) : n.replaceAll("\\.json$", "");
    }

    public static File withExt(File f) {
        return f.getName().endsWith(".ui.json") ? f : new File(f.getParentFile(), f.getName().replaceAll("\\.json$", "") + ".ui.json");
    }

    private static void write(File f, String s) throws IOException { Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8)); }
    private static String read(File f) throws IOException { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    public void save(File ui) throws IOException {
        ui = withExt(ui);
        File theme = new File(ui.getParentFile(), baseOf(ui) + ".theme.json");
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("format", "swing-studio-ui");
        m.put("version", 1);
        m.put("theme", theme.getName());
        m.put("root", root.toMap());
        write(ui, Json.write(m));
        exportTheme(theme);
        uiFile = ui;
        dirty = false;
    }

    @SuppressWarnings("unchecked")
    public void load(File ui) throws IOException {
        Map<String, Object> m = (Map<String, Object>) Json.parse(read(ui));
        Node r = Node.fromMap((Map<String, Object>) m.get("root"));
        styles.clear();
        Object t = m.get("theme");
        if (t instanceof String) {
            File tf = new File(ui.getParentFile(), (String) t);
            if (tf.exists()) importTheme(tf);
        }
        root = r;
        selected = r;
        uiFile = ui;
        undo.clear(); redo.clear();
        dirty = false;
        fire(true);
    }

    public void exportTheme(File f) throws IOException {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("format", "swing-studio-theme");
        m.put("version", 1);
        m.put("styles", Style.listToMaps(styles.values()));
        write(f, Json.write(m));
    }

    @SuppressWarnings("unchecked")
    public void importTheme(File f) throws IOException {
        Map<String, Object> m = (Map<String, Object>) Json.parse(read(f));
        loadStyles((List<Object>) m.get("styles"));
    }
}
