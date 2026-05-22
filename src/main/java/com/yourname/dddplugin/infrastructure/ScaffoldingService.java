package com.yourname.dddplugin.infrastructure;

import com.intellij.ide.highlighter.JavaFileType;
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
import com.yourname.dddplugin.core.TemplateRenderResult;
import org.jetbrains.annotations.NotNull;

public class ScaffoldingService {

    private static final Logger LOG = Logger.getInstance(ScaffoldingService.class);

    private final Project project;

    public ScaffoldingService(@NotNull Project project) {
        this.project = project;
    }

    public void generate(@NotNull ActionContext context, @NotNull TemplateRenderResult result) {
        if (result.directories().isEmpty()) throw new IllegalArgumentException("At least one directory must be generated.");

        WriteCommandAction.runWriteCommandAction(project, "Create DDD Scaffold", null, () -> {
            PsiDirectory rootDir = resolveRootDirectory(context);
            for (String directory : result.directories()) {
                createDirectoryAtPath(rootDir, directory);
            }
            for (var entry : result.files().entrySet()) {
                createFileAtPath(rootDir, entry.getKey(), entry.getValue());
            }
        });
    }

    @NotNull
    private PsiDirectory resolveRootDirectory(@NotNull ActionContext context) {
        VirtualFile vf = LocalFileSystem.getInstance().findFileByPath(context.targetDirectoryPath());
        if (vf == null || !vf.isDirectory()) {
            throw new RuntimeException("Target directory not found in VFS: " + context.targetDirectoryPath() + "\nRefresh the project and try again.");
        }
        PsiDirectory dir = PsiManager.getInstance(project).findDirectory(vf);
        if (dir == null) throw new RuntimeException("Cannot resolve PSI directory for: " + context.targetDirectoryPath());
        return dir;
    }

    private PsiDirectory createDirectoryAtPath(@NotNull PsiDirectory rootDir, @NotNull String directoryPath) {
        String[] segments = directoryPath.split("/");
        PsiDirectory current = rootDir;
        try {
            for (String segment : segments) {
                if (segment == null || segment.isBlank()) continue;
                PsiDirectory existing = current.findSubdirectory(segment);
                current = existing != null ? existing : current.createSubdirectory(segment);
            }
            return current;
        } catch (IncorrectOperationException e) {
            LOG.error("Failed to create scaffold directory: " + directoryPath, e);
            throw new RuntimeException("Failed to create directory \"" + directoryPath + "\": " + e.getMessage(), e);
        }
    }

    private void createFileAtPath(@NotNull PsiDirectory rootDir, @NotNull String filePath, @NotNull String content) {
        String[] segments = filePath.split("/");
        if (segments.length == 0) return;

        try {
            PsiDirectory current = rootDir;
            for (int i = 0; i < segments.length - 1; i++) {
                String dirName = segments[i];
                PsiDirectory existing = current.findSubdirectory(dirName);
                current = existing != null ? existing : current.createSubdirectory(dirName);
            }

            String fileName = segments[segments.length - 1];
            if (current.findFile(fileName) != null) {
                LOG.warn("Skipping existing file (will not overwrite): " + current.getVirtualFile().getPath() + "/" + fileName);
                return;
            }

            String normalizedContent = content.replace("\r\n", "\n").replace("\r", "\n");
            PsiFile psiFile = PsiFileFactory.getInstance(project).createFileFromText(fileName, JavaFileType.INSTANCE, normalizedContent);
            current.add(psiFile);
        } catch (IncorrectOperationException e) {
            LOG.error("Failed to create scaffold file: " + filePath, e);
            throw new RuntimeException("Failed to create \"" + filePath + "\": " + e.getMessage(), e);
        }
    }
}
