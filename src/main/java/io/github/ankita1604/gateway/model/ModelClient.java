package io.github.ankita1604.gateway.model;

/**
 * The language model behind the gateway. The rest of the code knows only this interface, so moving
 * from the mock to a real model means adding one class and changing nothing else.
 */
public interface ModelClient {

    /** @param prompt text that has already been checked and masked */
    String answer(String prompt);
}
