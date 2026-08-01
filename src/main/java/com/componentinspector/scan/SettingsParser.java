package com.componentinspector.scan;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts the included subproject paths from the contents of a {@code settings.gradle}
 * or {@code settings.gradle.kts} file. Handles both the Groovy and Kotlin DSL, quoted
 * strings with or without a leading colon, {@code include(...)} call syntax, and
 * multi-argument / multi-line include statements.
 */
public final class SettingsParser {

    private static final Pattern INCLUDE = Pattern.compile("\\binclude\\b");
    private static final Pattern QUOTED = Pattern.compile("[\"']([^\"']+)[\"']");

    /** Returns the normalized Gradle paths (with leading colon) of every included project. */
    public List<String> parse(String settingsContent) {
        String source = GradleText.stripComments(settingsContent);
        Set<String> paths = new LinkedHashSet<>();

        Matcher include = INCLUDE.matcher(source);
        while (include.find()) {
            int argsStart = include.end();
            // "includeBuild" is a different directive; the \b guards the left side, guard the right.
            if (argsStart < source.length() && Character.isLetterOrDigit(source.charAt(argsStart))) {
                continue;
            }
            String args = readArgumentList(source, argsStart);
            Matcher quoted = QUOTED.matcher(args);
            while (quoted.find()) {
                paths.add(GradleText.normalizePath(quoted.group(1)));
            }
        }
        return new ArrayList<>(paths);
    }

    /**
     * Reads the argument region of an include statement starting at {@code from}: a run of
     * quoted strings separated only by whitespace, commas and parentheses. Stops at the first
     * character that cannot be part of such an argument list.
     */
    private static String readArgumentList(String source, int from) {
        int i = from;
        int n = source.length();
        StringBuilder args = new StringBuilder();
        boolean sawQuote = false;
        while (i < n) {
            char c = source.charAt(i);
            if (c == '"' || c == '\'') {
                sawQuote = true;
                char quote = c;
                args.append(c);
                i++;
                while (i < n) {
                    char s = source.charAt(i);
                    args.append(s);
                    i++;
                    if (s == quote) {
                        break;
                    }
                }
            } else if (c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == ',' || c == '(' || c == ')') {
                args.append(c);
                i++;
            } else {
                break;
            }
            // Once we have seen at least one quote and then hit a newline with no continuing
            // comma/quote, the statement is complete — but the loop above already stops on any
            // non-argument char, so this keeps multi-line comma-separated lists together.
        }
        return sawQuote ? args.toString() : "";
    }
}
