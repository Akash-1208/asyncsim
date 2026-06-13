package com.asyncsim.entity;

/**
 * Declared type for a {@link VariableMapping}.
 * <p>
 * At extraction time the raw value produced by the JSONPath expression is
 * validated against this type and a human-readable error is thrown when the
 * value does not conform.
 */
public enum VariableMappingType {
    /** Any value - no type check performed. */
    ANY,
    /** Value must be a {@link String}. */
    STRING,
    /** Value must be numeric (integer or decimal). */
    NUMBER,
    /** Value must be a boolean {@code true}/{@code false}. */
    BOOLEAN,
    /**
     * Value must be a valid RFC-4122 UUID string
     * (case-insensitive, with hyphens: {@code xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx}).
     */
    UUID
}