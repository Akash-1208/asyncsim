package com.asyncsim.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders a payload template string by substituting {@code {{variable}}} tokens
 * with values from the provided variables map.
 *
 * <h3>Dynamic Function Tokens (F1)</h3>
 * Tokens prefixed with {@code $} are treated as generator functions that produce
 * fresh values at render time rather than echoing values from the request:
 * <ul>
 *   <li>{@code {{$randomUUID}}}  - a new random UUID</li>
 *   <li>{@code {{$timestamp}}}   - current epoch milliseconds</li>
 *   <li>{@code {{$isoDate}}}     - current UTC ISO-8601 datetime</li>
 *   <li>{@code {{$randomInt}}}   - a random positive integer</li>
 * </ul>
 *
 * <p>Generated values are returned in the {@link RenderResult#generatedValues()} map
 * (keyed without the {@code $} prefix, e.g. {@code randomUUID}). Callers should
 * persist these back to the run's {@code extractedVariables} so that later callback
 * steps can reference them as plain {@code {{randomUUID}}} tokens.
 *
 * <p>If the same function token appears multiple times in a single template string,
 * the same generated value is used for all occurrences within that render call.
 * If the variable map already contains a key matching a function name (without {@code $}),
 * the existing value takes priority and no new value is generated.
 */
@Component
public class PayloadRenderer {

    /** Matches {{anything}} including dollar-prefixed function tokens. */
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\\{\\{([^}]+)}}");

    /** Built-in generator functions keyed by the token name (without {{ or }}). */
    private static final Map<String, Supplier<String>> FUNCTION_REGISTRY = Map.of(
            "$randomUUID", () -> UUID.randomUUID().toString(),
            "$timestamp",  () -> String.valueOf(Instant.now().toEpochMilli()),
            "$isoDate",    () -> DateTimeFormatter.ISO_INSTANT.format(Instant.now().atOffset(ZoneOffset.UTC)),
            "$randomInt",  () -> String.valueOf(ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE))
    );

    /**
     * Renders the template, substituting all {@code {{variable}}} and
     * {@code {{$function}}} tokens.
     *
     * @param template  the template string; may be null or blank
     * @param variables variables extracted from the incoming request (read-only)
     * @return a {@link RenderResult} containing the rendered string and any
     *         newly generated function values
     */
    public RenderResult render(String template, Map<String, Object> variables) {
        if (template == null || template.isBlank()) {
            return new RenderResult("", Map.of());
        }

        // Collect generated values for this render call so the same token always
        // resolves to the same value within one template string.
        Map<String, String> generated = new LinkedHashMap<>();

        Matcher matcher = TOKEN_PATTERN.matcher(template);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String token = matcher.group(1).trim();
            String replacement = resolve(token, variables, generated);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return new RenderResult(result.toString(), Map.copyOf(generated));
    }

    /**
     * Convenience overload for callers that do not need the generated-values map
     * (e.g. rendering assertion failure bodies where write-back is not required).
     */
    public String renderString(String template, Map<String, Object> variables) {
        return render(template, variables).rendered();
    }

    // -- Internal -------------------------------------------------------------

    private String resolve(String token, Map<String, Object> variables, Map<String, String> generated) {
        // 1. Check if the token is a $function
        if (token.startsWith("$")) {
            String varName = token.substring(1); // e.g. "randomUUID"

            // If the run already has a value for this name (from a prior render), reuse it.
            if (variables.containsKey(varName)) {
                Object existing = variables.get(varName);
                return existing == null ? "" : String.valueOf(existing);
            }
            // If already generated in this render call, reuse the same value.
            if (generated.containsKey(varName)) {
                return generated.get(varName);
            }
            // Generate a new value.
            Supplier<String> fn = FUNCTION_REGISTRY.get(token);
            if (fn != null) {
                String value = fn.get();
                generated.put(varName, value);
                return value;
            }
            // Unknown $function - leave token as-is for debuggability.
            return "{{" + token + "}}";
        }

        // 2. Plain variable substitution from the variables map.
        if (variables.containsKey(token)) {
            Object value = variables.get(token);
            return value == null ? "" : String.valueOf(value);
        }

        // 3. Token not found - leave it as-is so template authors can spot typos.
        return "{{" + token + "}}";
    }

    /**
     * Result of a render operation.
     *
     * @param rendered        the fully substituted output string
     * @param generatedValues values produced by {@code $function} tokens during this render,
     *                        keyed by function name without the {@code $} prefix.
     *                        Callers should merge these into the run's {@code extractedVariables}.
     */
    public record RenderResult(String rendered, Map<String, String> generatedValues) {
    }
}
