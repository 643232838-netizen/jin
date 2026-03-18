package com.example.inventory.service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JsonUtil {
    private static final Pattern STRING_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern ARRAY_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\\[(.*?)\\]");

    private JsonUtil() {}

    public static Map<String, String> parseFlatJson(String body) {
        Map<String, String> map = new HashMap<>();
        Matcher stringMatcher = STRING_PATTERN.matcher(body);
        while (stringMatcher.find()) {
            map.put(stringMatcher.group(1), stringMatcher.group(2));
        }
        Matcher numberMatcher = NUMBER_PATTERN.matcher(body);
        while (numberMatcher.find()) {
            map.put(numberMatcher.group(1), numberMatcher.group(2));
        }
        Matcher arrayMatcher = ARRAY_PATTERN.matcher(body);
        while (arrayMatcher.find()) {
            map.put(arrayMatcher.group(1), arrayMatcher.group(2));
        }
        return map;
    }

    public static List<String> parseStringArray(String body) {
        if (body == null || body.isBlank()) return List.of();
        List<String> values = new ArrayList<>();
        Matcher matcher = Pattern.compile("\"([^\"]+)\"").matcher(body);
        while (matcher.find()) values.add(matcher.group(1));
        return values;
    }

    public static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
