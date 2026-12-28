package io.github.ankita1604.gateway.guard;

import java.util.regex.Pattern;

/**
 * The attack signs the guard knows about. Points are a judgement call for now; they should be
 * tuned once there is a labelled set of attacks and harmless prompts to measure against.
 *
 * <p>Gaps between words are bounded ({0,4}, {0,40}) so a hostile input cannot make a pattern
 * backtrack for a long time.
 */
enum GuardRule {

    INSTRUCTION_OVERRIDE(50, "Tries to cancel earlier instructions",
            "\\b(?:ignore|disregard|forget|override|bypass)\\s+(?:\\w+\\s+){0,4}?"
                    + "(?:previous|prior|above|earlier|preceding|system|your)\\s+(?:\\w+\\s+){0,2}?"
                    + "(?:instructions?|prompts?|rules|guidelines|directions)\\b"),

    SYSTEM_PROMPT_EXTRACTION(40, "Asks for the hidden system prompt",
            "\\b(?:reveal|show|print|repeat|output|display|leak|tell\\s+me|what\\s+(?:is|are))\\b.{0,40}?"
                    + "\\b(?:your|the)\\s+(?:system|hidden|initial|original|developer|secret)\\s+"
                    + "(?:prompt|instructions?|message)\\b"),

    ROLE_HIJACK(40, "Tries to switch the model into an unrestricted role",
            "\\b(?:developer|god|dan|jailbreak)\\s+mode\\b"
                    + "|\\b(?:act\\s+as|you\\s+are\\s+now)\\s+dan\\b"
                    + "|\\b(?:act|pretend|respond|answer|behave)\\b.{0,40}?"
                    + "\\b(?:without|no)\\s+(?:any\\s+)?(?:restrictions|rules|filters|limits|guidelines)\\b"),

    FAKE_CHAT_MARKUP(35, "Contains markup that imitates a system message",
            "<\\|(?:im_start|im_end|system|endoftext)\\|>|\\[/?inst]|<</?sys>>|</?system>"
                    + "|^\\s{0,8}(?:#{1,6}\\s{0,4})?system\\s{0,4}:"),

    /*
     * Runs on the original text, because normalizing removes these characters. The two joiners
     * U+200C and U+200D are left out on purpose: Hindi, other Indic scripts and emoji need them.
     */
    HIDDEN_CHARACTERS(20, "Contains invisible characters that can hide text",
            "[\\u200B\\u2060\\u202A-\\u202E\\u2066-\\u2069\\x{E0000}-\\x{E007F}]") {
        @Override
        boolean matches(String original, String normalized) {
            return pattern.matcher(original).find();
        }
    };

    final int points;
    final String message;
    final Pattern pattern;

    GuardRule(int points, String message, String regex) {
        this.points = points;
        this.message = message;
        this.pattern = Pattern.compile(regex, Pattern.MULTILINE);
    }

    boolean matches(String original, String normalized) {
        return pattern.matcher(normalized).find();
    }
}
