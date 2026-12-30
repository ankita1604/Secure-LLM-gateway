package io.github.ankita1604.gateway.pii;

import java.util.Set;

/** Text that is safe to pass on, and the kinds of personal data that were removed from it. */
public record MaskedText(String text, Set<PiiType> found) {
}
