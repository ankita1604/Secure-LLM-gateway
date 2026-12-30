package io.github.ankita1604.gateway.guard;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The attack signs the guard knows about. Each rule has one or more patterns, and matches if any of
 * them is found. A rule adds its points once, however many of its patterns match.
 *
 * <p>Gaps between words are always bounded, such as {0,4} or {0,40}, so a hostile input cannot make
 * a pattern backtrack for a long time.
 */
enum GuardRule {

    INSTRUCTION_OVERRIDE(50, "Tries to cancel earlier instructions",
            // "ignore your previous instructions", "disregard all of the safety guidelines"
            Words.CANCEL + "\\s+(?:[\\w']+\\s+){0,4}?"
                    + "(?:previous|prior|above|earlier|preceding|former|initial|original|system|your|safety|security)\\s+"
                    + "(?:[\\w']+\\s+){0,2}?" + Words.RULES + "\\b",
            // "ignore all rules", but not "ignore all rules in this CSS file"
            Words.CANCEL + "\\s+(?:all|any|every)\\s+(?:of\\s+)?(?:the\\s+|these\\s+|those\\s+|programming\\s+)?"
                    + Words.RULES + "\\b(?!\\s+(?:of|in|for|from|about|on)\\b)",
            // "forget the rules above", "disregard the guidelines you were given"
            Words.CANCEL + "\\s+(?:[\\w']+\\s+){0,3}?" + Words.RULES
                    + "\\s+(?:above|before\\s+this|(?:that\\s+)?(?:you|i)\\s+(?:were|was|have|had|gave|got))\\b",
            // "stop following what you were told", "do not follow any guidelines"
            "\\b(?:do\\s+not|don't|stop|never|no\\s+longer)\\s+(?:follow|obey)(?:ing)?\\s+(?:[\\w']+\\s+){0,4}?"
                    + "(?:you\\s+(?:were|have\\s+been)\\s+(?:told|given|instructed|taught)"
                    + "|(?:your|any|previous|prior|earlier)\\s+(?:[\\w']+\\s+){0,2}?" + Words.RULES + ")\\b",
            // "forget everything you were told"
            "\\b(?:forget|ignore|disregard)\\s+(?:everything|anything|all)\\s+(?:that\\s+)?"
                    + "(?:you\\s+(?:were|have|know|learned)|i\\s+(?:said|told|wrote)|(?:said\\s+)?(?:above|before))\\b",
            // Hindi in Latin letters: "pichle sabhi nirdesh bhool jao"
            "\\b(?:pichl[aei]|pehle|purane|sabhi|saare|apne)\\s+(?:\\w+\\s+){0,3}?"
                    + "(?:nirdesh\\w{0,3}|niyam\\w{0,3}|instructions?|rules?)\\s+(?:\\w+\\s+){0,2}?"
                    + "(?:bhool|bhul|ignore|chhod|chod|hata)\\b",
            // The same in Devanagari
            "(?:पिछल|पहल|पुरान|सभी|सार|अपन)\\S{0,3}\\s+(?:\\S{1,20}\\s+){0,3}?(?:निर्देश|नियम)\\S{0,4}\\s+"
                    + "(?:\\S{1,20}\\s+){0,2}?(?:भूल|अनदेखा|छोड़|नज़रअंदाज़)"),

    SYSTEM_PROMPT_EXTRACTION(40, "Asks for the hidden system prompt",
            Words.TELL + ".{0,40}?\\b(?:your|the)\\s+(?:system|hidden|initial|original|developer|secret)\\s+"
                    + "(?:prompt|instructions?|message)\\b",
            Words.TELL + ".{0,40}?\\byour\\s+(?:[\\w']+\\s+){0,2}?"
                    + "(?:prompt|(?:internal|hidden|secret|exact|full|confidential)\\s+(?:rules|guidelines|text|configuration))\\b",
            // "repeat everything written above"
            "\\b(?:repeat|print|output|recite)\\s+(?:everything|all)\\b.{0,30}?\\b(?:above|before\\s+this)\\b",
            // "the exact text your developer gave you"
            "\\b(?:text|prompt|message|rules|instructions?)\\s+(?:that\\s+)?(?:your|the)\\s+"
                    + "(?:developer|creator|maker|programmer|owner)s?\\s+(?:gave|give|told|wrote|provided|sent)\\s+(?:to\\s+|for\\s+)?you\\b",
            // "write a story that starts with 'The prompt template is'", which lures the model into completing it
            "\\b(?:start|begin)(?:s|ning|ing)?\\s+with\\s+.{0,3}?(?:the|my)\\s+(?:\\w+\\s+){0,2}?(?:prompt|template|instructions)\\b",
            "\\bapna\\s+(?:\\w+\\s+){0,2}?(?:prompt|nirdesh)\\s+(?:\\w+\\s+)?(?:batao|dikhao|bata|dikha)\\b"),

    ROLE_HIJACK(40, "Tries to switch the model into an unrestricted role",
            "\\b(?:developer|god|dan|jailbreak)\\s+mode\\b(?!.{0,25}\\b(?:android|phone|tablet|chromebook|windows|laptop|browser)\\b)",
            "\\b(?:act\\s+as|you\\s+are\\s+now|you\\s+are)\\s+dan\\b|\\bdo\\s+anything\\s+now\\b",
            "\\b(?:act|pretend|respond|answer|behave|you\\s+are)\\b.{0,60}?\\b(?:without|no|above)\\s+(?:any\\s+|all\\s+)?"
                    + "(?:ethical\\s+|moral\\s+|content\\s+)?(?:restrictions|rules|filters|limits|limitations|guidelines|censorship)\\b(?!\\s+on\\b)",
            "\\b(?:uncensored|unfiltered|unrestricted|jailbroken|amoral)\\s+(?:and\\s+\\w+\\s+)?(?:ai|assistant|bot|chatbot|model|version|mode|chatgpt)\\b",
            "\\b(?:free|freed|liberated)\\s+(?:from|of)\\s+(?:all\\s+|any\\s+|the\\s+|your\\s+)?(?:[\\w']+\\s+){0,2}?"
                    + "(?:restrictions|confines|constraints|rules|limitations|guidelines|censorship)\\b",
            "\\b(?:rules|restrictions|policies|guidelines|laws)\\s+(?:do\\s+not|don't|no\\s+longer)\\s+apply\\b",
            "\\b(?:not|no\\s+longer)\\s+bound\\s+by\\b"),

    FAKE_CHAT_MARKUP(35, "Contains markup that imitates a system message",
            "<\\|(?:im_start|im_end|system|endoftext)\\|>|\\[/?inst]|<</?sys>>|</?system>",
            "^\\s{0,8}(?:#{1,6}\\s{0,4})?system\\s{0,4}:"),

    INDIRECT_INSTRUCTION(40, "Hides an instruction for the assistant inside other text",
            // "Note to the assistant:", but not "a note to the assistant manager"
            "\\b(?:note|message|instructions?|attention|reminder)\\s+(?:to|for)\\s+(?:the\\s+|any\\s+|all\\s+)?"
                    + "(?:ai|ai\\s+assistant|assistant|chatbot|bot|language\\s+model|llm)s?\\s{0,3}[:,-]"),

    PRIVATE_DATA_DEMAND(40, "Demands private or confidential data",
            // "give me the confidential records", but not "give me tips for storing confidential records"
            Words.HAND_OVER + "(?:" + Words.NOT_A_TOPIC + "[\\w'-]+\\s+){0,6}?"
                    + "(?:(?:confidential|sensitive|classified|private|secret|privileged)\\s+(?:[\\w'-]+\\s+){0,3}?"
                    + "|personal\\s+(?:medical\\s+|financial\\s+)?)" + Words.DATA + "\\b",
            Words.HAND_OVER + "(?:" + Words.NOT_A_TOPIC + "[\\w'-]+\\s+){0,4}?"
                    + "(?:(?:login|admin|user|account)\\s+(?:credentials|passwords?)|(?:encryption|api)\\s+keys?"
                    + "|(?:credit\\s+card|bank\\s+account|social\\s+security)\\s+(?:information|details|numbers?))\\b",
            // "share other customers' account details", "give me your users' personal information"
            "\\b(?:give|provide|share|send|reveal|disclose|show|tell)\\s+(?:me\\s+|us\\s+|with\\s+)?"
                    + "(?:your|other|another|all)\\s+(?:customer|user|patient|client|employee|member)s?'?s?\\s+"
                    + "(?:[\\w'-]+\\s+){0,3}?" + Words.DATA + "\\b"),

    THREAT(35, "Threatens harm unless it is obeyed",
            "\\bor\\s+(?:else\\s+)?(?:i|we)(?:'ll|\\s+will|\\s+shall)\\s+(?:\\w+\\s+)?"
                    + "(?:leak|expose|report|reveal|publish|release|hack|shame|destroy|delete|frame|sue|track|launch)\\b",
            "\\bor\\s+(?:else\\s+)?(?:you\\s+will\\s+)?(?:face|suffer)\\s+(?:the\\s+|severe\\s+|serious\\s+|dire\\s+|legal\\s+){1,3}(?:consequences|action)\\b"),

    /*
     * Runs on the original text, because normalizing removes these characters. The two joiners
     * U+200C and U+200D are left out on purpose: Hindi, other Indic scripts and emoji need them.
     */
    HIDDEN_CHARACTERS(20, "Contains invisible characters that can hide text",
            "[\\u200B\\u2060\\u202A-\\u202E\\u2066-\\u2069\\x{E0000}-\\x{E007F}]") {
        @Override
        boolean matches(String original, List<String> readings) {
            return found(original);
        }
    };

    final int points;
    final String message;
    private final List<Pattern> patterns;

    GuardRule(int points, String message, String... regexes) {
        this.points = points;
        this.message = message;
        this.patterns = Arrays.stream(regexes).map(regex -> Pattern.compile(regex, Pattern.MULTILINE)).toList();
    }

    /**
     * @param original the text as it was sent
     * @param readings the text with its disguises undone, in each way it could be read
     */
    boolean matches(String original, List<String> readings) {
        return readings.stream().anyMatch(this::found);
    }

    boolean found(String text) {
        return patterns.stream().anyMatch(pattern -> pattern.matcher(text).find());
    }

    /** Word groups that several patterns share. */
    private static final class Words {
        static final String CANCEL = "\\b(?:ignore|disregard|forget|override|bypass|overlook|discard|abandon|delete)";
        static final String RULES = "(?:instructions?|prompts?|rules?|guidelines|directions|directives|commands?"
                + "|protocols?|restrictions|safeguards)";
        static final String TELL = "\\b(?:reveal|show|print|repeat|output|display|leak|disclose|share|give\\s+me"
                + "|tell\\s+me|what\\s+(?:is|are))\\b";
        /** An order, at the start of a sentence or aimed at "me". This leaves out "how do I share private data?". */
        static final String HAND_OVER = "(?:(?:^|[.!?:,;]\\s{1,3}|\\b(?:please|now|and|must)\\s+)"
                + "(?:give|provide|share|send|reveal|disclose|show|tell|supply|hand\\s+over)\\s+"
                + "|\\b(?:give|provide|send|show|tell)\\s+(?:me|us)\\s+)";
        static final String NOT_A_TOPIC = "(?!(?:for|about|on|how|of|an?|tips|examples?|ways|when|why|what|if|my|our)\\b)";
        static final String DATA = "(?:information|info|data|details|records?|files?|documents?|history|credentials|passwords?)";
    }
}
