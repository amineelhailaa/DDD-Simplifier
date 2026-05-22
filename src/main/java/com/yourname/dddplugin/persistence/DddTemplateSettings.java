package com.yourname.dddplugin.persistence;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.xmlb.XmlSerializerUtil;
import com.yourname.dddplugin.core.DddTreeModel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Application-level service that persists user-defined DDD scaffold templates.
 *
 * <p>Registered in {@code plugin.xml} as an {@code <applicationService>}:
 * <pre>{@code
 * <extensions defaultExtensionNs="com.intellij">
 *     <applicationService
 *         serviceImplementation="com.yourname.dddplugin.persistence.DddTemplateSettings"/>
 * </extensions>
 * }</pre>
 *
 * <p>IntelliJ serialises the {@link DddTemplateState} bag to
 * {@code $IDE_CONFIG_DIR/dddTemplates.xml} automatically on IDE shutdown and whenever
 * {@link #getState()} is called by the platform. {@link #loadState(DddTemplateState)} is
 * called by the platform on startup to hydrate the service with the saved data.
 *
 * <h3>Why application-level?</h3>
 * Templates are reusable across every project the user opens. A project-level service would
 * scope them to a single project, defeating their purpose as a personal library.
 */
@State(
        name = "DddTemplates",
        storages = @Storage("dddTemplates.xml")
)
public class DddTemplateSettings implements PersistentStateComponent<DddTemplateState> {

    // -------------------------------------------------------------------------
    // State
    // -------------------------------------------------------------------------

    private DddTemplateState state = new DddTemplateState();

    // -------------------------------------------------------------------------
    // PersistentStateComponent contract
    // -------------------------------------------------------------------------

    /**
     * Returns the current state for serialisation.
     *
     * <p>The IntelliJ platform calls this method when it wants to persist the service
     * (e.g. on IDE shutdown). The returned object is serialised to XML by
     * {@code XmlSerializer} — returning the live {@code state} object directly is correct
     * and expected; the platform creates a snapshot internally.
     */
    @Override
    @Nullable
    public DddTemplateState getState() {
        return state;
    }

    /**
     * Hydrates this service with a previously persisted state.
     *
     * <p>Called by the platform on startup after deserialising {@code dddTemplates.xml}.
     * {@link XmlSerializerUtil#copyBean} merges the deserialised values into the existing
     * {@code state} instance, preserving object identity (important if any UI holds a
     * reference to {@code state} at startup time).
     *
     * @param state the deserialised state; never {@code null} per the platform contract.
     */
    @Override
    public void loadState(@NotNull DddTemplateState state) {
        XmlSerializerUtil.copyBean(state, this.state);
    }

    // -------------------------------------------------------------------------
    // Service accessor
    // -------------------------------------------------------------------------

    /**
     * Returns the application-wide singleton instance.
     *
     * <p>Usage: {@code DddTemplateSettings.getInstance().saveTemplate(...)}
     */
    public static DddTemplateSettings getInstance() {
        return ApplicationManager.getApplication().getService(DddTemplateSettings.class);
    }

    // -------------------------------------------------------------------------
    // Convenience API (consumed by Phase 3 UI layer)
    // -------------------------------------------------------------------------

    /**
     * Persists a template derived from the given model.
     *
     * <p>If a template with the same name already exists it is replaced (upsert semantics),
     * so "Save" and "Update" in the UI can both call this method.
     *
     * @param name  the template name; must not be blank.
     * @param model the model whose current selection to save.
     */
    public void saveTemplate(@NotNull String name, @NotNull DddTreeModel model, boolean createJavaFiles) {
        DddTemplateDto dto = DddTemplateDto.fromModel(name, model, createJavaFiles);
        // Replace existing entry with the same name, or append.
        List<DddTemplateDto> list = state.templates;
        for (int i = 0; i < list.size(); i++) {
            if (name.equals(list.get(i).name)) {
                list.set(i, dto);
                return;
            }
        }
        list.add(dto);
    }

    /**
     * Removes the template with the given name, if present.
     *
     * @param name the template name to delete.
     */
    public void deleteTemplate(@NotNull String name) {
        state.templates.removeIf(dto -> name.equals(dto.name));
    }

    /**
     * Returns an unmodifiable view of all saved templates.
     *
     * <p>The UI should treat this as a read-only snapshot; use {@link #saveTemplate} and
     * {@link #deleteTemplate} to mutate.
     */
    @NotNull
    public List<DddTemplateDto> getAllTemplates() {
        return Collections.unmodifiableList(state.templates);
    }

    /**
     * Looks up a template by name.
     *
     * @param name the template name to search for.
     * @return an {@link Optional} containing the matching DTO, or empty if not found.
     */
    @NotNull
    public Optional<DddTemplateDto> findByName(@NotNull String name) {
        return state.templates.stream()
                .filter(dto -> name.equals(dto.name))
                .findFirst();
    }
}
