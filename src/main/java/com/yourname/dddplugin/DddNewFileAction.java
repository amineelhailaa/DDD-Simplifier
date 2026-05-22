package com.yourname.dddplugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.ide.IdeView;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.LangDataKeys;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.yourname.dddplugin.core.ActionContext;
import com.yourname.dddplugin.infrastructure.GenerationOrchestrator;
import org.jetbrains.annotations.NotNull;

/**
 * IntelliJ action entry point — appears as <em>New → New DDD Bounded Context…</em> in the
 * Project tool window's right-click context menu.
 *
 * <h3>Registered in plugin.xml</h3>
 * <pre>{@code
 * <action id="DddNewFileAction"
 *         class="com.yourname.dddplugin.DddNewFileAction"
 *         text="New DDD Bounded Context..."
 *         description="Generate a DDD scaffold for a new Bounded Context">
 *   <add-to-group group-id="NewGroup" anchor="after" relative-to-action="NewDir"/>
 * </action>
 * }</pre>
 *
 * <h3>Responsibilities</h3>
 * <ol>
 *   <li>Extract the IDE context (project + right-clicked directory) from the action event.</li>
 *   <li>Build an {@link ActionContext} value object — the single typed parameter passed
 *       across all downstream layers.</li>
 *   <li>Delegate immediately to {@link GenerationOrchestrator}; zero logic lives here.</li>
 * </ol>
 *
 * <h3>Why split Action from Orchestrator?</h3>
 * {@code AnAction} is tightly coupled to the IntelliJ action system and is hard to test.
 * Moving all coordination logic to {@link GenerationOrchestrator} keeps it independently
 * testable and prevents this class from becoming a god object.
 */
public class DddNewFileAction extends AnAction {

    // -------------------------------------------------------------------------
    // AnAction — update (visibility / enablement guard)
    // -------------------------------------------------------------------------

    /**
     * Called by the platform on every UI repaint to decide whether the action should be
     * visible and enabled in the current context.
     *
     * <p>The action is shown only when:
     * <ul>
     *   <li>A project is open.</li>
     *   <li>The user has right-clicked on a <em>directory</em> (not a file).</li>
     * </ul>
     *
     * <p>Keeping this guard tight prevents the action from appearing in contexts where it
     * cannot succeed (e.g. right-clicking a Java file).
     */
    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getData(CommonDataKeys.PROJECT);
        VirtualFile directory = getTargetDirectory(e);

        boolean enabled = project != null && directory != null && directory.isDirectory();

        e.getPresentation().setEnabledAndVisible(enabled);
    }

    // -------------------------------------------------------------------------
    // AnAction — actionPerformed
    // -------------------------------------------------------------------------

    /**
     * Triggered when the user clicks <em>New DDD Bounded Context…</em>.
     *
     * <p>{@link #update} guarantees that {@code project} and a directory {@code virtualFile}
     * are non-null by the time this method runs. The null checks below are defensive guards
     * for static analysis and edge cases (e.g. rapid action invocation during project close).
     */
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getData(CommonDataKeys.PROJECT);
        VirtualFile directory = getTargetDirectory(e);

        if (project == null || directory == null || !directory.isDirectory()) return;

        // Build the immutable context value object.
        // project.getBasePath() is the filesystem root of the project (non-null for disk projects).
        String projectPath = project.getBasePath();
        if (projectPath == null) {
            // In-memory / default project — no meaningful base path; bail gracefully.
            return;
        }

        ActionContext context = new ActionContext(projectPath, directory.getPath());

        // Hand off to the orchestrator — this class stays thin.
        new GenerationOrchestrator().generate(project, context);
    }

    private VirtualFile getTargetDirectory(@NotNull AnActionEvent e) {
        IdeView ideView = e.getData(LangDataKeys.IDE_VIEW);
        if (ideView != null && ideView.getOrChooseDirectory() != null) {
            return ideView.getOrChooseDirectory().getVirtualFile();
        }

        VirtualFile selection = e.getData(CommonDataKeys.VIRTUAL_FILE);
        if (selection != null && selection.isDirectory()) {
            return selection;
        }

        return null;
    }
}
