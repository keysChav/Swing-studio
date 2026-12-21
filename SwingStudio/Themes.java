import java.awt.Color;

/** Temas predefinidos: reemplazan solo los estilos; la interfaz no se toca. */
public final class Themes {
    private Themes() {}

    public static final String[] NAMES = {"Claro", "Oscuro", "Océano"};

    private static Style st(Project p, String name, String bg, String fg) {
        Style s = new Style(name);
        if (bg != null) s.bg = Color.decode(bg);
        if (fg != null) s.fg = Color.decode(fg);
        p.styles.put(name, s);
        return s;
    }

    private static void box(Style s, String border, int pad) {
        s.borderKind = "line";
        s.borderColor = Color.decode(border);
        s.borderWidth = 1;
        s.padding = pad;
    }

    public static void apply(Project p, String theme) {
        p.styles.clear();
        String bg, panel, text, field, line, btn, accent, danger, soft;
        if (theme.equals("Oscuro")) {
            bg = "#1E1F26"; panel = "#1E1F26"; text = "#E6E9F0"; field = "#2B2D38"; line = "#444857"; btn = "#343747";
            accent = "#4C8DFF"; danger = "#E5534B"; soft = "#9AA3B5";
        } else if (theme.equals("Océano")) {
            bg = "#E8F4F8"; panel = "#E8F4F8"; text = "#0B3C49"; field = "#FFFFFF"; line = "#8CC4D4"; btn = "#CDEAF2";
            accent = "#0F8B8D"; danger = "#D1495B"; soft = "#4F7F8C";
        } else {
            bg = "#F4F6FA"; panel = "#F4F6FA"; text = "#1F2430"; field = "#FFFFFF"; line = "#B8C0D0"; btn = "#E3E8F2";
            accent = "#2D6CDF"; danger = "#D64545"; soft = "#6B7385";
        }
        st(p, "JFrame", bg, text);
        st(p, "JPanel", panel, text);
        st(p, "JTabbedPane", panel, text);
        st(p, "JLabel", null, text);
        st(p, "JCheckBox", panel, text);
        st(p, "JRadioButton", panel, text);
        st(p, "JSlider", panel, text);
        box(st(p, "JButton", btn, text), line, 6);
        box(st(p, "JToggleButton", btn, text), line, 6);
        box(st(p, "JTextField", field, text), line, 4);
        box(st(p, "JPasswordField", field, text), line, 4);
        box(st(p, "JTextArea", field, text), line, 4);
        st(p, "JComboBox", field, text);
        st(p, "JList", field, text);
        st(p, "JTable", field, text);
        // Estilos con nombre (se asignan a un componente concreto)
        Style prim = st(p, "primario", accent, "#FFFFFF");
        prim.fontStyle = "bold";
        prim.borderKind = "none";
        prim.padding = 6;
        Style peli = st(p, "peligro", danger, "#FFFFFF");
        peli.fontStyle = "bold";
        peli.borderKind = "none";
        peli.padding = 6;
        Style tit = st(p, "titulo", null, text);
        tit.fontSize = 22;
        tit.fontStyle = "bold";
        Style suave = st(p, "suave", null, soft);
        suave.fontStyle = "italic";
    }
}
