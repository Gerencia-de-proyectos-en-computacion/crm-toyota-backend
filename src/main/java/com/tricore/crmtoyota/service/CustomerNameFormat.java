package com.tricore.crmtoyota.service;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class CustomerNameFormat {
    private static final Set<String> ACRONYMS = Set.of("sa", "sac", "saa", "srl", "eirl", "scrl");
    private static final Pattern WORD = Pattern.compile("[\\p{L}]+(?:\\.[\\p{L}]+)*\\.?");
    private CustomerNameFormat() {}

    public static String normalize(String name, boolean company) {
        String clean = name.strip().replaceAll("(?U)\\s+", " ").toLowerCase(Locale.ROOT);
        return WORD.matcher(clean).replaceAll(match -> {
            String word = match.group();
            String letters = word.replace(".", "");
            if (company && ACRONYMS.contains(letters)) return java.util.regex.Matcher.quoteReplacement(word.toUpperCase(Locale.ROOT));
            int end = word.offsetByCodePoints(0, 1);
            return java.util.regex.Matcher.quoteReplacement(word.substring(0, end).toUpperCase(Locale.ROOT) + word.substring(end));
        });
    }
}
