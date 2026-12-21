import java.util.*;

/** JSON mínimo (sin librerías): Map, List, String, Number, Boolean y null. */
public final class Json {
    private Json() {}

    public static String write(Object o) {
        StringBuilder sb = new StringBuilder();
        w(sb, o, 0);
        return sb.toString();
    }

    private static void nl(StringBuilder sb, int n) {
        sb.append('\n');
        for (int i = 0; i < n; i++) sb.append("  ");
    }

    private static void w(StringBuilder sb, Object o, int ind) {
        if (o == null) sb.append("null");
        else if (o instanceof String) str(sb, (String) o);
        else if (o instanceof Number || o instanceof Boolean) sb.append(o);
        else if (o instanceof Map) {
            Map<?, ?> m = (Map<?, ?>) o;
            if (m.isEmpty()) { sb.append("{}"); return; }
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                nl(sb, ind + 1);
                str(sb, String.valueOf(e.getKey()));
                sb.append(": ");
                w(sb, e.getValue(), ind + 1);
            }
            nl(sb, ind);
            sb.append('}');
        } else if (o instanceof List) {
            List<?> l = (List<?>) o;
            if (l.isEmpty()) { sb.append("[]"); return; }
            sb.append('[');
            boolean first = true;
            for (Object v : l) {
                if (!first) sb.append(',');
                first = false;
                nl(sb, ind + 1);
                w(sb, v, ind + 1);
            }
            nl(sb, ind);
            sb.append(']');
        } else str(sb, o.toString());
    }

    private static void str(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }

    public static Object parse(String s) {
        P p = new P(s);
        Object v = p.val();
        p.ws();
        if (p.i != s.length()) throw p.err("texto sobrante");
        return v;
    }

    private static final class P {
        final String s;
        int i;

        P(String s) { this.s = s; }

        RuntimeException err(String m) { return new IllegalArgumentException("JSON inválido (" + m + ") en posición " + i); }

        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

        char peek() { if (i >= s.length()) throw err("fin inesperado"); return s.charAt(i); }

        void expect(char c) { if (peek() != c) throw err("se esperaba '" + c + "'"); i++; }

        Object val() {
            ws();
            char c = peek();
            if (c == '{') return obj();
            if (c == '[') return arr();
            if (c == '"') return str();
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            if (s.startsWith("null", i)) { i += 4; return null; }
            return num();
        }

        Map<String, Object> obj() {
            expect('{');
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            ws();
            if (peek() == '}') { i++; return m; }
            while (true) {
                ws();
                String k = str();
                ws();
                expect(':');
                m.put(k, val());
                ws();
                char c = peek();
                i++;
                if (c == ',') continue;
                if (c == '}') break;
                throw err("se esperaba ',' o '}'");
            }
            return m;
        }

        List<Object> arr() {
            expect('[');
            List<Object> l = new ArrayList<Object>();
            ws();
            if (peek() == ']') { i++; return l; }
            while (true) {
                l.add(val());
                ws();
                char c = peek();
                i++;
                if (c == ',') continue;
                if (c == ']') break;
                throw err("se esperaba ',' o ']'");
            }
            return l;
        }

        String str() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = peek();
                i++;
                if (c == '"') break;
                if (c == '\\') {
                    char e = peek();
                    i++;
                    switch (e) {
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'u':
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            i += 4;
                            break;
                        default: sb.append(e);
                    }
                } else sb.append(c);
            }
            return sb.toString();
        }

        Object num() {
            int st = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (st == i) throw err("valor inesperado");
            return Double.valueOf(s.substring(st, i));
        }
    }
}
