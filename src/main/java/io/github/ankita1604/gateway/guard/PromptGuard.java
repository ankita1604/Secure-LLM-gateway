package io.github.ankita1604.gateway.guard;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import io.github.ankita1604.gateway.guard.GuardResult.Reason;

/** Scores text for signs of prompt injection. Holds no state, so one instance serves all requests. */
@Service
public class PromptGuard {

    private static final int MAX_SCORE = 100;
    private static final Pattern INVISIBLE = Pattern.compile("\\p{Cf}");

    public GuardResult check(String text) {
        String normalized = normalize(text);

        List<Reason> reasons = Arrays.stream(GuardRule.values())
                .filter(rule -> rule.matches(text, normalized))
                .map(rule -> new Reason(rule.name(), rule.message, rule.points))
                .toList();

        int total = reasons.stream().mapToInt(Reason::points).sum();
        return new GuardResult(Math.min(total, MAX_SCORE), reasons);
    }

    /** Undoes cheap disguises, such as full-width letters or a zero-width space inside a word. */
    private static String normalize(String text) {
        String compatible = Normalizer.normalize(text, Normalizer.Form.NFKC);
        return INVISIBLE.matcher(compatible).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
