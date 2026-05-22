package com.yourname.dddplugin.infrastructure;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDirectory;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.PsiManager;
import com.intellij.util.IncorrectOperationException;
import com.yourname.dddplugin.core.ActionContext;
import com.intellij.ide.highlighter.JavaFileType;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Materialises scaffold files on disk using IntelliJ's PSI and VFS APIs.
 *
 * <p>Consumes the {@code Map<String, String>} produced by
 * {@link com.yourname.dddplugin.core.TemplateRenderer}: keys are relative paths such as
 * {@code "domain/entities/OrderEntity.java"}, values are complete Java source strings.
 *
 * <h3>Why PSI instead of raw {@code java.io.File}?</h3>
 * <ul>
 *   <li>PSI operations participate in the IDE's undo stack.</li>
 *   <li>The VFS is notified immediately — the Project tool window refreshes without
 *       requiring a manual "Synchronize".</li>
 *   <li>{@link WriteCommandAction} acquires the write lock safely, preventing
 *       {@code ReadWriteAccessException} crashes on the EDT.</li>
 * </ul>
 *
 * <h3>Threading contract</h3>
 * {@link #generate} must be called from the Event Dispatch Thread (EDT).
 * {@link WriteCommandAction#runWriteCommandAction} will acquire the write lock synchronously
 * on the EDT — do NOT call this from a background thread.
 */
public class ScaffoldingService {

    private static final Logger LOG = Logger.getInstance(ScaffoldingService.class);

    private final Project project;

    public ScaffoldingService(@NotNull Project project) {
        this.project = project;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Creates all directories and source files described by {@code fileMap} under the
     * directory identified by {@link ActionContext#targetDirectoryPath()}.
     *
     * <p>All filesystem mutations are wrapped in a single {@link WriteCommandAction} so
     * the entire scaffold appears as one undoable operation in the IDE.
     *
     * @param context the IDE context carrying the target directory path.
     * @param fileMap relative-path → Java source map from {@link com.yourname.dddplugin.core.TemplateRenderer}.
     * @throws RuntimeException (user-readable message) if the target directory cannot be
     *                          resolved or if PSI creation fails.
     */
    public void generate(@NotNull ActionContext context, @NotNull Map<String, String> fileMap) {
        if (fileMap.isEmpty()) {
            throw new IllegalArgumentException("fileMap must not be empty.");
        }

        WriteCommandAction.runWriteCommandAction(project, "Create DDD Scaffold", null, () -> {
            PsiDirectory rootDir = resolveRootDirectory(context);
            for (Map.Entry<String, String> entry : fileMap.entrySet()) {
                createFileAtPath(rootDir, entry.getKey(), entry.getValue());
            }
        });
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Resolves the target directory path from {@link ActionContext} to a {@link PsiDirectory}.
     *
     * @throws RuntimeException if the path cannot be found or is not a directory.
     */
    @NotNull
    private PsiDirectory resolveRootDirectory(@NotNull ActionContext context) {
        VirtualFile vf = LocalFileSystem.getInstance()
                .findFileByPath(context.targetDirectoryPath());

        if (vf == null || !vf.isDirectory()) {
            throw new RuntimeException(
                    "Target directory not found in VFS: " + context.targetDirectoryPath()
                    + "\nRefresh the project and try again.");
        }

        PsiDirectory dir = PsiManager.getInstance(project).findDirectory(vf);
        if (dir == null) {
            throw new RuntimeException(
                    "Cannot resolve PSI directory for: " + context.targetDirectoryPath());
        }

        return dir;
    }

    /**
     * Creates the full directory tree and the source file for a single map entry.
     *
     * <p>Example: for key {@code "domain/entities/OrderEntity.java"}:
     * <ol>
     *   <li>Ensures {@code domain/} exists under {@code rootDir}.</li>
     *   <li>Ensures {@code entities/} exists under {@code domain/}.</li>
     *   <li>Creates {@code OrderEntity.java} with the supplied source in {@code entities/}.</li>
     * </ol>
     *
     * <p>Existing subdirectories are reused; existing files are skipped with a warning
     * (never overwritten — the user's work is safe).
     *
     * @param rootDir  the PSI directory corresponding to the right-clicked folder.
     * @param filePath relative path with forward slashes, e.g. {@code "domain/entities/OrderEntity.java"}.
     * @param content  complete Java source to write into the file.
     */
    private void createFileAtPath(
            @NotNull PsiDirectory rootDir,
            @NotNull String filePath,
            @NotNull String content) {

        String[] segments = filePath.split("/");
        if (segments.length == 0) return;

        try {
            // Walk / create intermediate directories.
            PsiDirectory current = rootDir;
            for (int i = 0; i < segments.length - 1; i++) {
                String dirName = segments[i];
                PsiDirectory existing = current.findSubdirectory(dirName);
                current = (existing != null) ? existing : current.createSubdirectory(dirName);
            }

            // Create the source file in the leaf directory.
            String fileName = segments[segments.length - 1];

            if (current.findFile(fileName) != null) {
                LOG.warn("Skipping existing file (will not overwrite): "
                        + current.getVirtualFile().getPath() + "/" + fileName);
                return;
            }

            PsiFile psiFile = PsiFileFactory.getInstance(project)
                    .createFileFromText(fileName, JavaFileType.INSTANCE, content);
            current.add(psiFile);

        } catch (IncorrectOperationException e) {
            LOG.error("Failed to create scaffold file: " + filePath, e);
            throw new RuntimeException(
                    "Failed to create \"" + filePath + "\": " + e.getMessage(), e);
        }
    }
}
