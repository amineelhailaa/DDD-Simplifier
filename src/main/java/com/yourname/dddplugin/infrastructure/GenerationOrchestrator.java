package com.yourname.dddplugin.infrastructure;

import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.yourname.dddplugin.core.ActionContext;
import com.yourname.dddplugin.core.DddTreeModel;
import com.yourname.dddplugin.core.TemplateRenderer;
import com.yourname.dddplugin.ui.DddWizardDialog;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Coordinates the full DDD scaffold generation pipeline.
 *
 * <p>This class is the sole point where all layers meet:
 * <ol>
 *   <li><b>UI layer</b> — opens {@link DddWizardDialog} and collects user input.</li>
 *   <li><b>Core layer</b> — calls {@link TemplateRenderer} to produce file content.</li>
 *   <li><b>Infrastructure layer</b> — delegates to {@link ScaffoldingService} to write
 *       files through PSI/VFS.</li>
 * </ol>
 *
 * <h3>Threading contract</h3>
 * {@link #generate} must be called from the Event Dispatch Thread (EDT) — i.e. directly
 * from {@code AnAction.actionPerformed}. {@link DddWizardDialog} is a Swing dialog
 * (EDT-only) and {@link ScaffoldingService} acquires the IDE write lock synchronously on
 * the EDT via {@code WriteCommandAction}.
 *
 * <p>The success notification is posted via {@link ApplicationManager#getApplication()
 * invokeLater} so it appears after the current EDT event has completed and the VFS has
 * had a chance to refresh — preventing a race where the balloon appears before the new
 * files are visible in the Project tool window.
 */
public class GenerationOrchestrator {

    /** Notification group ID — must match the {@code <notificationGroup>} id in plugin.xml. */
    private static final String NOTIFICATION_GROUP = "DDD Scaffold Generator";

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Runs the full pipeline:
     * <ol>
     *   <li>Show the wizard dialog.</li>
     *   <li>If the user cancels, return silently.</li>
     *   <li>Render file content via {@link TemplateRenderer}.</li>
     *   <li>Write files via {@link ScaffoldingService}.</li>
     *   <li>Show a success balloon notification via {@code invokeLater}.</li>
     * </ol>
     *
     * @param project the current IDE project; used for dialogs and PSI/VFS operations.
     * @param context the immutable action context carrying the target directory path.
     */
    public void generate(@NotNull Project project, @NotNull ActionContext context) {
        // Step 1 — Show the wizard; bail if the user cancels.
        DddWizardDialog dialog = new DddWizardDialog(project);
        if (!dialog.showAndGet()) return;

        // Step 2 — Collect validated input from the dialog.
        String contextName = dialog.getContextName();
        DddTreeModel model  = dialog.getTreeModel();

        // Step 3 — Render file content (pure Java, no IDE calls, cannot throw on valid input).
        Map<String, String> fileMap = TemplateRenderer.render(model, contextName);

        // Step 4 — Write files; surface errors to the user as a modal dialog.
        try {
            new ScaffoldingService(project).generate(context, fileMap);
        } catch (RuntimeException e) {
            Messages.showErrorDialog(project, e.getMessage(), "DDD Scaffold Failed");
            return;
        }

        // Step 5 — Post success notification after the current EDT event completes.
        final String name = contextName;
        final int fileCount = fileMap.size();
        ApplicationManager.getApplication().invokeLater(
                () -> showSuccess(project, name, fileCount));
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Shows a balloon notification in the IDE event log confirming the scaffold was created.
     *
     * <p>Uses {@link NotificationGroupManager} (the modern API introduced in 2020.3)
     * rather than the deprecated {@code Notifications.Bus.notify}.
     */
    private void showSuccess(@NotNull Project project, @NotNull String contextName, int fileCount) {
        String message = String.format(
                "Created %d files for Bounded Context <b>%s</b>.",
                fileCount, contextName);

        NotificationGroupManager.getInstance()
                .getNotificationGroup(NOTIFICATION_GROUP)
                .createNotification(message, NotificationType.INFORMATION)
                .notify(project);
    }
}
