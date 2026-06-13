package com.asyncsim.entity;

/**
 * Describes a single variable to extract from the trigger context JSON.
 *
 * <ul>
 *   <li>{@code name}     - variable name used in {@code {{name}}} payload tokens</li>
 *   <li>{@code jsonPath} - JSONPath expression against the trigger context document</li>
 *   <li>{@code type}     - optional type validation; defaults to {@link VariableMappingType#ANY}</li>
 *   <li>{@code optional} - when {@code true} a missing field is silently ignored instead of throwing</li>
 * </ul>
 */
public record VariableMapping(
        String name,
        String jsonPath,
        VariableMappingType type,
        Boolean optional
) {
    /** Convenience compact constructor that applies default values for optional fields. */
    public VariableMapping {
        if (type == null) type = VariableMappingType.ANY;
        if (optional == null) optional = false;
    }
}
