import javax.swing.*;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Enumeration;
import java.util.function.Supplier;

/** Árbol de componentes (Structure). */
public final class StructurePanel extends JPanel {
    private final Project project;
    private final JTree tree = new JTree();
    private final DefaultTreeModel model = new DefaultTreeModel(null);
    private boolean updating;

    public StructurePanel(Project p, final Supplier<JPopupMenu> popup) {
        super(new BorderLayout());
        this.project = p;
        tree.setModel(model);
        tree.setRootVisible(true);
        tree.setShowsRootHandles(true);
        tree.setBackground(Ui.FIELD);
        tree.setForeground(Ui.FG);
        tree.setCellRenderer(new Renderer());
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.addTreeSelectionListener(new TreeSelectionListener() {
            public void valueChanged(TreeSelectionEvent e) {
                if (updating) return;
                DefaultMutableTreeNode d = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
                if (d != null) project.select((Node) d.getUserObject());
            }
        });
        tree.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { maybe(e); }
            @Override public void mouseReleased(MouseEvent e) { maybe(e); }
            private void maybe(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                TreePath tp = tree.getPathForLocation(e.getX(), e.getY());
                if (tp != null) { tree.setSelectionPath(tp); popup.get().show(tree, e.getX(), e.getY()); }
            }
        });
        JScrollPane sp = new JScrollPane(tree);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        sp.getViewport().setBackground(Ui.FIELD);
        add(header("Structure"), BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);
        project.addListener(new Project.Listener() {
            public void changed(boolean structure) { if (structure) rebuild(); else syncSelection(); }
        });
        rebuild();
    }

    static JComponent header(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(Ui.SECTION);
        l.setForeground(Ui.FG);
        l.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        return l;
    }

    private DefaultMutableTreeNode build(Node n) {
        DefaultMutableTreeNode d = new DefaultMutableTreeNode(n);
        for (Node c : n.children) d.add(build(c));
        return d;
    }

    private void rebuild() {
        updating = true;
        model.setRoot(build(project.root));
        for (int i = 0; i < tree.getRowCount(); i++) tree.expandRow(i);
        updating = false;
        syncSelection();
    }

    private void syncSelection() {
        updating = true;
        DefaultMutableTreeNode top = (DefaultMutableTreeNode) model.getRoot();
        @SuppressWarnings("unchecked") Enumeration<DefaultMutableTreeNode> en = top.depthFirstEnumeration();
        while (en.hasMoreElements()) {
            DefaultMutableTreeNode d = en.nextElement();
            if (d.getUserObject() == project.selected) {
                TreePath tp = new TreePath(d.getPath());
                tree.setSelectionPath(tp);
                tree.scrollPathToVisible(tp);
                break;
            }
        }
        updating = false;
    }

    private final class Renderer extends DefaultTreeCellRenderer {
        Renderer() {
            setBackgroundNonSelectionColor(Ui.FIELD);
            setBackgroundSelectionColor(Ui.SEL);
            setTextNonSelectionColor(Ui.FG);
            setTextSelectionColor(Color.WHITE);
            setBorderSelectionColor(Ui.SEL);
        }

        @Override public Component getTreeCellRendererComponent(JTree t, Object v, boolean sel, boolean exp, boolean leaf, int row, boolean focus) {
            super.getTreeCellRendererComponent(t, v, sel, exp, leaf, row, focus);
            Object o = ((DefaultMutableTreeNode) v).getUserObject();
            if (o instanceof Node) {
                Node n = (Node) o;
                setText(n.isRoot() ? n.name + " (javax.swing.JFrame)" : n.name + (n.style.isEmpty() ? "" : "  · " + n.style));
                setIcon(Ui.icon(n.type));
            }
            return this;
        }
    }
}
