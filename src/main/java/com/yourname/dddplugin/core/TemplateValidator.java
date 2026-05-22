package com.yourname.dddplugin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public final class TemplateValidator {

    private static final Pattern CONTEXT_NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_\\-]{0,63}$");

    private TemplateValidator() {}

    public static ValidationResult validateContextName(String name) {
        List<String> errors = new ArrayList<>();
        if (name == null || name.isBlank()) {
            errors.add("Bounded Context name must not be empty.");
            return ValidationResult.failure(errors);
        }
        if (!CONTEXT_NAME_PATTERN.matcher(name.strip()).matches()) {
            errors.add("Bounded Context name must start with a letter and contain only letters, digits, hyphens, or underscores (max 64 characters).");
        }
        return errors.isEmpty() ? ValidationResult.success() : ValidationResult.failure(errors);
    }

    public static ValidationResult validateTemplateName(String name) {
        if (name == null || name.isBlank()) {
            return ValidationResult.failure(List.of("Template name must not be empty."));
        }
        return ValidationResult.success();
    }

    public static ValidationResult validateSelection(DddTreeModel model) {
        if (model == null) return ValidationResult.failure(List.of("DddTreeModel must not be null."));
        if (!model.hasSelectedDirectories()) {
            return ValidationResult.failure(List.of("At least one DDD folder must be selected to generate a scaffold."));
        }
        return ValidationResult.success();
    }

    public static ValidationResult validate(String contextName, DddTreeModel model) {
        ValidationResult nameResult = validateContextName(contextName);
        ValidationResult selectionResult = validateSelection(model);
        if (nameResult.isValid() && selectionResult.isValid()) return ValidationResult.success();
        List<String> allErrors = new ArrayList<>(nameResult.errors());
        allErrors.addAll(selectionResult.errors());
        return ValidationResult.failure(allErrors);
    }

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
            if (errors == null || errors.isEmpty()) throw new IllegalArgumentException("A failure result must have at least one error message.");
            return new ValidationResult(false, errors);
        }

        public boolean isValid() { return valid; }
        public List<String> errors() { return errors; }
        public String firstError() { return errors.isEmpty() ? "" : errors.get(0); }
    }
}
