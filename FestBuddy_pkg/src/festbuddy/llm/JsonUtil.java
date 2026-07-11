package festbuddy.llm;

/**
 * A tiny JSON helper so the project needs no external libraries and
 * compiles with plain javac. It does exactly two jobs:
 *   1. escape a Java string so it is safe inside a JSON request body
 *   2. pull the assistant's reply text out of the Groq JSON response
 *
 * This is deliberately minimal, not a general JSON parser. The Groq
 * response shape is fixed and documented, so targeted extraction is
 * safe and keeps the code readable.
 */
public final class JsonUtil {

    private JsonUtil() { }   // utility class, no instances

    /** Escapes a string for safe embedding inside a JSON string literal. */
    public static String escape(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    /**
     * Extracts the value of the first "content" field found inside the
     * message object of a Groq chat completion response. Returns the
     * unescaped text, or null if it cannot be located.
     *
     * Response shape:
     * {"choices":[{"message":{"role":"assistant","content":"THE TEXT"}}]}
     */
    public static String extractContent(String json) {
        // find the "content" key that follows the assistant message
        String key = "\"content\"";
        int keyIndex = json.indexOf(key);
        if (keyIndex < 0) {
            return null;
        }
        // move to the opening quote of the value
        int colon = json.indexOf(':', keyIndex + key.length());
        if (colon < 0) {
            return null;
        }
        int start = json.indexOf('"', colon + 1);
        if (start < 0) {
            return null;
        }
        start++; // first char of the value

        // walk to the closing quote, respecting escape sequences
        StringBuilder sb = new StringBuilder();
        int i = start;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case '"':  sb.append('"');  break;
                    case '\\': sb.append('\\'); break;
                    case 'n':  sb.append('\n'); break;
                    case 'r':  sb.append('\r'); break;
                    case 't':  sb.append('\t'); break;
                    case '/':  sb.append('/');  break;
                    case 'u':
                        if (i + 5 < json.length()) {
                            String hex = json.substring(i + 2, i + 6);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException ignored) { }
                            i += 4;
                        }
                        break;
                    default: sb.append(next);
                }
                i += 2;
            } else if (c == '"') {
                return sb.toString();   // reached the closing quote
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }
}
