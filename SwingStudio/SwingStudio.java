import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Swing Studio: editor visual de interfaces Java Swing.
 *  - INTERFAZ (estructura) y DISEÑO (estilos/tema) se editan, se guardan y se exportan por separado.
 *  - Compilar:  javac *.java      Ejecutar:  java SwingStudio
 */
public final class SwingStudio extends JFrame {
    private final Project project = new Project();
    private final DesignCanvas canvas = new DesignCanvas(project);
    private final JTabbedPane modeTabs = new JTabbedPane(JTabbedPane.BOTTOM);
    private final JTextArea viewSrc = code(), themeSrc = code();
    private final JTabbedPane srcTabs = new JTabbedPane();
    private StyleDialog styleDialog;

    private static JTextArea code() {
        JTextArea t = new JTextArea();
        t.setEditable(false);
        t.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        t.setBackground(new Color(0x1E1F22));
        t.setForeground(new Color(0xD8DEE9));
        t.setCaretColor(Color.WHITE);
        t.setTabSize(4);
        return t;
    }

    public SwingStudio() {
        super("Swing Studio");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { if (confirmDiscard()) System.exit(0); }
        });
        getContentPane().setBackground(Ui.BG);
        canvas.popupFactory = new java.util.function.Supplier<JPopupMenu>() { public JPopupMenu get() { return buildPopup(); } };

        StructurePanel structure = new StructurePanel(project, canvas.popupFactory);
        PropertiesPanel props = new PropertiesPanel(project, new Runnable() { public void run() { openStyles(); } });
        PalettePanel palette = new PalettePanel(project, canvas);

        JSplitPane left = new JSplitPane(JSplitPane.VERTICAL_SPLIT, structure, props);
        left.setResizeWeight(0.42);
        left.setDividerSize(5);
        left.setBorder(null);
        left.setBackground(Ui.BG);

        JScrollPane canvasScroll = new JScrollPane(canvas);
        canvasScroll.getViewport().setBackground(Ui.CANVAS);
        canvasScroll.setBorder(null);
        canvasScroll.getVerticalScrollBar().setUnitIncrement(16);

        JScrollPane paletteScroll = new JScrollPane(palette);
        paletteScroll.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        paletteScroll.getViewport().setBackground(Ui.BG);
        paletteScroll.setPreferredSize(new Dimension(190, 200));
        paletteScroll.getVerticalScrollBar().setUnitIncrement(16);

        srcTabs.addTab("Interfaz", new JScrollPane(viewSrc));
        srcTabs.addTab("Diseño (tema)", new JScrollPane(themeSrc));
        JPanel srcPanel = new JPanel(new BorderLayout());
        JPanel srcBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        srcBar.setBackground(Ui.BG);
        srcBar.add(Ui.button("Copiar", "Copiar al portapapeles", new ActionListener() { public void actionPerformed(ActionEvent e) { copySource(); } }));
        srcBar.add(Ui.button("Exportar a carpeta…", "Guardar los .java generados", new ActionListener() { public void actionPerformed(ActionEvent e) { exportCode(); } }));
        srcPanel.add(srcBar, BorderLayout.NORTH);
        srcPanel.add(srcTabs, BorderLayout.CENTER);

        modeTabs.addTab("Design", canvasScroll);
        modeTabs.addTab("Source", srcPanel);
        modeTabs.addChangeListener(new javax.swing.event.ChangeListener() { public void stateChanged(javax.swing.event.ChangeEvent e) { refreshSource(); } });

        JSplitPane right = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, paletteScroll, modeTabs);
        right.setDividerSize(5);
        right.setBorder(null);
        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        main.setDividerLocation(300);
        main.setDividerSize(5);
        main.setBorder(null);

        setJMenuBar(buildMenuBar());
        add(buildToolBar(), BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);

        project.addListener(new Project.Listener() {
            public void changed(boolean structure) {
                updateTitle();
                if (modeTabs.getSelectedIndex() == 1) refreshSource();
            }
        });
        Demo.load(project);
        updateTitle();
        setSize(1380, 820);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ menús
    private JMenuItem item(String text, int key, int mods, final Runnable r) {
        JMenuItem m = new JMenuItem(text);
        if (key != 0) m.setAccelerator(KeyStroke.getKeyStroke(key, mods));
        m.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { r.run(); } });
        return m;
    }

    private static final int CTRL = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();

    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();
        mb.setBackground(Ui.BG);
        JMenu file = new JMenu("Archivo");
        file.add(item("Nuevo (en blanco)", KeyEvent.VK_N, CTRL, new Runnable() { public void run() { if (confirmDiscard()) project.newBlank(); } }));
        file.add(item("Ejemplo: formulario de acceso", 0, 0, new Runnable() { public void run() { if (confirmDiscard()) Demo.load(project); } }));
        file.add(item("Abrir…", KeyEvent.VK_O, CTRL, new Runnable() { public void run() { open(); } }));
        file.addSeparator();
        file.add(item("Guardar", KeyEvent.VK_S, CTRL, new Runnable() { public void run() { save(false); } }));
        file.add(item("Guardar como…", KeyEvent.VK_S, CTRL | InputEvent_SHIFT, new Runnable() { public void run() { save(true); } }));
        file.addSeparator();
        file.add(item("Exportar código Java…", KeyEvent.VK_E, CTRL, new Runnable() { public void run() { exportCode(); } }));
        file.addSeparator();
        file.add(item("Salir", 0, 0, new Runnable() { public void run() { if (confirmDiscard()) System.exit(0); } }));

        JMenu edit = new JMenu("Editar");
        edit.add(item("Deshacer", KeyEvent.VK_Z, CTRL, new Runnable() { public void run() { project.undo(); } }));
        edit.add(item("Rehacer", KeyEvent.VK_Y, CTRL, new Runnable() { public void run() { project.redo(); } }));
        edit.addSeparator();
        edit.add(item("Cortar", KeyEvent.VK_X, CTRL, new Runnable() { public void run() { project.cutSelected(); } }));
        edit.add(item("Copiar", KeyEvent.VK_C, CTRL, new Runnable() { public void run() { project.copySelected(); } }));
        edit.add(item("Pegar", KeyEvent.VK_V, CTRL, new Runnable() { public void run() { project.paste(); } }));
        edit.add(item("Duplicar", KeyEvent.VK_D, CTRL, new Runnable() { public void run() { project.duplicateSelected(); } }));
        edit.add(item("Eliminar", KeyEvent.VK_DELETE, 0, new Runnable() { public void run() { project.deleteSelected(); } }));
        edit.addSeparator();
        edit.add(item("Subir en el orden", KeyEvent.VK_UP, CTRL, new Runnable() { public void run() { project.moveSelected(-1); } }));
        edit.add(item("Bajar en el orden", KeyEvent.VK_DOWN, CTRL, new Runnable() { public void run() { project.moveSelected(1); } }));

        JMenu design = new JMenu("Diseño");
        design.add(item("Editor de estilos…", KeyEvent.VK_T, CTRL, new Runnable() { public void run() { openStyles(); } }));
        JMenu presets = new JMenu("Aplicar tema predefinido");
        for (final String name : Themes.NAMES)
            presets.add(item(name, 0, 0, new Runnable() { public void run() { project.begin(); Themes.apply(project, name); project.fire(true); } }));
        design.add(presets);
        design.addSeparator();
        design.add(item("Importar tema (.theme.json)…", 0, 0, new Runnable() { public void run() { importTheme(); } }));
        design.add(item("Exportar tema (.theme.json)…", 0, 0, new Runnable() { public void run() { exportTheme(); } }));

        JMenu view = new JMenu("Ver");
        view.add(item("Vista previa", KeyEvent.VK_F5, 0, new Runnable() { public void run() { preview(); } }));
        final JCheckBoxMenuItem snap = new JCheckBoxMenuItem("Ajustar a cuadrícula (5 px)", true);
        snap.addActionListener(new ActionListener() { public void actionPerformed(ActionEvent e) { canvas.snap = snap.isSelected(); } });
        view.add(snap);
        view.add(item("Código fuente", 0, 0, new Runnable() { public void run() { modeTabs.setSelectedIndex(1); } }));
        view.add(item("Diseño", 0, 0, new Runnable() { public void run() { modeTabs.setSelectedIndex(0); } }));

        JMenu help = new JMenu("Ayuda");
        help.add(item("Cómo se usa", 0, 0, new Runnable() { public void run() { showHelp(); } }));

        for (JMenu m : new JMenu[]{file, edit, design, view, help}) { m.setForeground(Ui.FG); mb.add(m); }
        return mb;
    }

    private static final int InputEvent_SHIFT = java.awt.event.InputEvent.SHIFT_DOWN_MASK;

    private JToolBar buildToolBar() {
        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(Ui.BG);
        tb.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        tb.add(tool("Nuevo", "Proyecto en blanco", new Runnable() { public void run() { if (confirmDiscard()) project.newBlank(); } }));
        tb.add(tool("Abrir", "Abrir proyecto", new Runnable() { public void run() { open(); } }));
        tb.add(tool("Guardar", "Guardar interfaz + tema", new Runnable() { public void run() { save(false); } }));
        tb.addSeparator();
        tb.add(tool("↶", "Deshacer", new Runnable() { public void run() { project.undo(); } }));
        tb.add(tool("↷", "Rehacer", new Runnable() { public void run() { project.redo(); } }));
        tb.addSeparator();
        tb.add(tool("Cortar", "Cortar", new Runnable() { public void run() { project.cutSelected(); } }));
        tb.add(tool("Copiar", "Copiar", new Runnable() { public void run() { project.copySelected(); } }));
        tb.add(tool("Pegar", "Pegar dentro del contenedor seleccionado", new Runnable() { public void run() { project.paste(); } }));
        tb.add(tool("Duplicar", "Duplicar", new Runnable() { public void run() { project.duplicateSelected(); } }));
        tb.add(tool("✕", "Eliminar", new Runnable() { public void run() { project.deleteSelected(); } }));
        tb.addSeparator();
        tb.add(tool("Estilos…", "Editor de diseño", new Runnable() { public void run() { openStyles(); } }));
        tb.add(tool("▶ Vista previa", "Ejecutar la ventana (F5)", new Runnable() { public void run() { preview(); } }));
        return tb;
    }

    private JButton tool(String text, String tip, final Runnable r) {
        JButton b = Ui.button(text, tip, new ActionListener() { public void actionPerformed(ActionEvent e) { r.run(); } });
        return b;
    }

    private JPopupMenu buildPopup() {
        final Node n = project.selected;
        JPopupMenu m = new JPopupMenu();
        if (n == null) return m;
        boolean notRoot = !n.isRoot();
        JMenuItem t = item("Cortar", 0, 0, new Runnable() { public void run() { project.cutSelected(); } });
        t.setEnabled(notRoot);
        m.add(t);
        m.add(item("Copiar", 0, 0, new Runnable() { public void run() { project.copySelected(); } })).setEnabled(notRoot);
        m.add(item("Pegar aquí", 0, 0, new Runnable() { public void run() { project.paste(); } })).setEnabled(project.canPaste());
        m.add(item("Duplicar", 0, 0, new Runnable() { public void run() { project.duplicateSelected(); } })).setEnabled(notRoot);
        m.add(item("Eliminar", 0, 0, new Runnable() { public void run() { project.deleteSelected(); } })).setEnabled(notRoot);
        m.addSeparator();
        m.add(item("Subir en el orden", 0, 0, new Runnable() { public void run() { project.moveSelected(-1); } })).setEnabled(notRoot);
        m.add(item("Bajar en el orden", 0, 0, new Runnable() { public void run() { project.moveSelected(1); } })).setEnabled(notRoot);
        if (n.takesLayout()) {
            m.addSeparator();
            JMenu lm = new JMenu("Layout");
            for (final String l : Registry.LAYOUTS) {
                JMenuItem li = new JCheckBoxMenuItem(l, l.equals(n.layout()));
                li.addActionListener(new ActionListener() {
                    public void actionPerformed(ActionEvent e) {
                        project.begin();
                        if (l.equals("Absolute")) canvas.captureBounds(n);
                        project.applyLayout(n, l);
                        project.fire(true);
                    }
                });
                lm.add(li);
            }
            m.add(lm);
        }
        m.addSeparator();
        JMenu sm = new JMenu("Estilo");
        sm.add(styleItem(n, "(ninguno)", ""));
        for (String s : project.styles.keySet()) if (!isTypeStyle(s)) sm.add(styleItem(n, s, s));
        m.add(sm);
        return m;
    }

    private static boolean isTypeStyle(String s) {
        if (s.equals("JFrame")) return true;
        for (String t : Registry.CONTAINERS) if (t.equals(s)) return true;
        for (String t : Registry.CONTROLS) if (t.equals(s)) return true;
        return false;
    }

    private JMenuItem styleItem(final Node n, String label, final String value) {
        JMenuItem mi = new JCheckBoxMenuItem(label, n.style.equals(value));
        mi.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { project.begin(); n.style = value; project.fire(true); }
        });
        return mi;
    }

    // ------------------------------------------------------------------ acciones
    private void updateTitle() {
        String f = project.uiFile != null ? project.uiFile.getName() : "sin guardar";
        setTitle("Swing Studio — " + project.root.name + " [" + f + "]" + (project.dirty ? " *" : ""));
    }

    private boolean confirmDiscard() {
        if (!project.dirty) return true;
        int r = JOptionPane.showConfirmDialog(this, "Hay cambios sin guardar. ¿Guardar antes de continuar?", "Swing Studio", JOptionPane.YES_NO_CANCEL_OPTION);
        if (r == JOptionPane.CANCEL_OPTION || r == JOptionPane.CLOSED_OPTION) return false;
        if (r == JOptionPane.YES_OPTION) { save(false); return !project.dirty; }
        return true;
    }

    private void open() {
        if (!confirmDiscard()) return;
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Proyecto Swing Studio (*.ui.json)", "json"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { project.load(fc.getSelectedFile()); } catch (Exception ex) { error("No se pudo abrir el proyecto", ex); }
    }

    private void save(boolean as) {
        File f = project.uiFile;
        if (f == null || as) {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(project.root.name + ".ui.json"));
            fc.setFileFilter(new FileNameExtensionFilter("Proyecto Swing Studio (*.ui.json)", "json"));
            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            f = fc.getSelectedFile();
        }
        try {
            project.save(f);
            project.fire(false);
            JOptionPane.showMessageDialog(this, "Guardado:\n" + project.uiFile.getName() + "   (interfaz)\n"
                + project.uiFile.getName().replace(".ui.json", ".theme.json") + "   (diseño)");
        } catch (Exception ex) { error("No se pudo guardar", ex); }
    }

    private void importTheme() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Tema (*.theme.json)", "json"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        project.begin();
        try { project.importTheme(fc.getSelectedFile()); project.fire(true); } catch (Exception ex) { project.cancelBegin(); error("No se pudo importar el tema", ex); }
    }

    private void exportTheme() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(project.root.name + ".theme.json"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { project.exportTheme(fc.getSelectedFile()); } catch (Exception ex) { error("No se pudo exportar el tema", ex); }
    }

    private void exportCode() {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Carpeta donde guardar los .java");
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File dir = fc.getSelectedFile();
        try {
            String cls = project.root.name;
            Files.write(new File(dir, cls + ".java").toPath(), CodeGen.view(project).getBytes(StandardCharsets.UTF_8));
            Files.write(new File(dir, cls + "Theme.java").toPath(), CodeGen.theme(project).getBytes(StandardCharsets.UTF_8));
            JOptionPane.showMessageDialog(this, "Generados en " + dir + ":\n" + cls + ".java  (interfaz)\n" + cls + "Theme.java  (diseño)\n\nCompila con:  javac " + cls + ".java " + cls + "Theme.java");
        } catch (Exception ex) { error("No se pudo exportar", ex); }
    }

    private void refreshSource() {
        if (modeTabs.getSelectedIndex() != 1) return;
        viewSrc.setText(CodeGen.view(project));
        themeSrc.setText(CodeGen.theme(project));
        viewSrc.setCaretPosition(0);
        themeSrc.setCaretPosition(0);
        srcTabs.setTitleAt(0, project.root.name + ".java");
        srcTabs.setTitleAt(1, project.root.name + "Theme.java");
    }

    private void copySource() {
        JTextArea t = srcTabs.getSelectedIndex() == 0 ? viewSrc : themeSrc;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(t.getText()), null);
    }

    private void openStyles() {
        if (styleDialog != null && styleDialog.isDisplayable()) { styleDialog.toFront(); return; }
        styleDialog = new StyleDialog(this, project);
        styleDialog.setVisible(true);
    }

    private void preview() {
        Builder b = new Builder(project, false);
        JComponent root = b.build(project.root);
        JFrame f = new JFrame(project.root.get("title", project.root.name));
        f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        f.setContentPane(root);
        root.setPreferredSize(new Dimension(project.root.w, project.root.h));
        f.setResizable(project.root.getb("resizable", true));
        f.pack();
        f.setLocationRelativeTo(this);
        f.setVisible(true);
    }

    private void error(String msg, Exception ex) {
        JOptionPane.showMessageDialog(this, msg + ":\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void showHelp() {
        JOptionPane.showMessageDialog(this,
            "• Elige un componente en la paleta y haz clic en el lienzo (o arrástralo).\n"
          + "• Haz clic para seleccionar; con Absolute layout arrastra para mover y usa los puntos para redimensionar.\n"
          + "• Con Flow/Border/Grid/GridBag/Box arrastra un componente a otra posición o a otro contenedor.\n"
          + "• Los items de «Layouts» cambian el layout del contenedor seleccionado.\n"
          + "• Flechas = mover 1 px (Shift = 10 px). Supr = eliminar. Ctrl+Z/Y deshacer/rehacer.\n"
          + "• INTERFAZ y DISEÑO van separados: «Estilos…» edita colores, fuentes y bordes;\n"
          + "  se guardan en .theme.json y se generan en XTheme.java, independiente de X.java.\n"
          + "• Pestaña Source: ver/exportar el código Java generado.", "Cómo se usa", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        SwingUtilities.invokeLater(new Runnable() {
            public void run() { new SwingStudio().setVisible(true); }
        });
    }
}
