import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.HashMap;
import java.util.Map;

/** Colores y utilidades de la interfaz del editor (tema oscuro, como el ejemplo). */
final class Ui {
    private Ui() {}

    static final Color BG = new Color(0x2B2D30), PANEL = new Color(0x3C3F41), FIELD = new Color(0x313335), CANVAS = new Color(0x3A3C3E),
        FG = new Color(0xD8DEE9), MUTED = new Color(0x8A91A0), ACCENT = new Color(0x4C8DFF), SEL = new Color(0x2F5FA8),
        LINE = new Color(0x1E1F22), SECTION = new Color(0x4A4D50);

    static void dark(JComponent c) {
        c.setBackground(PANEL);
        c.setForeground(FG);
    }

    static JButton button(String text, String tip, ActionListener l) {
        JButton b = new JButton(text);
        b.setToolTipText(tip);
        b.setFocusable(false);
        b.setBackground(PANEL);
        b.setForeground(FG);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(3, 9, 3, 9)));
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.addActionListener(l);
        return b;
    }

    private static final Map<String, Icon> ICONS = new HashMap<String, Icon>();

    static Icon icon(final String type) {
        Icon i = ICONS.get(type);
        if (i != null) return i;
        final Color col;
        if (type.equals("JFrame") || Registry.isContainer(type)) col = new Color(0xE0A030);
        else if (java.util.Arrays.asList(Registry.LAYOUTS).contains(type)) col = new Color(0x5BB974);
        else col = new Color(0x4C8DFF);
        final String letter = type.startsWith("J") ? type.substring(1, 2) : type.substring(0, 1);
        i = new Icon() {
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(col);
                g.fillRoundRect(x, y, 14, 14, 4, 4);
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
                g.drawString(letter, x + 4, y + 11);
                g.dispose();
            }
            public int getIconWidth() { return 14; }
            public int getIconHeight() { return 14; }
        };
        ICONS.put(type, i);
        return i;
    }
}
