package com.componentinspector.scan;

/**
 * Small text utilities shared by the Gradle build-file parsers. Static parsing is
 * heuristic by nature; these helpers keep the heuristics in one place.
 */
final class GradleText {

    private GradleText() {
    }

    /**
     * Removes {@code //} line comments and {@code /* ... *}{@code /} block comments so that
     * commented-out {@code include}/{@code project(...)} calls are not mistaken for real ones.
     * String literals are preserved. This is a pragmatic scanner, not a full lexer.
     */
    static String stripComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        int n = source.length();
        while (i < n) {
            char c = source.charAt(i);
            char next = i + 1 < n ? source.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && source.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && next == '*') {
                i += 2;
                while (i < n && !(source.charAt(i) == '*' && i + 1 < n && source.charAt(i + 1) == '/')) {
                    i++;
                }
                i += 2;
            } else if (c == '"' || c == '\'') {
                out.append(c);
                i++;
                while (i < n) {
                    char s = source.charAt(i);
                    out.append(s);
                    i++;
                    if (s == '\\' && i < n) {
                        out.append(source.charAt(i));
                        i++;
                    } else if (s == c) {
                        break;
                    }
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    /** Ensures a Gradle project path has a leading colon (e.g. {@code core-api} → {@code :core-api}). */
    static String normalizePath(String path) {
        String trimmed = path.trim();
        return trimmed.startsWith(":") ? trimmed : ":" + trimmed;
    }
}
