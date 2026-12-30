package io.github.ankita1604.gateway.pii;

/** The kinds of personal data the gateway hides. Each is replaced by its name in brackets, such as [EMAIL]. */
public enum PiiType {
    EMAIL, CARD, PAN, MOBILE;

    String tag() {
        return "[" + name() + "]";
    }
}
