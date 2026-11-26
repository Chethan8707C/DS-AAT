package com.transit.io;

import com.transit.core.TransitNetwork;
import com.transit.core.TransitNetwork.RouteDefinition;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Parses bus route definitions from text files, inline definitions, or JSON.
 *
 * <p>Supported formats:
 * <ul>
 *   <li>Inline or multi-line bracket format: {@code R1=[1,2,7], R2=[3,6,7]}</li>
 *   <li>Colon / arrow format: {@code R1: 1, 2, 7} or {@code R1 -> 1 2 7}</li>
 *   <li>JSON format: {@code {"R1": [1,2,7]}} or {@code {"routes": [...]}}</li>
 * </ul>
 */
public final class NetworkParser {

    private NetworkParser() {}

    public static TransitNetwork parseNetworkFromFile(Path path) throws IOException {
        String content = Files.readString(path, StandardCharsets.UTF_8);
        return parseNetwork(content);
    }

    public static TransitNetwork parseNetwork(String input) {
        return TransitNetwork.fromDefinitions(parseDefinitions(input));
    }

    public static List<RouteDefinition> parseDefinitions(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Network input is empty.");
        }

        String cleaned = stripCommentLines(input).trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Network input contains only comments or whitespace.");
        }

        if (cleaned.startsWith("{") || cleaned.startsWith("[")) {
            return parseJsonDefinitions(cleaned);
        }

        List<String> entries = splitTopLevelEntries(cleaned);
        List<RouteDefinition> definitions = new ArrayList<>();
        for (String entry : entries) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            definitions.add(parseSingleTextEntry(trimmed));
        }

        if (definitions.isEmpty()) {
            throw new IllegalArgumentException("No route definitions were found.");
        }
        return definitions;
    }

    private static String stripCommentLines(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        String[] lines = input.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue;
            }
            sb.append(lines[i]);
            if (i < lines.length - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private static List<String> splitTopLevelEntries(String text) {
        List<String> entries = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int bracketDepth = 0;
        boolean closedBracketAtZero = false;
        char activeQuote = 0;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (activeQuote != 0) {
                current.append(c);
                if (c == activeQuote && (i == 0 || text.charAt(i - 1) != '\\')) {
                    activeQuote = 0;
                }
                continue;
            }

            if (c == '"' || c == '\'') {
                activeQuote = c;
                closedBracketAtZero = false;
                current.append(c);
            } else if (c == '[' || c == '(') {
                bracketDepth++;
                closedBracketAtZero = false;
                current.append(c);
            } else if (c == ']' || c == ')') {
                if (bracketDepth > 0) {
                    bracketDepth--;
                    if (bracketDepth == 0) {
                        closedBracketAtZero = true;
                    }
                }
                current.append(c);
            } else if (bracketDepth == 0
                    && (c == '\n' || c == ';' || (c == ',' && closedBracketAtZero))) {
                String token = current.toString().trim();
                if (!token.isEmpty()) {
                    entries.add(token);
                }
                current.setLength(0);
                closedBracketAtZero = false;
            } else {
                if (!Character.isWhitespace(c)) {
                    if (closedBracketAtZero) {
                        String token = current.toString().trim();
                        if (!token.isEmpty()) {
                            entries.add(token);
                        }
                        current.setLength(0);
                    }
                    closedBracketAtZero = false;
                }
                current.append(c);
            }
        }

        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            entries.add(tail);
        }
        return entries;
    }

    private static RouteDefinition parseSingleTextEntry(String entry) {
        int sepIndex = -1;
        int sepLen = 0;
        char activeQuote = 0;

        for (int i = 0; i < entry.length(); i++) {
            char c = entry.charAt(i);
            if (activeQuote != 0) {
                if (c == activeQuote && (i == 0 || entry.charAt(i - 1) != '\\')) {
                    activeQuote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                activeQuote = c;
                continue;
            }
            if (c == '=' || c == ':') {
                sepIndex = i;
                sepLen = 1;
                break;
            }
            if (c == '-' && i + 1 < entry.length() && entry.charAt(i + 1) == '>') {
                sepIndex = i;
                sepLen = 2;
                break;
            }
        }

        if (sepIndex < 0) {
            throw new IllegalArgumentException(
                    "Invalid route entry (expected '=', ':', or '->'): " + entry);
        }

        String routeName = unquote(entry.substring(0, sepIndex).trim());
        if (routeName.isEmpty()) {
            throw new IllegalArgumentException("Missing route name in entry: " + entry);
        }

        String stopsPart = entry.substring(sepIndex + sepLen).trim();
        if ((stopsPart.startsWith("[") && stopsPart.endsWith("]"))
                || (stopsPart.startsWith("(") && stopsPart.endsWith(")"))) {
            stopsPart = stopsPart.substring(1, stopsPart.length() - 1).trim();
        }

        List<String> stops = parseStopTokens(stopsPart);
        return new RouteDefinition(routeName, stops);
    }

    private static List<String> parseStopTokens(String stopsPart) {
        if (stopsPart.isEmpty()) {
            return List.of();
        }
        boolean hasComma = containsOutsideQuotes(stopsPart, ",");
        boolean hasArrow = !hasComma && containsOutsideQuotes(stopsPart, "->");

        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char activeQuote = 0;

        for (int i = 0; i < stopsPart.length(); i++) {
            char c = stopsPart.charAt(i);
            if (activeQuote != 0) {
                current.append(c);
                if (c == activeQuote && (i == 0 || stopsPart.charAt(i - 1) != '\\')) {
                    activeQuote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                activeQuote = c;
                current.append(c);
                continue;
            }

            if (hasComma && c == ',') {
                addTokenIfPresent(tokens, current);
            } else if (hasArrow && c == '-' && i + 1 < stopsPart.length() && stopsPart.charAt(i + 1) == '>') {
                addTokenIfPresent(tokens, current);
                i++;
            } else if (!hasComma && !hasArrow && Character.isWhitespace(c)) {
                addTokenIfPresent(tokens, current);
            } else {
                current.append(c);
            }
        }
        addTokenIfPresent(tokens, current);
        return tokens;
    }

    private static boolean containsOutsideQuotes(String text, String needle) {
        char activeQuote = 0;
        for (int i = 0; i <= text.length() - needle.length(); i++) {
            char c = text.charAt(i);
            if (activeQuote != 0) {
                if (c == activeQuote && (i == 0 || text.charAt(i - 1) != '\\')) {
                    activeQuote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                activeQuote = c;
                continue;
            }
            if (text.startsWith(needle, i)) {
                return true;
            }
        }
        return false;
    }

    private static void addTokenIfPresent(List<String> tokens, StringBuilder current) {
        String token = unquote(current.toString().trim());
        current.setLength(0);
        if (!token.isEmpty()) {
            tokens.add(token);
        }
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1).trim();
            }
        }
        return value;
    }

    // ---- JSON route parsing delegated to shared JsonCodec ----

    @SuppressWarnings("unchecked")
    private static List<RouteDefinition> parseJsonDefinitions(String json) {
        Object parsed = JsonCodec.parse(json);
        if (parsed instanceof List<?> list) {
            return parseRouteObjectList(list);
        }
        if (parsed instanceof Map<?, ?> map) {
            if (map.containsKey("routes")) {
                Object routesVal = map.get("routes");
                if (routesVal instanceof List<?> list) {
                    return parseRouteObjectList(list);
                }
                if (routesVal instanceof Map<?, ?> nestedMap) {
                    return parseRouteMap((Map<String, Object>) nestedMap);
                }
                throw new IllegalArgumentException("JSON 'routes' field must be an object or array.");
            }
            return parseRouteMap((Map<String, Object>) map);
        }
        throw new IllegalArgumentException("JSON input must be an object or array of routes.");
    }

    private static List<RouteDefinition> parseRouteMap(Map<String, Object> map) {
        List<RouteDefinition> defs = new ArrayList<>(map.size());
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!(entry.getValue() instanceof List<?> rawList)) {
                throw new IllegalArgumentException(
                        "Expected array of stops for route '" + entry.getKey() + "'.");
            }
            defs.add(new RouteDefinition(entry.getKey(), toStopStrings(rawList)));
        }
        if (defs.isEmpty()) {
            throw new IllegalArgumentException("JSON contains no routes.");
        }
        return defs;
    }

    private static List<RouteDefinition> parseRouteObjectList(List<?> list) {
        List<RouteDefinition> defs = new ArrayList<>(list.size());
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> obj)) {
                throw new IllegalArgumentException("Each JSON route item must be an object.");
            }
            Object nameObj = obj.containsKey("name") ? obj.get("name") : obj.get("route");
            Object stopsObj = obj.get("stops");
            if (nameObj == null || !(stopsObj instanceof List<?> rawList)) {
                throw new IllegalArgumentException(
                        "Each JSON route object must contain 'name' and 'stops' array.");
            }
            defs.add(new RouteDefinition(String.valueOf(nameObj), toStopStrings(rawList)));
        }
        if (defs.isEmpty()) {
            throw new IllegalArgumentException("JSON route array is empty.");
        }
        return defs;
    }

    private static List<String> toStopStrings(List<?> rawList) {
        List<String> stops = new ArrayList<>(rawList.size());
        for (Object item : rawList) {
            if (item == null) {
                throw new IllegalArgumentException("Stop cannot be null in JSON route definition.");
            }
            stops.add(String.valueOf(item));
        }
        return stops;
    }
}
