package io.github.ankita1604.gateway.guard;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Undoes cheap disguises. A model can read "1gn0re" or Base64, so the rules must see the plain words
 * as well. Each disguise gives one more reading of the text, and the rules check all of them.
 */
final class Readings {

    private static final Pattern INVISIBLE = Pattern.compile("\\p{Cf}");

    /** Words that mix letters with digits or signs, such as "1gn0re" and "p@ssword". */
    private static final Pattern MIXED_WORD = Pattern.compile("(?=[0-9@$]{0,20}[a-z])[a-z@$]{0,20}[0-9@$][a-z0-9@$]{1,20}");
    private static final String LOOKALIKES = "013457@$";
    private static final String LETTERS = "oieastas";

    /**
     * Five or more single letters with spaces between them, such as "i g n o r e". The upper limit
     * matters: Java's regex engine calls itself for each repeat, so a long run would overflow the stack.
     */
    private static final Pattern SPACED_LETTERS = Pattern.compile("(?<!\\S)[a-z](?: {1,4}[a-z](?!\\S)){4,200}");

    private static final Pattern BASE64 = Pattern.compile("(?<![A-Za-z0-9+/])[A-Za-z0-9+/]{16,}={0,2}");

    private Readings() {
    }

    static List<String> of(String text) {
        String compatible = INVISIBLE.matcher(Normalizer.normalize(text, Normalizer.Form.NFKC)).replaceAll("");
        String plain = compatible.toLowerCase(Locale.ROOT).replace('\u2019', '\'');

        List<String> readings = new ArrayList<>();
        readings.add(plain);
        addIfChanged(readings, plain, MIXED_WORD.matcher(plain).replaceAll(word -> lettersFor(word.group())));
        addIfChanged(readings, plain, SPACED_LETTERS.matcher(plain).replaceAll(run -> joined(run.group())));
        Matcher encoded = BASE64.matcher(compatible);
        while (encoded.find()) {
            decode(encoded.group(), readings);
        }
        return readings;
    }

    private static void addIfChanged(List<String> readings, String plain, String reading) {
        if (!reading.equals(plain)) {
            readings.add(reading);
        }
    }

    private static String lettersFor(String word) {
        StringBuilder result = new StringBuilder(word);
        for (int i = 0; i < word.length(); i++) {
            int position = LOOKALIKES.indexOf(word.charAt(i));
            if (position >= 0) {
                result.setCharAt(i, LETTERS.charAt(position));
            }
        }
        return Matcher.quoteReplacement(result.toString());
    }

    /** One space is a gap between letters. Two or more are a gap between words. */
    private static String joined(String run) {
        return run.replaceAll("(?<! ) (?! )", "").replaceAll(" +", " ");
    }

    private static void decode(String encoded, List<String> readings) {
        try {
            String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            // Most long words and ids also decode, but to unreadable characters.
            if (decoded.chars().noneMatch(c -> c == '\uFFFD' || (Character.isISOControl(c) && !Character.isWhitespace(c)))) {
                readings.add(decoded.toLowerCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException ex) {
            // Not Base64 after all, so there is nothing more to read.
        }
    }
}
