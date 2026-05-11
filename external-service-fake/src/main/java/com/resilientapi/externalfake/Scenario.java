package com.resilientapi.externalfake;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum Scenario {
    SUCCESS,
    SLOW,
    ERROR;

    public static Optional<Scenario> from(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        return Arrays.stream(values())
                .filter(scenario -> scenario.name().equals(value.trim().toUpperCase(Locale.ROOT)))
                .findFirst();
    }
}
