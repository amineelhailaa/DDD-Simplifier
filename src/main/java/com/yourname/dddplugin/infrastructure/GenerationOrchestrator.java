package com.yourname.dddplugin.infrastructure;

import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.yourname.dddplugin.core.ActionContext;
import com.yourname.dddplugin.core.DddTreeModel;
import com.yourname.dddplugin.core.TemplateRenderResult;
import com.yourname.dddplugin.core.TemplateRenderer;
import com.yourname.dddplugin.ui.DddWizardDialog;
import org.jetbrains.annotations.NotNull;

public class GenerationOrchestrator {

    private static final String NOTIFICATION_GROUP = "DDD Scaffold Generator";

    public void generate(@NotNull Project project, @NotNull ActionContext context) {
        DddWizardDialog dialog = new DddWizardDialog(project);
        if (!dialog.showAndGet()) return;

        String contextName = dialog.getContextName();
        DddTreeModel model = dialog.getTreeModel();
        boolean createJavaFiles = dialog.isCreateJavaFilesSelected();

        TemplateRenderResult result = TemplateRenderer.render(model, contextName, createJavaFiles);

        try {
            new ScaffoldingService(project).generate(context, result);
        } catch (RuntimeException e) {
            Messages.showErrorDialog(project, e.getMessage(), "DDD Scaffold Failed");
            return;
        }

        ApplicationManager.getApplication().invokeLater(
                () -> showSuccess(project, contextName, result.directories().size(), result.files().size()));
    }

    private void showSuccess(@NotNull Project project, @NotNull String contextName, int directoryCount, int fileCount) {
        String message = String.format(
                "Created %d folders and %d files for Bounded Context <b>%s</b>.",
                directoryCount, fileCount, contextName);

        NotificationGroupManager.getInstance()
                .getNotificationGroup(NOTIFICATION_GROUP)
                .createNotification(message, NotificationType.INFORMATION)
                .notify(project);
    }
}
