package com.company.workflow.application;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class SafeExpressionResolver implements ExpressionResolver {

    private static final Pattern EXPRESSION_PATTERN = Pattern.compile("\\$\\{(context|trigger)(?:\\.([A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*))?}");

    @Override
    public Object resolve(String expression, Map<String, Object> context, Map<String, Object> trigger) {
        Objects.requireNonNull(expression, "expression must not be null");
        Matcher matcher = EXPRESSION_PATTERN.matcher(expression);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Unsupported expression: " + expression);
        }
        return resolveMatch(matcher, context, trigger);
    }

    @Override
    public String resolveTemplate(String template, Map<String, Object> context, Map<String, Object> trigger) {
        Objects.requireNonNull(template, "template must not be null");
        Matcher matcher = EXPRESSION_PATTERN.matcher(template);
        StringBuilder resolved = new StringBuilder();
        int lastIndex = 0;
        while (matcher.find()) {
            resolved.append(template, lastIndex, matcher.start());
            Object value = resolveMatch(matcher, context, trigger);
            resolved.append(value == null ? "" : value);
            lastIndex = matcher.end();
        }
        resolved.append(template, lastIndex, template.length());
        return resolved.toString();
    }

    private Object resolveMatch(Matcher matcher, Map<String, Object> context, Map<String, Object> trigger) {
        String scope = matcher.group(1);
        String path = matcher.group(2);
        Map<String, Object> source = switch (scope) {
            case "context" -> safeMap(context);
            case "trigger" -> safeMap(trigger);
            default -> throw new IllegalArgumentException("Unsupported scope: " + scope);
        };
        return resolvePath(source, path);
    }

    private Object resolvePath(Map<String, Object> source, String path) {
        if (path == null || path.isBlank()) {
            return source;
        }

        Object current = source;
        for (String segment : path.split("\\.")) {
            if (!(current instanceof Map<?, ?> currentMap)) {
                return null;
            }
            current = currentMap.get(segment);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    private Map<String, Object> safeMap(Map<String, Object> source) {
        return source == null ? Map.of() : source;
    }
}
