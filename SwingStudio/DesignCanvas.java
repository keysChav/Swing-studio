import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.function.Supplier;

/**
 * Lienzo de diseño: muestra la ventana con componentes Swing REALES y, encima, una capa transparente (overlay)
 * que se encarga de seleccionar, arrastrar, redimensionar y soltar componentes de la paleta.
 */
public final class DesignCanvas extends JLayeredPane implements Scrollable {
    static final int OX = 28, OY = 28, TITLE_H = 28;

    private final Project project;
    private final JPanel holder = new JPanel(new BorderLayout());
    private final TitleBar titleBar = new TitleBar();
    private final JPanel host = new JPanel(new BorderLayout());
    private final Overlay overlay = new Overlay();
    private Builder builder;
    private JComponent rootComp;
    private String armed;

    public boolean snap = true;
    public Supplier<JPopupMenu> popupFactory;
    public Runnable onArmedChanged;

    public DesignCanvas(Project p) {
        this.project = p;
        setOpaque(true);
        setBackground(Ui.CANVAS);
        holder.setBorder(BorderFactory.createLineBorder(new Color(0x5A6B80)));
        holder.add(titleBar, BorderLayout.NORTH);
        host.setBackground(new Color(0xF0F0F0));
        holder.add(host, BorderLayout.CENTER);
        add(holder, JLayeredPane.DEFAULT_LAYER);
        add(overlay, JLayeredPane.DRAG_LAYER);
        project.addListener(new Project.Listener() {
            public void changed(boolean structure) {
                if (structure) rebuild();
                else { revealSelection(); overlay.repaint(); }
            }
        });
        rebuild();
    }

    @Override public boolean isOptimizedDrawingEnabled() { return false; }

    private Dimension holderSize() { return new Dimension(project.root.w + 2, project.root.h + TITLE_H + 2); }

    @Override public Dimension getPreferredSize() {
        Dimension d = holderSize();
        return new Dimension(d.width + OX * 2, d.height + OY * 2);
    }

    @Override public void doLayout() { layoutNow(); }

    private void layoutNow() {
        Dimension d = holderSize();
        holder.setBounds(OX, OY, d.width, d.height);
        overlay.setBounds(0, 0, Math.max(getWidth(), d.width + 2 * OX), Math.max(getHeight(), d.height + 2 * OY));
        holder.validate();
    }

    public Overlay overlayComponent() { return overlay; }
    public String getArmed() { return armed; }

    public void setArmed(String type) {
        armed = type;
        overlay.dropTarget = null;
        overlay.setCursor(Cursor.getPredefinedCursor(type != null ? Cursor.CROSSHAIR_CURSOR : Cursor.DEFAULT_CURSOR));
        overlay.repaint();
        if (onArmedChanged != null) onArmedChanged.run();
    }

    // ------------------------------------------------------------ construcción
    public void rebuild() {
        builder = new Builder(project, true);
        rootComp = builder.build(project.root);
        host.removeAll();
        host.add(rootComp, BorderLayout.CENTER);
        titleBar.title = project.root.get("title", project.root.name);
        revalidate();
        layoutNow();
        revealSelection();
        overlay.repaint();
        repaint();
    }

    private void revealSelection() {
        if (builder == null) return;
        boolean changed = false;
        for (Node n = project.selected; n != null && n.parent != null; n = n.parent) {
            Node p = n.parent;
            if (p.type.equals("JTabbedPane")) {
                Component c = builder.nodeToComp.get(p);
                int idx = p.children.indexOf(n);
                if (c instanceof JTabbedPane && ((JTabbedPane) c).getSelectedIndex() != idx) {
                    p.tabSel = idx;
                    ((JTabbedPane) c).setSelectedIndex(idx);
                    changed = true;
                }
            }
        }
        if (changed) holder.validate();
    }

    // ------------------------------------------------------------ geometría
    private Rectangle rectOf(Node n) {
        if (builder == null) return null;
        Component c = builder.nodeToComp.get(n);
        if (c == null || c.getParent() == null || !c.isShowing()) return null;
        Point p = SwingUtilities.convertPoint(c.getParent(), c.getLocation(), overlay);
        return new Rectangle(p.x, p.y, c.getWidth(), c.getHeight());
    }

    private Component deepestAt(Point p) {
        if (rootComp == null) return null;
        Point rp = SwingUtilities.convertPoint(overlay, p, rootComp);
        if (!rootComp.contains(rp)) return null;
        return SwingUtilities.getDeepestComponentAt(rootComp, rp.x, rp.y);
    }

    private Node nodeAt(Point p) {
        Component c = deepestAt(p);
        while (c != null) {
            Node n = builder.compToNode.get(c);
            if (n != null) return n;
            c = c.getParent();
        }
        return null;
    }

    private Node nodeAtExcluding(Point p, Node exclude) {
        Component ec = exclude != null ? builder.nodeToComp.get(exclude) : null;
        boolean vis = ec != null && ec.isVisible();
        if (ec != null) ec.setVisible(false);
        try { return nodeAt(p); } finally { if (ec != null) ec.setVisible(vis); }
    }

    private boolean accepts(Node t, Node moving) {
        if (!t.isContainer()) return false;
        if (moving != null && moving.isAncestorOf(t)) return false;
        int count = t.children.size() - (moving != null && moving.parent == t ? 1 : 0);
        return count < Registry.maxChildren(t.type);
    }

    private Node findDropContainer(Point p, Node moving) {
        Node n = nodeAtExcluding(p, moving);
        while (n != null && !accepts(n, moving)) n = n.parent;
        return n == null ? project.root : n;
    }

    private int snapv(int v) { return snap ? Math.round(v / 5f) * 5 : v; }

    private boolean hasRegion(Node target, String reg, Node moving) {
        for (Node c : target.children) if (c != moving && c.get("region", "Center").equals(reg)) return true;
        return false;
    }

    private String zone(Node target, Point cp, Component tc, Node moving) {
        int w = Math.max(1, tc.getWidth()), h = Math.max(1, tc.getHeight());
        String reg = "Center";
        if (cp.y < h / 4) reg = "North";
        else if (cp.y > h * 3 / 4) reg = "South";
        else if (cp.x < w / 4) reg = "West";
        else if (cp.x > w * 3 / 4) reg = "East";
        if (hasRegion(target, reg, moving)) {
            for (String r : new String[]{"Center", "North", "South", "West", "East"}) if (!hasRegion(target, r, moving)) { reg = r; break; }
        }
        return reg;
    }

    private Point gridCell(Component tc, Point cp) {
        if (tc instanceof Container && ((Container) tc).getLayout() instanceof GridBagLayout)
            return ((GridBagLayout) ((Container) tc).getLayout()).location(cp.x, cp.y);
        return new Point(0, 0);
    }

    /** Guarda en el modelo la posición/tamaño actuales de los hijos (al pasar a layout Absolute conserva el aspecto). */
    public void captureBounds(Node container) {
        if (builder == null) return;
        for (Node ch : container.children) {
            Component c = builder.nodeToComp.get(ch);
            if (c != null && c.getWidth() > 0) { ch.x = c.getX(); ch.y = c.getY(); ch.w = c.getWidth(); ch.h = c.getHeight(); }
        }
    }

    // ------------------------------------------------------------ soltar desde la paleta
    /** Suelta un componente de la paleta en el punto de pantalla indicado (si cae sobre el lienzo). */
    public boolean dropFromScreen(Point screen, String type) {
        Point p = new Point(screen);
        SwingUtilities.convertPointFromScreen(p, overlay);
        if (!overlay.getVisibleRect().contains(p)) return false;
        dropAt(p, type);
        return true;
    }

    private void dropAt(Point p, String type) {
        if (builder == null) return;
        Node target = findDropContainer(p, null);
        Node nn = Registry.create(type, project.root);
        Node toAdd = nn;
        if (Registry.wrapsInScroll(type)) {
            Node sc = Registry.create("JScrollPane", project.root);
            sc.w = nn.w;
            sc.h = nn.h;
            sc.add(nn);
            toAdd = sc;
        }
        Component tc = builder.nodeToComp.get(target);
        Point cp = SwingUtilities.convertPoint(overlay, p, tc);
        placeIn(target, toAdd, cp, tc, null, null);
        project.begin();
        target.add(toAdd);
        project.selected = nn.parent == toAdd && toAdd != nn ? toAdd : nn;
        project.fire(true);
    }

    /** Fija la restricción de n según el layout del contenedor (posición, región, celda o título de pestaña). */
    private void placeIn(Node target, Node n, Point cp, Component tc, Rectangle live, Node moving) {
        if (target.type.equals("JTabbedPane")) {
            if (n.get("tabTitle", "").isEmpty() || moving == null) n.set("tabTitle", "Pestaña " + (target.children.size() + 1));
            return;
        }
        if (!target.takesLayout()) return;
        String lay = target.layout();
        if (lay.equals("Absolute")) {
            Point q = live != null ? SwingUtilities.convertPoint(overlay, live.getLocation(), tc) : cp;
            n.x = Math.max(0, snapv(q.x));
            n.y = Math.max(0, snapv(q.y));
        } else if (lay.equals("Border")) {
            n.set("region", zone(target, cp, tc, moving));
        } else if (lay.equals("GridBag")) {
            Point cell = gridCell(tc, cp);
            n.set("gridx", String.valueOf(Math.max(0, cell.x)));
            n.set("gridy", String.valueOf(Math.max(0, cell.y)));
        }
    }

    // ------------------------------------------------------------ mover entre contenedores
    private void reparent(Node n, Node target, Point p, Rectangle live) {
        Component tc = builder.nodeToComp.get(target);
        Point cp = SwingUtilities.convertPoint(overlay, p, tc);
        placeIn(target, n, cp, tc, live, n);
        int index = target.children.size();
        String lay = target.takesLayout() ? target.layout() : "";
        if (lay.equals("Flow") || lay.equals("Grid") || lay.equals("BoxX") || lay.equals("BoxY")) {
            Node sib = null;
            Component ec = builder.nodeToComp.get(n);
            boolean vis = ec != null && ec.isVisible();
            if (ec != null) ec.setVisible(false);
            for (Node c : target.children) {
                if (c == n) continue;
                Rectangle r = rectOf(c);
                if (r != null && r.contains(p)) { sib = c; break; }
            }
            if (ec != null) ec.setVisible(vis);
            if (sib != null) {
                Rectangle r = rectOf(sib);
                boolean after = lay.equals("BoxY") ? p.y > r.y + r.height / 2 : p.x > r.x + r.width / 2;
                index = target.children.indexOf(sib) + (after ? 1 : 0);
            }
        }
        target.add(index, n);
        project.selected = n;
        project.fire(true);
    }

    // ------------------------------------------------------------ Scrollable
    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
    public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
    public boolean getScrollableTracksViewportWidth() { return getParent() instanceof JViewport && getParent().getWidth() > getPreferredSize().width; }
    public boolean getScrollableTracksViewportHeight() { return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height; }

    // ============================================================ barra de título simulada
    private static final class TitleBar extends JComponent {
        String title = "";

        TitleBar() { setPreferredSize(new Dimension(10, TITLE_H)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(0xE6F0FA), 0, getHeight(), new Color(0xC3D6EC)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(0x2B6CB0));
            g.fillRoundRect(8, 7, 14, 14, 4, 4);
            g.setColor(new Color(0x1F2430));
            g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
            g.drawString(title, 30, 19);
            int bx = getWidth() - 3 * 28 - 6;
            for (int i = 0; i < 3; i++) {
                g.setColor(i == 2 ? new Color(0xD9534F) : new Color(0xDDE7F3));
                g.fillRoundRect(bx + i * 28, 5, 24, 17, 5, 5);
                g.setColor(i == 2 ? Color.WHITE : new Color(0x44546A));
                int cx = bx + i * 28 + 12;
                if (i == 0) g.drawLine(cx - 5, 17, cx + 5, 17);
                else if (i == 1) g.drawRect(cx - 5, 9, 9, 8);
                else { g.drawLine(cx - 4, 10, cx + 4, 17); g.drawLine(cx - 4, 17, cx + 4, 10); }
            }
            g.dispose();
        }
    }

    // ============================================================ capa de interacción
    private static final int[] CURSORS = {Cursor.NW_RESIZE_CURSOR, Cursor.N_RESIZE_CURSOR, Cursor.NE_RESIZE_CURSOR, Cursor.E_RESIZE_CURSOR,
        Cursor.SE_RESIZE_CURSOR, Cursor.S_RESIZE_CURSOR, Cursor.SW_RESIZE_CURSOR, Cursor.W_RESIZE_CURSOR};

    public final class Overlay extends JComponent {
        private int mode; // 0 nada, 1 mover (absoluto), 2 redimensionar, 4 arrastrar a otra posición/contenedor
        private int handle;
        private Node dragNode, hover, dropTarget;
        private Point dragStart, mouse;
        private Rectangle startBounds;
        private boolean moved;

        Overlay() {
            setFocusable(true);
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { onPress(e); }
                @Override public void mouseDragged(MouseEvent e) { onDrag(e); }
                @Override public void mouseReleased(MouseEvent e) { onRelease(e); }
                @Override public void mouseMoved(MouseEvent e) { onMove(e); }
                @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
            bind("DELETE", new Runnable() { public void run() { project.deleteSelected(); } });
            bind("ESCAPE", new Runnable() { public void run() { setArmed(null); } });
            bind("LEFT", nudge(-1, 0)); bind("RIGHT", nudge(1, 0)); bind("UP", nudge(0, -1)); bind("DOWN", nudge(0, 1));
            bind("shift LEFT", nudge(-10, 0)); bind("shift RIGHT", nudge(10, 0)); bind("shift UP", nudge(0, -10)); bind("shift DOWN", nudge(0, 10));
        }

        private void bind(String key, final Runnable r) {
            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), key);
            getActionMap().put(key, new AbstractAction() { public void actionPerformed(ActionEvent e) { r.run(); } });
        }

        private Runnable nudge(final int dx, final int dy) {
            return new Runnable() {
                public void run() {
                    Node s = project.selected;
                    if (s == null || !s.isAbsoluteChild()) return;
                    project.begin();
                    s.x += dx;
                    s.y += dy;
                    project.fire(true);
                }
            };
        }

        private Rectangle[] handles(Rectangle r) {
            int l = r.x, m = r.x + r.width / 2, rt = r.x + r.width, t = r.y, mid = r.y + r.height / 2, b = r.y + r.height;
            int[][] pts = {{l, t}, {m, t}, {rt, t}, {rt, mid}, {rt, b}, {m, b}, {l, b}, {l, mid}};
            Rectangle[] hs = new Rectangle[8];
            for (int i = 0; i < 8; i++) hs[i] = new Rectangle(pts[i][0] - 4, pts[i][1] - 4, 8, 8);
            return hs;
        }

        private int hitHandle(Rectangle r, Point p) {
            Rectangle[] hs = handles(r);
            for (int i = 0; i < 8; i++) {
                Rectangle h = new Rectangle(hs[i]);
                h.grow(2, 2);
                if (h.contains(p)) return i;
            }
            return -1;
        }

        private void begin(Node n, Point p) {
            dragNode = n;
            dragStart = p;
            startBounds = new Rectangle(n.x, n.y, n.w, n.h);
            moved = false;
        }

        private void onPress(MouseEvent e) {
            requestFocusInWindow();
            if (builder == null) return;
            Point p = e.getPoint();
            if (SwingUtilities.isRightMouseButton(e) || e.isPopupTrigger()) {
                Node n = armed != null ? null : nodeAt(p);
                if (armed != null) { setArmed(null); return; }
                project.select(n != null ? n : project.root);
                showPopup(e);
                return;
            }
            if (!SwingUtilities.isLeftMouseButton(e)) return;
            if (armed != null) {
                String t = armed;
                setArmed(null);
                dropAt(p, t);
                return;
            }
            Node sel = project.selected;
            if (sel != null && sel.isAbsoluteChild()) {
                Rectangle r = rectOf(sel);
                if (r != null) {
                    int h = hitHandle(r, p);
                    if (h >= 0) { mode = 2; handle = h; begin(sel, p); return; }
                }
            }
            Component d = deepestAt(p);
            if (d instanceof JTabbedPane) {
                JTabbedPane tp = (JTabbedPane) d;
                Point q = SwingUtilities.convertPoint(this, p, tp);
                int idx = tp.indexAtLocation(q.x, q.y);
                Node tn = builder.compToNode.get(tp);
                if (idx >= 0 && tn != null) {
                    tn.tabSel = idx;
                    tp.setSelectedIndex(idx);
                    holder.validate();
                    project.selected = tn;
                    project.fire(false);
                    repaint();
                    return;
                }
            }
            Node n = nodeAt(p);
            if (n == null) n = project.root;
            project.select(n);
            if (!n.isRoot()) {
                mode = n.isAbsoluteChild() ? 1 : 4;
                begin(n, p);
            }
        }

        private void onDrag(MouseEvent e) {
            if (mode == 0 || dragNode == null) return;
            Point p = e.getPoint();
            if (!moved) {
                if (p.distance(dragStart) < 4) return;
                moved = true;
                project.begin();
            }
            mouse = p;
            if (mode == 4) {
                dropTarget = findDropContainer(p, dragNode);
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                repaint();
                return;
            }
            int dx = p.x - dragStart.x, dy = p.y - dragStart.y;
            Rectangle r = new Rectangle(startBounds);
            if (mode == 1) {
                r.x += dx;
                r.y += dy;
                r.x = snapv(r.x);
                r.y = snapv(r.y);
                Node t = findDropContainer(p, dragNode);
                dropTarget = t == dragNode.parent ? null : t;
            } else {
                boolean left = handle == 0 || handle == 6 || handle == 7, right = handle == 2 || handle == 3 || handle == 4;
                boolean top = handle == 0 || handle == 1 || handle == 2, bottom = handle == 4 || handle == 5 || handle == 6;
                if (left) { r.x += dx; r.width -= dx; }
                if (right) r.width += dx;
                if (top) { r.y += dy; r.height -= dy; }
                if (bottom) r.height += dy;
                if (snap) {
                    if (left) { int rx = r.x + r.width; r.x = snapv(r.x); r.width = rx - r.x; } else r.width = snapv(r.width);
                    if (top) { int by = r.y + r.height; r.y = snapv(r.y); r.height = by - r.y; } else r.height = snapv(r.height);
                }
                if (r.width < 8) { if (left) r.x -= 8 - r.width; r.width = 8; }
                if (r.height < 8) { if (top) r.y -= 8 - r.height; r.height = 8; }
            }
            dragNode.x = r.x;
            dragNode.y = r.y;
            dragNode.w = r.width;
            dragNode.h = r.height;
            Component c = builder.nodeToComp.get(dragNode);
            if (c != null) c.setBounds(r);
            project.fire(false);
            repaint();
        }

        private void onRelease(MouseEvent e) {
            if (mode == 0) return;
            int m = mode;
            Node n = dragNode;
            mode = 0;
            dragNode = null;
            dropTarget = null;
            if (!moved || n == null) { repaint(); return; }
            Point p = e.getPoint();
            if (m == 2) { project.fire(true); return; }
            Node target = findDropContainer(p, n);
            if (m == 1) {
                if (target == n.parent) { project.fire(true); return; }
                reparent(n, target, p, rectOf(n));
            } else reparent(n, target, p, null);
        }

        private void onMove(MouseEvent e) {
            Point p = e.getPoint();
            mouse = p;
            if (builder == null) return;
            if (armed != null) {
                dropTarget = findDropContainer(p, null);
                repaint();
                return;
            }
            Cursor cur = Cursor.getDefaultCursor();
            Node sel = project.selected;
            if (sel != null && sel.isAbsoluteChild()) {
                Rectangle r = rectOf(sel);
                if (r != null) {
                    int h = hitHandle(r, p);
                    if (h >= 0) cur = Cursor.getPredefinedCursor(CURSORS[h]);
                    else if (r.contains(p)) cur = Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
                }
            }
            setCursor(cur);
            Node hv = nodeAt(p);
            if (hv != hover) { hover = hv; repaint(); }
        }

        private void showPopup(MouseEvent e) {
            JPopupMenu m = popupFactory != null ? popupFactory.get() : null;
            if (m != null) m.show(this, e.getX(), e.getY());
        }

        private Rectangle zoneRect(String reg, Rectangle r) {
            int w = r.width, h = r.height;
            if (reg.equals("North")) return new Rectangle(r.x, r.y, w, h / 4);
            if (reg.equals("South")) return new Rectangle(r.x, r.y + h * 3 / 4, w, h - h * 3 / 4);
            if (reg.equals("West")) return new Rectangle(r.x, r.y + h / 4, w / 4, h / 2);
            if (reg.equals("East")) return new Rectangle(r.x + w * 3 / 4, r.y + h / 4, w - w * 3 / 4, h / 2);
            return new Rectangle(r.x + w / 4, r.y + h / 4, w / 2, h / 2);
        }

        @Override protected void paintComponent(Graphics g0) {
            if (builder == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Node sel = project.selected;
            if (armed == null && mode == 0 && hover != null && hover != sel) {
                Rectangle r = rectOf(hover);
                if (r != null) {
                    g.setColor(new Color(76, 141, 255, 150));
                    g.setStroke(new BasicStroke(1f));
                    g.drawRect(r.x, r.y, r.width - 1, r.height - 1);
                }
            }
            boolean dragging = mode != 0 && moved;
            if (dropTarget != null && (armed != null || dragging)) {
                Rectangle r = rectOf(dropTarget);
                if (r != null) {
                    g.setColor(new Color(0x3FB950));
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
                    g.drawRect(r.x, r.y, r.width - 1, r.height - 1);
                    if (dropTarget.takesLayout() && dropTarget.layout().equals("Border") && mouse != null) {
                        Component tc = builder.nodeToComp.get(dropTarget);
                        Point cp = SwingUtilities.convertPoint(this, mouse, tc);
                        Rectangle z = zoneRect(zone(dropTarget, cp, tc, dragNode), r);
                        g.setColor(new Color(63, 185, 80, 70));
                        g.fill(z);
                    }
                    if (dropTarget.takesLayout() && dropTarget.layout().equals("GridBag") && mouse != null) {
                        g.setColor(new Color(63, 185, 80));
                        g.setFont(getFont().deriveFont(Font.PLAIN, 11f));
                        Point cell = gridCell(builder.nodeToComp.get(dropTarget), SwingUtilities.convertPoint(this, mouse, builder.nodeToComp.get(dropTarget)));
                        g.drawString("celda (" + cell.x + ", " + cell.y + ")", mouse.x + 12, mouse.y + 16);
                    }
                }
            }
            if (sel != null) {
                Rectangle r = rectOf(sel);
                if (r != null) {
                    g.setColor(new Color(0x2F81F7));
                    g.setStroke(new BasicStroke(2f));
                    g.drawRect(r.x, r.y, Math.max(1, r.width - 1), Math.max(1, r.height - 1));
                    g.setFont(getFont().deriveFont(Font.PLAIN, 11f));
                    FontMetrics fm = g.getFontMetrics();
                    String tag = sel.name + (sel.isAbsoluteChild() ? "  " + sel.w + "×" + sel.h : "");
                    int tw = fm.stringWidth(tag) + 8, ty = r.y - 17 >= 0 ? r.y - 17 : r.y + r.height + 1;
                    g.fillRoundRect(r.x, ty, tw, 16, 6, 6);
                    g.setColor(Color.WHITE);
                    g.drawString(tag, r.x + 4, ty + 12);
                    if (sel.isAbsoluteChild()) {
                        for (Rectangle h : handles(r)) {
                            g.setColor(Color.WHITE);
                            g.fillRect(h.x, h.y, h.width, h.height);
                            g.setColor(new Color(0x2F81F7));
                            g.setStroke(new BasicStroke(1.5f));
                            g.drawRect(h.x, h.y, h.width, h.height);
                        }
                    }
                }
            }
            if (mode == 4 && moved && dragNode != null && mouse != null) {
                Rectangle r = rectOf(dragNode);
                if (r != null) {
                    int w = Math.min(r.width, 240), h = Math.min(r.height, 120);
                    Rectangle gr = new Rectangle(mouse.x - w / 2, mouse.y - h / 2, w, h);
                    g.setColor(new Color(76, 141, 255, 70));
                    g.fill(gr);
                    g.setColor(new Color(0x4C8DFF));
                    g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 3f}, 0f));
                    g.draw(gr);
                }
            }
            g.dispose();
        }
    }
}
