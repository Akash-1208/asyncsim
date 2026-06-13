package com.asyncsim.service;

import java.util.List;

/**
 * Thrown by {@link AssertionEvaluator} when one or more request assertion rules fail.
 * The controller layer catches this and returns the template's configured
 * {@code assertionFailureStatus} and {@code assertionFailureBody}.
 */
public class AssertionFailureException extends RuntimeException {

    private final int status;
    private final String body;
    private final List<String> failures;

    public AssertionFailureException(int status, String body, List<String> failures) {
        super("Request assertion failed: " + String.join("; ", failures));
        this.status = status;
        this.body = body;
        this.failures = List.copyOf(failures);
    }

    /** The HTTP status code to return (from {@code assertionFailureStatus}). */
    public int getStatus() { return status; }

    /** The raw body template to return (may be null; from {@code assertionFailureBody}). */
    public String getBody() { return body; }

    /** Human-readable description of every rule that failed. */
    public List<String> getFailures() { return failures; }
}