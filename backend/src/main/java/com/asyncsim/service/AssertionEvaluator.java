package com.asyncsim.service;

import com.asyncsim.entity.AssertionRule;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates a list of {@link AssertionRule}s against the trigger context JSON.
 *
 * <p>Rules are short-circuiting per rule (if a field doesn't exist, subsequent
 * checks for that rule's {@code oneOf} / {@code matches} are skipped). However
 * ALL rules are evaluated and all failures are reported at once so the caller
 * receives a complete picture of what went wrong.
 */
@Component
public class AssertionEvaluator {

    /**
     * Evaluates all rules and returns a list of human-readable failure messages.
     * An empty list means every rule passed.
     *
     * @param rules       the assertion rules defined on the template
     * @param contextJson the full trigger context JSON produced by {@link TriggerContextBuilder}
     * @return list of failure messages; empty if all rules pass
     */
    public List<String> evaluate(List<AssertionRule> rules, String contextJson) {
        List<String> failures = new ArrayList<>();
        if (rules == null || rules.isEmpty()) {
            return failures;
        }

        Object document = JsonPath.parse(contextJson).json();

        for (AssertionRule rule : rules) {
            if (rule.path() == null || rule.path().isBlank()) {
                continue;
            }

            Object value;
            try {
                value = JsonPath.read(document, rule.path());
            } catch (PathNotFoundException ex) {
                // Field is missing
                if (Boolean.TRUE.equals(rule.exists())) {
                    failures.add("Field '" + rule.path() + "' is required but was not found in the request");
                }
                // oneOf / matches also implicitly fail if the field doesn't exist
                if (rule.oneOf() != null && !rule.oneOf().isEmpty()) {
                    failures.add("Field '" + rule.path() + "' is required to be one of " + rule.oneOf() + " but was not found");
                }
                if (rule.matches() != null && !rule.matches().isBlank()) {
                    failures.add("Field '" + rule.path() + "' must match pattern '" + rule.matches() + "' but was not found");
                }
                continue;
            }

            String strValue = value == null ? "" : String.valueOf(value);

            // exists check
            if (Boolean.TRUE.equals(rule.exists()) && value == null) {
                failures.add("Field '" + rule.path() + "' must not be null");
                continue;
            }

            // oneOf check
            if (rule.oneOf() != null && !rule.oneOf().isEmpty()) {
                if (!rule.oneOf().contains(strValue)) {
                    failures.add("Field '" + rule.path() + "' must be one of " + rule.oneOf() + " but was '" + strValue + "'");
                }
            }

            // matches (regex) check
            if (rule.matches() != null && !rule.matches().isBlank()) {
                try {
                    if (!strValue.matches(rule.matches())) {
                        failures.add("Field '" + rule.path() + "' value '" + strValue + "' does not match pattern '" + rule.matches() + "'");
                    }
                } catch (Exception ex) {
                    failures.add("Field '" + rule.path() + "' - invalid regex pattern '" + rule.matches() + "': " + ex.getMessage());
                }
            }
        }

        return failures;
    }
}