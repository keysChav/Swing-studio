import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Un estilo = el DISEÑO (colores, fuente, borde). Vive en el archivo de tema, separado de la interfaz. */
public class Style {
    public String name;
    public Color bg, fg, borderColor;
    public String fontFamily = "";
    /** "", plain, bold, italic, bolditalic */
    public String fontStyle = "";
    /** "", none, line, empty, lowered, raised */
    public String borderKind = "";
    public int fontSize, borderWidth = 1, padding;

    public Style(String name) { this.name = name; }

    public Style copy(String newName) {
        Style s = new Style(newName);
        s.bg = bg; s.fg = fg; s.borderColor = borderColor; s.fontFamily = fontFamily; s.fontStyle = fontStyle;
        s.borderKind = borderKind; s.fontSize = fontSize; s.borderWidth = borderWidth; s.padding = padding;
        return s;
    }

    static String hex(Color c) { return c == null ? null : String.format("#%06X", c.getRGB() & 0xFFFFFF); }
    static Color color(Object o) {
        if (!(o instanceof String)) return null;
        try { return new Color(Integer.parseInt(((String) o).substring(1), 16)); } catch (Exception e) { return null; }
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", name);
        if (bg != null) m.put("background", hex(bg));
        if (fg != null) m.put("foreground", hex(fg));
        if (!fontFamily.isEmpty()) m.put("fontFamily", fontFamily);
        if (fontSize > 0) m.put("fontSize", fontSize);
        if (!fontStyle.isEmpty()) m.put("fontStyle", fontStyle);
        if (!borderKind.isEmpty()) m.put("borderKind", borderKind);
        if (borderColor != null) m.put("borderColor", hex(borderColor));
        m.put("borderWidth", borderWidth);
        if (padding > 0) m.put("padding", padding);
        return m;
    }

    public static Style fromMap(Map<String, Object> m) {
        Style s = new Style((String) m.get("name"));
        s.bg = color(m.get("background"));
        s.fg = color(m.get("foreground"));
        s.borderColor = color(m.get("borderColor"));
        if (m.get("fontFamily") != null) s.fontFamily = (String) m.get("fontFamily");
        if (m.get("fontStyle") != null) s.fontStyle = (String) m.get("fontStyle");
        if (m.get("borderKind") != null) s.borderKind = (String) m.get("borderKind");
        if (m.get("fontSize") instanceof Number) s.fontSize = ((Number) m.get("fontSize")).intValue();
        if (m.get("borderWidth") instanceof Number) s.borderWidth = ((Number) m.get("borderWidth")).intValue();
        if (m.get("padding") instanceof Number) s.padding = ((Number) m.get("padding")).intValue();
        return s;
    }

    /** Aplica el estilo a un componente (misma lógica que el código generado en XTheme.java). */
    public void apply(Component c) {
        if (bg != null) {
            c.setBackground(bg);
            if (c instanceof JComponent && !(c instanceof JScrollPane)) ((JComponent) c).setOpaque(true);
            if (c instanceof AbstractButton) ((AbstractButton) c).setContentAreaFilled(true);
        }
        if (fg != null) c.setForeground(fg);
        if (!fontFamily.isEmpty() || fontSize > 0 || !fontStyle.isEmpty()) {
            Font f = c.getFont();
            String fam = fontFamily.isEmpty() ? f.getFamily() : fontFamily;
            int sz = fontSize > 0 ? fontSize : f.getSize();
            int st = f.getStyle();
            if (fontStyle.equals("plain")) st = Font.PLAIN;
            else if (fontStyle.equals("bold")) st = Font.BOLD;
            else if (fontStyle.equals("italic")) st = Font.ITALIC;
            else if (fontStyle.equals("bolditalic")) st = Font.BOLD | Font.ITALIC;
            c.setFont(new Font(fam, st, sz));
        }
        if (c instanceof JComponent && (!borderKind.isEmpty() || padding > 0)) {
            javax.swing.border.Border b = null;
            Color bc = borderColor != null ? borderColor : Color.GRAY;
            if (borderKind.equals("line")) b = BorderFactory.createLineBorder(bc, Math.max(1, borderWidth));
            else if (borderKind.equals("empty")) b = BorderFactory.createEmptyBorder(borderWidth, borderWidth, borderWidth, borderWidth);
            else if (borderKind.equals("lowered")) b = BorderFactory.createLoweredBevelBorder();
            else if (borderKind.equals("raised")) b = BorderFactory.createRaisedBevelBorder();
            if (padding > 0) {
                javax.swing.border.Border pad = BorderFactory.createEmptyBorder(padding, padding, padding, padding);
                b = b == null ? pad : BorderFactory.createCompoundBorder(b, pad);
            }
            ((JComponent) c).setBorder(b);
        }
    }

    public static List<Object> listToMaps(Collection<Style> styles) {
        List<Object> l = new ArrayList<Object>();
        for (Style s : styles) l.add(s.toMap());
        return l;
    }
}
