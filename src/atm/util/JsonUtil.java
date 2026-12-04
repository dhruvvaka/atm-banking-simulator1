package atm.util;

import atm.exception.InvalidAmountException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

// LAB EXP 6: packages
/**
 * Minimal hand-written JSON parser and formatter for flat objects and simple arrays.
 * Supports string and number values without any external JSON libraries.
 */
public final class JsonUtil {
    private JsonUtil() {
    }

    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '"') {
                sb.append("\\\"");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String quote(String text) {
        return "\"" + escape(text) + "\"";
    }

    public static String formatAmount(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public static String errorJson(String message) {
        return "{\"error\": " + quote(message) + "}";
    }

    /**
     * Parses a flat JSON object into a map of field name -> raw string value.
     */
    public static Map<String, String> parseFlatObject(String json) throws InvalidAmountException {
        if (json == null) {
            throw new InvalidAmountException("Request body cannot be empty.");
        }
        String trimmed = json.trim();
        if (trimmed.isEmpty() || !trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new InvalidAmountException("Invalid JSON request body.");
        }

        Map<String, String> result = new LinkedHashMap<String, String>();
        int pos = 1;
        int len = trimmed.length() - 1;

        pos = skipWhitespace(trimmed, pos, len);
        if (pos == len) {
            return result;
        }

        while (pos < len) {
            pos = skipWhitespace(trimmed, pos, len);
            if (pos >= len || trimmed.charAt(pos) != '"') {
                throw new InvalidAmountException("Invalid JSON key.");
            }
            ParseResult keyResult = readQuotedString(trimmed, pos, len);
            String key = keyResult.value;
            pos = skipWhitespace(trimmed, keyResult.nextPos, len);

            if (pos >= len || trimmed.charAt(pos) != ':') {
                throw new InvalidAmountException("Expected ':' after JSON key.");
            }
            pos = skipWhitespace(trimmed, pos + 1, len);
            if (pos >= len) {
                throw new InvalidAmountException("Missing JSON value for key '" + key + "'.");
            }

            char valueStart = trimmed.charAt(pos);
            String value;
            if (valueStart == '"') {
                ParseResult valResult = readQuotedString(trimmed, pos, len);
                value = valResult.value;
                pos = valResult.nextPos;
            } else {
                int start = pos;
                while (pos < len && trimmed.charAt(pos) != ',' && !Character.isWhitespace(trimmed.charAt(pos))) {
                    pos++;
                }
                value = trimmed.substring(start, pos);
                if (value.isEmpty() || value.startsWith("{") || value.startsWith("[")) {
                    throw new InvalidAmountException("Only flat string and number values are supported.");
                }
                if ("null".equals(value)) {
                    value = "";
                }
            }

            result.put(key, value);
            pos = skipWhitespace(trimmed, pos, len);
            if (pos == len) {
                break;
            }
            if (trimmed.charAt(pos) != ',') {
                throw new InvalidAmountException("Expected ',' between JSON fields.");
            }
            pos++;
            pos = skipWhitespace(trimmed, pos, len);
            if (pos == len) {
                throw new InvalidAmountException("Trailing comma in JSON body.");
            }
        }

        return result;
    }

    private static int skipWhitespace(String text, int pos, int len) {
        while (pos < len && Character.isWhitespace(text.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private static ParseResult readQuotedString(String text, int startQuotePos, int len)
            throws InvalidAmountException {
        StringBuilder sb = new StringBuilder();
        int i = startQuotePos + 1;
        while (i < len) {
            char c = text.charAt(i);
            if (c == '\\') {
                i++;
                if (i >= len) {
                    throw new InvalidAmountException("Unterminated escape sequence in JSON string.");
                }
                char esc = text.charAt(i);
                if (esc == '"' || esc == '\\' || esc == '/') {
                    sb.append(esc);
                } else if (esc == 'n') {
                    sb.append('\n');
                } else if (esc == 'r') {
                    sb.append('\r');
                } else if (esc == 't') {
                    sb.append('\t');
                } else {
                    sb.append(esc);
                }
                i++;
            } else if (c == '"') {
                return new ParseResult(sb.toString(), i + 1);
            } else {
                sb.append(c);
                i++;
            }
        }
        throw new InvalidAmountException("Unterminated string in JSON body.");
    }

    private static class ParseResult {
        final String value;
        final int nextPos;

        ParseResult(String value, int nextPos) {
            this.value = value;
            this.nextPos = nextPos;
        }
    }
}
