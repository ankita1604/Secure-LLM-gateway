package io.github.ankita1604.gateway.guard;

import java.util.List;

/**
 * @param score   0 (no rule matched) to 100 (strong signs of an attack)
 * @param reasons one entry per rule that matched, so a caller can see where the score came from
 */
public record GuardResult(int score, List<Reason> reasons) {

    public record Reason(String code, String message, int points) {
    }
}
