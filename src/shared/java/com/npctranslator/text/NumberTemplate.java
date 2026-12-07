package com.npctranslator.text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes the numbers out of a line so "Buy price: 1,204 coins" and "Buy price: 1,310 coins"
 * share one translation. Live Bazaar prices and timers would otherwise need a request per change.
 */
public record NumberTemplate(String text, List<String> numbers) {

    // The digit after a section sign is a colour code, not a number.
    private static final Pattern NUMBER = Pattern.compile("(?<!§)\\d(?:[\\d.,:]*\\d)?");
    // Engines write 1,204.5 the way their language does: 1.204,5 or 1 204,5.
    private static final Pattern LOCAL_NUMBER = Pattern.compile("(?<!§)\\d(?:(?:[.,:]+|[ \u00a0\u202f](?=\\d{3}(?!\\d)))?\\d)*");
    private static final Pattern SLOT = Pattern.compile("\u0001(\\d{1,3})\u0002");

    public static NumberTemplate of(String line) {
        return of(line, NUMBER);
    }

    private static NumberTemplate of(String line, Pattern number) {
        List<String> numbers = new ArrayList<>();
        Matcher matcher = number.matcher(line);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(out, "\u0001" + numbers.size() + "\u0002");
            numbers.add(matcher.group());
        }
        matcher.appendTail(out);
        return new NumberTemplate(out.toString(), numbers);
    }

    /**
     * Rewrites a translation of this line with slots instead of numbers. Returns null when that
     * is not safe: the engine changed a number, or two equal numbers could swap places later.
     */
    public String slotsIn(String translation) {
        List<String> mine = digits();
        NumberTemplate other = of(translation, LOCAL_NUMBER);
        List<String> theirs = other.digits();
        Set<String> distinct = new HashSet<>(mine);
        if (mine.isEmpty() || distinct.size() != mine.size() || theirs.size() != mine.size() || !distinct.equals(new HashSet<>(theirs))) return null;
        Matcher matcher = SLOT.matcher(other.text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            int source = mine.indexOf(theirs.get(Integer.parseInt(matcher.group(1))));
            matcher.appendReplacement(out, "\u0001" + source + "\u0002");
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private List<String> digits() {
        return numbers.stream().map(number -> number.replaceAll("\\D", "")).toList();
    }

    public String fill(String slotted) {
        Matcher matcher = SLOT.matcher(slotted);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            int index = Integer.parseInt(matcher.group(1));
            matcher.appendReplacement(out, Matcher.quoteReplacement(index < numbers.size() ? numbers.get(index) : ""));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
