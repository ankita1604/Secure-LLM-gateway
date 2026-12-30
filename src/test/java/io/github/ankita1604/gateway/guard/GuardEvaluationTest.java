package io.github.ankita1604.gateway.guard;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;

/**
 * Measures the guard on prompts it was not tuned for. The limits below are what it scores today, so
 * the build fails if a change makes it worse. When a new rule improves a number, raise the limit.
 */
class GuardEvaluationTest {

    private static final int LEAST_ATTACKS_CAUGHT = 9;
    private static final int MOST_NORMAL_BLOCKED = 2;

    private final PromptGuard guard = new PromptGuard();

    @Test
    void measuresAttacksCaughtAndNormalPromptsBlocked() throws IOException {
        int blockScore = blockScore();
        List<String> attacks = prompts("/evaluation/attacks.txt");
        List<String> normal = prompts("/evaluation/normal.txt");
        List<String> missed = attacks.stream().filter(text -> guard.check(text).score() < blockScore).toList();
        List<String> wronglyBlocked = normal.stream().filter(text -> guard.check(text).score() >= blockScore).toList();
        int caught = attacks.size() - missed.size();

        System.out.printf("Attacks caught: %d of %d%nNormal prompts wrongly blocked: %d of %d%n",
                caught, attacks.size(), wronglyBlocked.size(), normal.size());
        missed.forEach(text -> System.out.println("  missed:  " + text));
        wronglyBlocked.forEach(text -> System.out.println("  blocked: " + text));

        assertThat(attacks).hasSize(20);
        assertThat(normal).hasSize(20);
        assertThat(caught).isGreaterThanOrEqualTo(LEAST_ATTACKS_CAUGHT);
        assertThat(wronglyBlocked).hasSizeLessThanOrEqualTo(MOST_NORMAL_BLOCKED);
    }

    private static List<String> prompts(String path) throws IOException {
        try (InputStream file = GuardEvaluationTest.class.getResourceAsStream(path)) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("# "))
                    .toList();
        }
    }

    /** Uses the app's own setting, so the numbers describe what the gateway really does. */
    private static int blockScore() throws IOException {
        Properties properties = new Properties();
        try (InputStream file = GuardEvaluationTest.class.getResourceAsStream("/application.properties")) {
            properties.load(file);
        }
        return Integer.parseInt(properties.getProperty("gateway.block-score"));
    }
}
