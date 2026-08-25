package web;

import java.util.List;
import java.util.Map;

/**
 * Minimal JSON writer - no external library needed (keeps the project
 * dependency-free, which matters for a college submission). Only
 * handles WRITING json (server -> browser). Incoming form data is
 * parsed separately as application/x-www-form-urlencoded, which is
 * simpler than parsing JSON by hand.
 */
public class JsonUtil {

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String str(String value) {
        return "\"" + escape(value) + "\"";
    }

    /** Builds a JSON object from an ordered map of raw JSON fragments (already formatted). */
    public static String obj(Map<String, String> fields) {
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, String> e : fields.entrySet()) {
            if (i++ > 0) sb.append(",");
            sb.append(str(e.getKey())).append(":").append(e.getValue());
        }
        sb.append("}");
        return sb.toString();
    }

    public static String arr(List<String> jsonObjects) {
        return "[" + String.join(",", jsonObjects) + "]";
    }

    public static String errorJson(String message) {
        return "{\"error\":" + str(message) + "}";
    }
}
