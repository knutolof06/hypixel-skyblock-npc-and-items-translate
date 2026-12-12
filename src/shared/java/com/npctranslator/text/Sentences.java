package com.npctranslator.text;

import com.npctranslator.platform.Basics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Servers break a sentence over several tooltip lines. An engine that gets half a sentence guesses
 * the rest, so the halves are put together first.
 */
public final class Sentences {

    /** Shorter lines were not broken by a lack of room. */
    public static final int TOOLTIP = 18;
    public static final int SIGN = 7;

    private static final Pattern CODE = Pattern.compile("§.");
    private static final Pattern LABEL = Pattern.compile("^[^:]{2,28}: .*");
    /** No line ends with one of these on purpose. */
    private static final Set<String> OPEN_WORDS = Set.of("a", "an", "the", "to", "of", "and", "or", "by", "for", "from", "with", "your", "their", "its", "in", "on",
            "at", "per", "up", "into", "gain", "gains", "deal", "deals", "grant", "grants", "every", "all", "is", "are", "when", "while", "if", "than", "that", "nearby", "within");

    private Sentences() {
    }

    /** Puts lines that belong together into one group, in order. Blank lines stand alone. */
    public static List<List<String>> group(List<String> lines, int shortest) {
        int longest = lines.stream().mapToInt(line -> plain(line).length()).max().orElse(0);
        List<List<String>> groups = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0 && continues(plain(lines.get(i - 1)), plain(lines.get(i)), shortest, longest)) {
                groups.get(groups.size() - 1).add(lines.get(i));
            } else {
                groups.add(new ArrayList<>(List.of(lines.get(i))));
            }
        }
        return groups;
    }

    public static String plain(String line) {
        return CODE.matcher(line).replaceAll("").strip();
    }

    private static boolean continues(String line, String next, int shortest, int longest) {
        if (next.isEmpty() || line.length() < shortest || ".!?:".indexOf(line.charAt(line.length() - 1)) >= 0) return false;
        // The next word would have fitted, so the line ended here on purpose. Servers do not all count alike.
        String word = next.split(" ", 2)[0];
        if (line.length() + 1 + word.length() < longest - 4) return false;
        if (Character.isLowerCase(next.charAt(0))) return true;
        String last = line.substring(line.lastIndexOf(' ') + 1);
        return (OPEN_WORDS.contains(last) || last.endsWith(",")) && !LABEL.matcher(next).matches();
    }

    /** One text from a group. A colour that simply goes on in the next line is not named again. */
    public static String join(List<String> group) {
        StringBuilder text = new StringBuilder(group.get(0).stripTrailing());
        for (String line : group.subList(1, group.size())) {
            int start = 0;
            while (start + 1 < line.length() && line.charAt(start) == '§') start += 2;
            String codes = line.substring(0, start);
            text.append(' ');
            if (!codes.equals(active(text))) text.append(codes);
            text.append(line.substring(start).strip());
        }
        return text.toString();
    }

    /** The codes in force at the end of a text. */
    public static String active(CharSequence text) {
        StringBuilder codes = new StringBuilder();
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != '§') continue;
            // Everything but bold and its kind starts over.
            if ("klmno".indexOf(Character.toLowerCase(text.charAt(i + 1))) < 0) codes.setLength(0);
            // Named twice is once: lines are built on the codes of the lines before them.
            String code = text.subSequence(i, i + 2).toString();
            if (codes.indexOf(code) < 0) codes.append(code);
        }
        return codes.toString();
    }

    public static List<Component> wrap(Font font, Component text, int width) {
        return font.getSplitter().splitLines(text, width, Style.EMPTY).stream().map(Sentences::component).toList();
    }

    private static Component component(FormattedText text) {
        MutableComponent result = Component.empty();
        Basics.visit(text, (style, part) -> {
            result.append(Component.literal(part).withStyle(style));
            return Optional.empty();
        });
        return result;
    }
}
