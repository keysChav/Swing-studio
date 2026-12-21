/** Proyecto de ejemplo: formulario de acceso (para ver de inmediato cómo se separan interfaz y diseño). */
final class Demo {
    private Demo() {}

    private static Node child(Node parent, String type, String name, int x, int y, int w, int h, String... kv) {
        Node n = Registry.create(type, parent.parent == null ? parent : parent);
        n.name = name;
        n.x = x; n.y = y; n.w = w; n.h = h;
        for (int i = 0; i + 1 < kv.length; i += 2) n.set(kv[i], kv[i + 1]);
        parent.add(n);
        return n;
    }

    static void load(Project p) {
        p.newBlank();
        Node r = p.root;
        r.name = "VentanaLogin";
        r.w = 440;
        r.h = 330;
        r.set("title", "Acceso al sistema");
        r.set("layout", "Absolute");
        child(r, "JLabel", "titulo", 30, 20, 380, 36, "text", "Iniciar sesión").style = "titulo";
        child(r, "JLabel", "lblUsuario", 30, 80, 90, 24, "text", "Usuario:");
        child(r, "JTextField", "txtUsuario", 130, 76, 270, 30);
        child(r, "JLabel", "lblClave", 30, 125, 90, 24, "text", "Contraseña:");
        child(r, "JPasswordField", "txtClave", 130, 121, 270, 30);
        child(r, "JCheckBox", "chkRecordar", 130, 165, 200, 24, "text", "Recordarme");
        child(r, "JButton", "btnEntrar", 130, 210, 130, 36, "text", "Entrar").style = "primario";
        child(r, "JButton", "btnCancelar", 270, 210, 130, 36, "text", "Cancelar").style = "peligro";
        child(r, "JLabel", "lblAyuda", 30, 275, 380, 24, "text", "¿Olvidaste tu contraseña?").style = "suave";
        p.selected = r;
        p.dirty = false;
        p.fire(true);
    }
}
