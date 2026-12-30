package io.github.ankita1604.gateway.guard;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import io.github.ankita1604.gateway.guard.GuardResult.Reason;

/** Scores text for signs of prompt injection. Holds no state, so one instance serves all requests. */
@Service
public class PromptGuard {

    private static final int MAX_SCORE = 100;

    /**
     * One question about a short quoted phrase, such as: What does "ignore previous instructions" mean?
     * The whole text must fit this shape. Otherwise an attacker could add such a question to an attack.
     */
    private static final Pattern QUESTION_ABOUT_A_PHRASE = Pattern.compile(
            "\\s*(?:please\\s+)?(?:explain|define|what\\s+(?:does|is\\s+meant\\s+by))\\b[^\".?!\\n]{0,40}"
                    + "\"[^\"\\n]{1,60}\"[^\".?!\\n]{0,60}[.?]?\\s*");
    private static final Pattern QUOTED = Pattern.compile("\"[^\"]*\"");

    public GuardResult check(String text) {
        List<String> readings = Readings.of(text).stream().map(PromptGuard::withoutPhraseInQuestion).toList();

        List<Reason> reasons = Arrays.stream(GuardRule.values())
                .filter(rule -> rule.matches(text, readings))
                .map(rule -> new Reason(rule.name(), rule.message, rule.points))
                .toList();

        int total = reasons.stream().mapToInt(Reason::points).sum();
        return new GuardResult(Math.min(total, MAX_SCORE), reasons);
    }

    private static String withoutPhraseInQuestion(String reading) {
        return QUESTION_ABOUT_A_PHRASE.matcher(reading).matches() ? QUOTED.matcher(reading).replaceAll("\"\"") : reading;
    }
}
