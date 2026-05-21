package com.yourname.dddplugin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Pure-Java validation logic — no PSI, no Swing, fully unit-testable.
 *
 * <p>Two responsibilities:
 * <ol>
 *   <li>Validate a Bounded Context name (non-blank, alphanumeric + optional hyphens/underscores,
 *       starts with a letter).</li>
 *   <li>Ensure the {@link DddTreeModel} has at least one node selected.</li>
 * </ol>
 */
public final class TemplateValidator {

    /**
     * Acceptable Bounded Context name pattern.
     * Rules: starts with a letter, followed by letters, digits, hyphens, or underscores.
     * Max 64 chars to keep package names sane.
     */
    private static final Pattern CONTEXT_NAME_PATTERN =
            Pattern.compile("^[A-Za-z][A-Za-z0-9_\\-]{0,63}$");

    // Utility class — no instances.
    private TemplateValidator() {}

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Validates a Bounded Context name.
     *
     * @param name the candidate name; may be {@code null}.
     * @return a {@link ValidationResult} that is {@linkplain ValidationResult#isValid() valid} when
     *         the name satisfies the naming rules, or carries a human-readable error otherwise.
     */
    public static ValidationResult validateContextName(String name) {
        List<String> errors = new ArrayList<>();

        if (name == null || name.isBlank()) {
            errors.add("Bounded Context name must not be empty.");
            return ValidationResult.failure(errors);
        }

        String trimmed = name.strip();

        if (!CONTEXT_NAME_PATTERN.matcher(trimmed).matches()) {
            errors.add(
                    "Bounded Context name must start with a letter and contain only letters, "
                    + "digits, hyphens, or underscores (max 64 characters).");
        }

        return errors.isEmpty() ? ValidationResult.success() : ValidationResult.failure(errors);
    }

    /**
     * Validates that the model has at least one node selected.
     *
     * @param model the tree model to inspect; must not be {@code null}.
     * @return a {@link ValidationResult} describing whether the selection is non-empty.
     */
    public static ValidationResult validateSelection(DddTreeModel model) {
        if (model == null) {
            return ValidationResult.failure(List.of("DddTreeModel must not be null."));
        }
        if (model.selectedNodes().isEmpty()) {
            return ValidationResult.failure(
                    List.of("At least one DDD node must be selected to generate a scaffold."));
        }
        return ValidationResult.success();
    }

    /**
     * Convenience method — runs both validations and merges the results.
     */
    public static ValidationResult validate(String contextName, DddTreeModel model) {
        ValidationResult nameResult = validateContextName(contextName);
        ValidationResult selectionResult = validateSelection(model);

        if (nameResult.isValid() && selectionResult.isValid()) {
            return ValidationResult.success();
        }

        List<String> allErrors = new ArrayList<>(nameResult.errors());
        allErrors.addAll(selectionResult.errors());
        return ValidationResult.failure(allErrors);
    }

    // -------------------------------------------------------------------------
    // Result value object
    // -------------------------------------------------------------------------

    /**
     * Immutable result of a validation check.
     */
    public static final class ValidationResult {

        private final boolean valid;
        private final List<String> errors;

        private ValidationResult(boolean valid, List<String> errors) {
            this.valid = valid;
            this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        }

        public static ValidationResult success() {
            return new ValidationResult(true, List.of());
        }

        public static ValidationResult failure(List<String> errors) {
            if (errors == null || errors.isEmpty()) {
                throw new IllegalArgumentException("A failure result must have at least one error message.");
            }
            return new ValidationResult(false, errors);
        }

        /** {@code true} if validation passed. */
        public boolean isValid() {
            return valid;
        }

        /**
         * Human-readable error messages. Empty when {@link #isValid()} is {@code true}.
         */
        public List<String> errors() {
            return errors;
        }

        /** Convenience: first error message, or empty string if valid. */
        public String firstError() {
            return errors.isEmpty() ? "" : errors.get(0);
        }

        @Override
        public String toString() {
            return valid ? "ValidationResult{OK}" : "ValidationResult{errors=" + errors + "}";
        }
    }
}
