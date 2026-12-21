import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.HashMap;
import java.util.Map;

/** Paleta: secciones plegables. Haz clic en un componente y luego en el lienzo, o arrástralo directamente. */
public final class PalettePanel extends JPanel {
    private final Project project;
    private final DesignCanvas canvas;
    private final Map<String, JLabel> items = new HashMap<String, JLabel>();

    public PalettePanel(Project project, DesignCanvas canvas) {
        this.project = project;
        this.canvas = canvas;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        JLabel title = new JLabel("Palette", SwingConstants.CENTER);
        title.setForeground(Ui.FG);
        title.setAlignmentX(LEFT_ALIGNMENT);
        title.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        add(title);

        Section sys = new Section("System");
        sys.add(item("Selección", "select", null));
        add(sys);
        Section cont = new Section("Containers");
        for (String t : Registry.CONTAINERS) cont.add(item(t, t, t));
        add(cont);
        Section lay = new Section("Layouts");
        String[] names = {"Absolute layout", "FlowLayout", "BorderLayout", "GridLayout", "GridBagLayout", "BoxLayout (horizontal)", "BoxLayout (vertical)"};
        for (int i = 0; i < names.length; i++) lay.add(item(names[i], "layout:" + Registry.LAYOUTS[i], Registry.LAYOUTS[i]));
        add(lay);
        Section comp = new Section("Components");
        for (String t : Registry.CONTROLS) comp.add(item(t, t, t));
        add(comp);
        add(Box.createVerticalGlue());

        canvas.onArmedChanged = new Runnable() { public void run() { refresh(); } };
        refresh();
    }

    private void refresh() {
        String a = canvas.getArmed();
        for (Map.Entry<String, JLabel> e : items.entrySet()) {
            boolean on = a != null && e.getKey().equals(a);
            e.getValue().setBackground(on ? Ui.SEL : Ui.BG);
        }
        JLabel sel = items.get("select");
        if (sel != null && a == null) sel.setBackground(Ui.PANEL);
    }

    private JLabel item(String text, final String key, final String type) {
        final JLabel l = new JLabel(text, Ui.icon(type != null ? type : "JFrame"), SwingConstants.LEFT);
        if (type == null) l.setIcon(cursorIcon());
        l.setOpaque(true);
        l.setBackground(Ui.BG);
        l.setForeground(Ui.FG);
        l.setIconTextGap(6);
        l.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 4));
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        items.put(key, l);
        MouseAdapter ma = new MouseAdapter() {
            private Point press;
            @Override public void mousePressed(MouseEvent e) {
                press = e.getLocationOnScreen();
                if (type == null) canvas.setArmed(null);
                else if (!key.startsWith("layout:")) canvas.setArmed(type);
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (type == null) return;
                if (key.startsWith("layout:")) { applyLayout(type); return; }
                if (press != null && e.getLocationOnScreen().distance(press) > 8 && canvas.getArmed() != null) {
                    if (canvas.dropFromScreen(e.getLocationOnScreen(), type)) canvas.setArmed(null);
                }
            }
            @Override public void mouseEntered(MouseEvent e) { if (!key.equals(canvas.getArmed())) l.setBackground(Ui.PANEL); }
            @Override public void mouseExited(MouseEvent e) { refresh(); }
        };
        l.addMouseListener(ma);
        l.addMouseMotionListener(ma);
        return l;
    }

    private Icon cursorIcon() {
        return new Icon() {
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setColor(Color.WHITE);
                g.fillPolygon(new int[]{x + 2, x + 2, x + 6, x + 9, x + 11, x + 8, x + 12}, new int[]{y, y + 12, y + 9, y + 15, y + 14, y + 8, y + 8}, 7);
                g.dispose();
            }
            public int getIconWidth() { return 14; }
            public int getIconHeight() { return 14; }
        };
    }

    private void applyLayout(String code) {
        Node n = project.selected;
        while (n != null && !n.takesLayout()) n = n.parent;
        if (n == null) return;
        project.begin();
        if (code.equals("Absolute")) canvas.captureBounds(n);
        project.applyLayout(n, code);
        project.fire(true);
    }

    /** Sección plegable con cabecera. */
    private final class Section extends JPanel {
        private final JPanel body = new JPanel();
        private final JLabel head;
        private boolean open = true;
        private final String title;

        Section(String title) {
            this.title = title;
            setLayout(new BorderLayout());
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            head = new JLabel("▾ " + title);
            head.setOpaque(true);
            head.setBackground(Ui.SECTION);
            head.setForeground(Ui.FG);
            head.setFont(head.getFont().deriveFont(Font.BOLD));
            head.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 4));
            head.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { toggle(); }
            });
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.setBackground(Ui.BG);
            add(head, BorderLayout.NORTH);
            add(body, BorderLayout.CENTER);
        }

        @Override public Component add(Component c) {
            if (c == head || c == body) return super.add(c);
            body.add(c);
            return c;
        }

        @Override public void add(Component c, Object constraints) { super.add(c, constraints); }

        private void toggle() {
            open = !open;
            body.setVisible(open);
            head.setText((open ? "▾ " : "▸ ") + title);
            revalidate();
            repaint();
        }

        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }
}
