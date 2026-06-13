package com.asyncsim.service;

import com.asyncsim.entity.VariableMapping;
import com.asyncsim.entity.VariableMappingType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Extracts named variables from the trigger-context JSON document.
 *
 * <h3>Auto-map mode</h3>
 * When {@code autoMapBody} is {@code true} every top-level key inside the
 * {@code body} object is mapped into the variable map first (as {@code ANY}).
 * Explicit {@link VariableMapping} entries are applied afterwards and will
 * override any auto-mapped entry that shares the same name.
 *
 * <h3>Type validation</h3>
 * Each explicit mapping may carry a {@link VariableMappingType}.  After the
 * JSONPath value is extracted the type contract is checked and a descriptive
 * {@link IllegalArgumentException} is thrown on mismatch.
 */
@Component
public class VariableExtractor {

    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private final ObjectMapper objectMapper;

    public VariableExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Extract variables without auto-map (legacy convenience overload).
     */
    public Map<String, Object> extract(String rawJson, List<VariableMapping> mappings) {
        return extract(rawJson, mappings, false);
    }

    /**
     * Extract variables, optionally auto-mapping all top-level body fields first.
     *
     * @param rawJson      the trigger context JSON produced by {@code TriggerContextBuilder}
     * @param mappings     explicit variable mapping declarations (may be null)
     * @param autoMapBody  when {@code true} flatten {@code $.body.*} into the result first
     */
    public Map<String, Object> extract(String rawJson, List<VariableMapping> mappings, boolean autoMapBody) {
        Map<String, Object> variables = new LinkedHashMap<>();
        Object document = JsonPath.parse(rawJson).json();

        // -- 1. Auto-map: add every top-level body field as ANY ----------------
        if (autoMapBody) {
            try {
                Object bodyNode = JsonPath.read(document, "$.body");
                if (bodyNode instanceof Map<?, ?> rawMap) {
                    // convert to Map<String,Object> via Jackson for safety
                    Map<String, Object> bodyMap = objectMapper.convertValue(
                            rawMap, new TypeReference<Map<String, Object>>() {});
                    variables.putAll(bodyMap);
                }
            } catch (PathNotFoundException ignored) {
                // body absent - nothing to auto-map
            }
        }

        // -- 2. Explicit mappings (override auto-mapped values) ----------------
        if (mappings == null) {
            return variables;
        }
        for (VariableMapping mapping : mappings) {
            Object value;
            try {
                value = JsonPath.read(document, mapping.jsonPath());
            } catch (PathNotFoundException ex) {
                if (Boolean.TRUE.equals(mapping.optional())) {
                    continue;   // silently skip optional fields that are absent
                }
                throw new IllegalArgumentException(
                        "Could not extract variable '" + mapping.name() + "' using path '" + mapping.jsonPath()
                                + "'. Check that the trigger request includes the expected field. "
                                + "Mark the mapping as optional if the field may be absent."
                );
            }
            validateType(mapping, value);
            variables.put(mapping.name(), value);
        }
        return variables;
    }

    // -- Type validation -------------------------------------------------------

    private void validateType(VariableMapping mapping, Object value) {
        VariableMappingType type = mapping.type() == null ? VariableMappingType.ANY : mapping.type();
        if (type == VariableMappingType.ANY) {
            return;
        }
        if (value == null) {
            // null is acceptable for any type (absence of value)
            return;
        }
        switch (type) {
            case STRING -> {
                if (!(value instanceof String)) {
                    throw new IllegalArgumentException(
                            "Variable '" + mapping.name() + "' must be a STRING but got "
                                    + value.getClass().getSimpleName() + ": " + value);
                }
            }
            case NUMBER -> {
                boolean isNumber = (value instanceof Number);
                if (!isNumber && value instanceof String s) {
                    try { Double.parseDouble(s); isNumber = true; } catch (NumberFormatException ignored) {}
                }
                if (!isNumber) {
                    throw new IllegalArgumentException(
                            "Variable '" + mapping.name() + "' must be a NUMBER but got: " + value);
                }
            }
            case BOOLEAN -> {
                if (!(value instanceof Boolean)) {
                    throw new IllegalArgumentException(
                            "Variable '" + mapping.name() + "' must be a BOOLEAN but got "
                                    + value.getClass().getSimpleName() + ": " + value);
                }
            }
            case UUID -> {
                if (!(value instanceof String s) || !UUID_PATTERN.matcher(s).matches()) {
                    throw new IllegalArgumentException(
                            "Variable '" + mapping.name() + "' must be a valid UUID (xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx) "
                                    + "but got: " + value);
                }
            }
            default -> { /* ANY handled above */ }
        }
    }
}
