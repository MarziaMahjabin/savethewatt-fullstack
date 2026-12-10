package savethewatt.server;

/** Small JSON reader/writer using only arrays. Supports objects, arrays and primitives. */
public final class JsonHelper {
    private final char kind;
    private final Object value;
    private String[] keys;
    private JsonHelper[] entries;
    private int count;
    private static final JsonHelper NULL = new JsonHelper('n', null);

    /** Initializes the JsonHelper object from its supplied values. */
    private JsonHelper(char kind, Object value) {
        this.kind = kind; this.value = value;
        if (kind == 'o' || kind == 'a') {
            keys = new String[8]; entries = new JsonHelper[8];
        }
    }
    /** Creates an array-backed JSON object without using Java Collections. */
    public static JsonHelper object() { return new JsonHelper('o', null); }
    /** Creates an array-backed JSON array without using Java Collections. */
    public static JsonHelper array() { return new JsonHelper('a', null); }
    /** Converts an accepted primitive or JSON value into a serializable JSON node. */
    private static JsonHelper of(Object value) {
        if (value == null) return NULL;
        if (value instanceof JsonHelper json) return json;
        if (value instanceof String s) return new JsonHelper('s', s);
        if (value instanceof Number n) {
            if (!Double.isFinite(n.doubleValue())) throw new IllegalArgumentException("Nonfinite JSON number.");
            return new JsonHelper('d', n);
        }
        if (value instanceof Boolean b) return new JsonHelper('b', b);
        throw new IllegalArgumentException("Unsupported JSON value.");
    }
    /** Grows the backing plain arrays before inserting another JSON member. */
    private void reserve() {
        if (count < entries.length) return;
        String[] newKeys = new String[count * 2];
        JsonHelper[] newEntries = new JsonHelper[count * 2];
        System.arraycopy(keys, 0, newKeys, 0, count);
        System.arraycopy(entries, 0, newEntries, 0, count);
        keys = newKeys; entries = newEntries;
    }
    /** Adds or replaces a named JSON member while tracking its array counter. */
    public JsonHelper put(String key, Object val) {
        if (kind != 'o') throw new IllegalArgumentException("Not a JSON object.");
        for (int i = 0; i < count; i++) {
            if (keys[i].equals(key)) { entries[i] = of(val); return this; }
        }
        reserve(); keys[count] = key; entries[count++] = of(val);
        return this;
    }
    /** Appends a JSON array element and advances its counter. */
    public JsonHelper add(Object val) {
        if (kind != 'a') throw new IllegalArgumentException("Not a JSON array.");
        reserve(); entries[count++] = of(val); return this;
    }
    /** Returns the stored  value. */
    public JsonHelper get(String key) {
        if (kind == 'o') for (int i = 0; i < count; i++)
            if (keys[i].equals(key)) return entries[i];
        return NULL;
    }
    /** Returns the stored  value. */
    public JsonHelper get(int index) {
        if (kind == 'a' && index >= 0 && index < count) return entries[index];
        return NULL;
    }
    /** Returns the stored null value. */
    public boolean isNull() { return kind == 'n'; }
    /** Returns the stored array value. */
    public boolean isArray() { return kind == 'a'; }
    /** Returns the stored object value. */
    public boolean isObject() { return kind == 'o'; }
    /** Reads a boolean or returns the supplied value when the field is absent. */
    public boolean boolOr(boolean fallback) {
        if (isNull()) return fallback;
        if (kind != 'b') throw new IllegalArgumentException("Expected JSON boolean.");
        return (Boolean)value;
    }
    /** Returns the number of stored members or elements. */
    public int size() { return count; }
    /** Requires a JSON string value, rejecting a value of the wrong type. */
    public String text() {
        if (kind != 's') throw new IllegalArgumentException("Expected JSON text.");
        return (String) value;
    }
    /** Reads optional JSON text with a caller-provided default. */
    public String textOr(String fallback) { return kind == 's' ? (String) value : fallback; }
    /** Requires a numeric JSON value rather than silently coercing text. */
    public double number() {
        if (kind != 'd') throw new IllegalArgumentException("Expected JSON number.");
        return ((Number) value).doubleValue();
    }
    /** Reads an optional numeric field with a caller-provided default. */
    public double numberOr(double fallback) { return isNull() ? fallback : number(); }
    /** Returns a number when present, otherwise null for an unavailable optional value. */
    public Double nullableNumber() { return kind == 'd' ? number() : null; }
    /** Requires a whole number in the supported integer range. */
    public int integer() {
        double n = number();
        if (n != Math.rint(n) || n < Integer.MIN_VALUE || n > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Expected whole number.");
        return (int) n;
    }

    /** Escapes text so it can be safely written as a JSON string. */
    private static void quote(StringBuilder out, String text) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> { if (c < 32) out.append(String.format("\\u%04x", (int) c)); else out.append(c); }
            }
        }
        out.append('"');
    }
    /** Serializes this JSON value and its array-backed child nodes. */
    private void append(StringBuilder out) {
        if (kind == 's') quote(out, (String) value);
        else if (kind == 'd' || kind == 'b') out.append(value);
        else if (kind == 'n') out.append("null");
        else {
            out.append(kind == 'o' ? '{' : '[');
            for (int i = 0; i < count; i++) {
                if (i > 0) out.append(',');
                if (kind == 'o') { quote(out, keys[i]); out.append(':'); }
                entries[i].append(out);
            }
            out.append(kind == 'o' ? '}' : ']');
        }
    }
    /** Returns the serialized JSON or textual representation of this object. */
    @Override public String toString() { StringBuilder b = new StringBuilder(); append(b); return b.toString(); }

    /** Interprets text using String operations and returns validated application data or a read-only proposal. */
    public static JsonHelper parse(String source) {
        Parser p = new Parser(source);
        JsonHelper result = p.read(0);
        p.skip();
        if (p.pos != source.length()) throw p.error();
        return result;
    }
    /** Walks JSON text with String operations, arrays and a character-position counter. */
    private static class Parser {
        final String source;
        int pos;
        Parser(String source) { this.source = source; }
        IllegalArgumentException error() { return new IllegalArgumentException("Invalid JSON at character " + pos); }
        void skip() { while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) pos++; }
        boolean take(char c) {
            skip();
            if (pos < source.length() && source.charAt(pos) == c) { pos++; return true; }
            return false;
        }
        void require(char c) { if (!take(c)) throw error(); }
        /** Decodes one quoted JSON string, including escaped characters. */
        String readString() {
            require('"');
            StringBuilder out = new StringBuilder();
            while (pos < source.length()) {
                char c = source.charAt(pos++);
                if (c == '"') return out.toString();
                if (c < 32) throw error();
                if (c != '\\') { out.append(c); continue; }
                if (pos == source.length()) throw error();
                char e = source.charAt(pos++);
                switch (e) {
                    case '"', '\\', '/' -> out.append(e);
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> {
                        if (pos + 4 > source.length()) throw error();
                        try { out.append((char) Integer.parseInt(source.substring(pos, pos + 4), 16)); }
                        catch (NumberFormatException ex) { throw error(); }
                        pos += 4;
                    }
                    default -> throw error();
                }
            }
            throw error();
        }
        /** Recursively reads one bounded-depth value and validates its delimiters. */
        JsonHelper read(int depth) {
            skip();
            if (depth > 50 || pos >= source.length()) throw error();
            char c = source.charAt(pos);
            if (c == '"') return of(readString());
            if (take('{')) {
                JsonHelper object = object();
                if (take('}')) return object;
                do { String k = readString(); require(':'); object.put(k, read(depth + 1)); }
                while (take(','));
                require('}'); return object;
            }
            if (take('[')) {
                JsonHelper array = array();
                if (take(']')) return array;
                do { array.add(read(depth + 1)); } while (take(','));
                require(']'); return array;
            }
            if (source.startsWith("true", pos)) { pos += 4; return of(true); }
            if (source.startsWith("false", pos)) { pos += 5; return of(false); }
            if (source.startsWith("null", pos)) { pos += 4; return NULL; }
            int start = pos;
            while (pos < source.length() && "0123456789.-+eE".indexOf(source.charAt(pos)) >= 0) pos++;
            String num = source.substring(start, pos);
            if (!num.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) throw error();
            return of(Double.parseDouble(num));
        }
    }
}
