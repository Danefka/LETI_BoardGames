package ru.leti.boardgames.validation;

public final class DomainValues {
    private DomainValues() {
    }

    public static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.strip();
    }
}
