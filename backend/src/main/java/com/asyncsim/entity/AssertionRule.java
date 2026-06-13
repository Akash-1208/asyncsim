package com.asyncsim.entity;

import java.util.List;

/**
 * Defines a single validation rule that is checked against the incoming request body
 * before variable extraction. If the rule fails, AsyncSim returns an immediate
 * error response with the template's configured assertionFailureStatus and body.
 *
 * <p>Rules are evaluated against the full trigger context JSON (same structure used
 * for variable extraction via JSONPath). You can assert on body fields, query params,
 * path variables, or the HTTP method.
 *
 * <p>Supported rule types (at least one must be set):
 * <ul>
 *   <li>{@code exists = true}  - the JSONPath must resolve to a non-null value</li>
 *   <li>{@code oneOf}          - the extracted value must be one of the listed strings</li>
 *   <li>{@code matches}        - the extracted value must match the given regex pattern</li>
 * </ul>
 */
public record AssertionRule(
        /** JSONPath expression evaluated against the trigger context. E.g. {@code $.missionId} */
        String path,

        /**
         * When {@code true}, the path must resolve to a non-null, non-missing value.
         * Null / absent means no existence check is performed.
         */
        Boolean exists,

        /**
         * The extracted value must be equal to one of these strings.
         * Null / empty means no oneOf check is performed.
         */
        List<String> oneOf,

        /**
         * The extracted value must match this Java regex pattern.
         * Null / blank means no regex check is performed.
         */
        String matches
) {
}