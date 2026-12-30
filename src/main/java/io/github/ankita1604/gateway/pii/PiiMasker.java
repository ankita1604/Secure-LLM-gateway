package io.github.ankita1604.gateway.pii;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/** Replaces personal data with a tag, so the model can still follow the sentence without seeing the value. */
@Component
public class PiiMasker {

    private static final Pattern EMAIL = Pattern.compile(
            "(?<![A-Za-z0-9._%+-])[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]{1,63}(?:\\.[A-Za-z0-9-]{1,63}){1,5}");

    /** 16 digits in fours, 15 digits in the Amex layout, or 13 to 19 digits with no gaps. */
    private static final Pattern CARD = Pattern.compile(
            "(?<!\\d)(?:\\d{4}([ -]?)\\d{4}\\1\\d{4}\\1\\d{4}|3[47]\\d{2}([ -]?)\\d{6}\\2\\d{5}|\\d{13,19})(?!\\d)");

    /** Five letters, four digits, one letter. The fourth letter is the holder type, which rules out most other codes. */
    private static final Pattern PAN = Pattern.compile(
            "\\b[A-Z]{3}[ABCFGHJLPT][A-Z]\\d{4}[A-Z]\\b", Pattern.CASE_INSENSITIVE);

    /** Ten digits starting 6 to 9, with an optional +91, 91 or 0 in front and an optional gap in the middle. */
    private static final Pattern MOBILE = Pattern.compile(
            "(?<!\\d)(?:\\+?91[ -]?|0)?[6-9]\\d{4}[ -]?\\d{5}(?!\\d)");

    public MaskedText mask(String text) {
        Set<PiiType> found = EnumSet.noneOf(PiiType.class);
        String result = replace(text, EMAIL, PiiType.EMAIL, match -> true, found);
        // Cards go before mobiles, so part of a card number is never taken for a phone number.
        result = replace(result, CARD, PiiType.CARD, PiiMasker::passesLuhnCheck, found);
        result = replace(result, PAN, PiiType.PAN, match -> true, found);
        result = replace(result, MOBILE, PiiType.MOBILE, match -> true, found);
        return new MaskedText(result, Collections.unmodifiableSet(found));
    }

    private static String replace(
            String text, Pattern pattern, PiiType type, Predicate<String> isReal, Set<PiiType> found) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder result = new StringBuilder();
        int copiedTo = 0;
        int searchFrom = 0;
        while (searchFrom <= text.length() && matcher.find(searchFrom)) {
            if (isReal.test(matcher.group())) {
                result.append(text, copiedTo, matcher.start()).append(type.tag());
                copiedTo = matcher.end();
                searchFrom = matcher.end();
                found.add(type);
            } else {
                // A real card may start inside a rejected match, so move on by one character only.
                searchFrom = matcher.start() + 1;
            }
        }
        return result.append(text, copiedTo, text.length()).toString();
    }

    /**
     * Card numbers end in a check digit. From the right, double every second digit (subtract 9 if
     * that passes 9) and add everything up: a real card number gives a multiple of 10.
     */
    static boolean passesLuhnCheck(String candidate) {
        String digits = candidate.replaceAll("\\D", "");
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(digits.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
        }
        return sum % 10 == 0;
    }
}
