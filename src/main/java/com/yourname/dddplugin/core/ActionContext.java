package com.yourname.dddplugin.core;

import java.util.Objects;

/**
 * Immutable value object capturing the IDE context at the moment the action was triggered.
 * Passed through every downstream layer so callers can never accidentally swap parameters.
 */
public record ActionContext(String projectPath, String targetDirectoryPath) {

    public ActionContext {
        Objects.requireNonNull(projectPath, "projectPath must not be null");
        Objects.requireNonNull(targetDirectoryPath, "targetDirectoryPath must not be null");
        if (projectPath.isBlank()) {
            throw new IllegalArgumentException("projectPath must not be blank");
        }
        if (targetDirectoryPath.isBlank()) {
            throw new IllegalArgumentException("targetDirectoryPath must not be blank");
        }
    }
}
