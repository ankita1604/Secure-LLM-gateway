package io.github.ankita1604.gateway.model;

import org.springframework.stereotype.Component;

/** Stands in for a real model: no API key, no cost. It repeats what it received, which makes masking easy to see. */
@Component
public class MockModelClient implements ModelClient {

    @Override
    public String answer(String prompt) {
        return "This is a mock answer. The model received: " + prompt;
    }
}
