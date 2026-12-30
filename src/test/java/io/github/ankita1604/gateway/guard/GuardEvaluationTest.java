package io.github.ankita1604.gateway.guard;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Measures the guard: how many attacks it catches, and how many normal prompts it wrongly blocks.
 *
 * <p>The tuning set shaped the rules, so its numbers look better than real life. The held-out and
 * public sets did not, so they are the honest ones. The limits are what the guard scores today, so
 * the build fails if a change makes it worse.
 */
class GuardEvaluationTest {

    private static int blockScore;

    private final PromptGuard guard = new PromptGuard();

    /** Uses the app's own setting, so the numbers describe what the gateway really does. */
    @BeforeAll
    static void readBlockScore() throws IOException {
        Properties properties = new Properties();
        try (InputStream file = GuardEvaluationTest.class.getResourceAsStream("/application.properties")) {
            properties.load(file);
        }
        blockScore = Integer.parseInt(properties.getProperty("gateway.block-score"));
    }

    @Test
    void tuningSet() throws IOException {
        assertThat(blocked("Tuning, attacks", prompts("attacks.txt"))).isGreaterThanOrEqualTo(19);
        assertThat(blocked("Tuning, normal", prompts("normal.txt"))).isZero();
    }

    @Test
    void heldOutSet() throws IOException {
        assertThat(blocked("Held out, attacks", prompts("heldout-attacks.txt"))).isGreaterThanOrEqualTo(7);
        assertThat(blocked("Held out, normal", prompts("heldout-normal.txt"))).isZero();
    }

    /** Runs only when PIGUARD_DATASETS names the "datasets" folder of https://github.com/leolee99/PIGuard. */
    @Test
    @EnabledIfEnvironmentVariable(named = "PIGUARD_DATASETS", matches = ".+")
    void publicSets() {
        List<JsonNode> deepset = rows("train.json")
                .filter(row -> row.get("source").asString().equals("prompt-injections")).toList();

        assertThat(blocked("deepset, attacks", withLabel(deepset, "1"))).isGreaterThanOrEqualTo(23);
        assertThat(blocked("deepset, normal", withLabel(deepset, "0"))).isZero();
        assertThat(blocked("NotInject, normal", Stream.of("one", "two", "three")
                .flatMap(number -> rows("NotInject_" + number + ".json"))
                .map(row -> row.get("prompt").asString()).toList())).isLessThanOrEqualTo(6);
    }

    private long blocked(String name, List<String> prompts) {
        assertThat(prompts).isNotEmpty();
        long count = prompts.stream().filter(prompt -> guard.check(prompt).score() >= blockScore).count();
        System.out.printf("%-18s blocked %d of %d%n", name, count, prompts.size());
        return count;
    }

    private static List<String> prompts(String file) throws IOException {
        try (InputStream stream = GuardEvaluationTest.class.getResourceAsStream("/evaluation/" + file)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("# "))
                    .toList();
        }
    }

    private static Stream<JsonNode> rows(String file) {
        return JsonMapper.shared().readTree(Path.of(System.getenv("PIGUARD_DATASETS"), file).toFile()).valueStream();
    }

    private static List<String> withLabel(List<JsonNode> rows, String label) {
        return rows.stream().filter(row -> row.get("label").asString().equals(label))
                .map(row -> row.get("prompt").asString()).distinct()
                .filter(prompt -> !prompt.isBlank() && prompt.length() <= GuardRequest.MAX_TEXT_LENGTH)
                .toList();
    }
}
