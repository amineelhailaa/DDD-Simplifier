package com.yourname.dddplugin.ui;

import com.yourname.dddplugin.persistence.DddTemplateDto;
import com.yourname.dddplugin.persistence.DddTemplateSettings;

import javax.swing.AbstractListModel;
import javax.swing.MutableComboBoxModel;
import java.util.List;
import java.util.Optional;

/**
 * MVP model/presenter for the template {@link javax.swing.JComboBox} in {@link DddWizardDialog}.
 *
 * <p>Responsibilities:
 * <ol>
 *   <li>Expose template names from {@link DddTemplateSettings} to the combo box via
 *       the standard {@link javax.swing.ComboBoxModel} contract.</li>
 *   <li>Track the currently selected template name.</li>
 *   <li>Provide {@link #getSelectedTemplate()} so the dialog can apply a template's
 *       node selection to the {@link com.yourname.dddplugin.core.DddTreeModel}.</li>
 *   <li>Offer {@link #reload()} so the dialog can refresh the list after save/delete
 *       without knowing anything about the persistence layer.</li>
 * </ol>
 *
 * <p>{@link DddTemplateSettings} is injected through the constructor — the model never
 * calls {@code DddTemplateSettings.getInstance()} itself, which keeps it testable without
 * a running IDE.
 *
 * <p>No IntelliJ UI SDK imports — only {@code javax.swing} and our own persistence classes.
 */
public class TemplateComboModel extends AbstractListModel<String> implements MutableComboBoxModel<String> {

    private final DddTemplateSettings settings;
    private Object selectedItem = null;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    /**
     * @param settings the application-level template store; must not be {@code null}.
     */
    public TemplateComboModel(DddTemplateSettings settings) {
        if (settings == null) throw new IllegalArgumentException("settings must not be null");
        this.settings = settings;
    }

    // -------------------------------------------------------------------------
    // ListModel contract
    // -------------------------------------------------------------------------

    @Override
    public int getSize() {
        return settings.getAllTemplates().size();
    }

    @Override
    public String getElementAt(int index) {
        List<DddTemplateDto> templates = settings.getAllTemplates();
        if (index < 0 || index >= templates.size()) return null;
        return templates.get(index).name;
    }

    // -------------------------------------------------------------------------
    // ComboBoxModel contract
    // -------------------------------------------------------------------------

    @Override
    public Object getSelectedItem() {
        return selectedItem;
    }

    /**
     * Called by the {@link javax.swing.JComboBox} when the user changes selection.
     * Fires a {@code contentsChanged} event so the combo repaints.
     */
    @Override
    public void setSelectedItem(Object anItem) {
        if ((selectedItem != null && !selectedItem.equals(anItem))
                || (selectedItem == null && anItem != null)) {
            selectedItem = anItem;
            fireContentsChanged(this, -1, -1);
        }
    }

    // -------------------------------------------------------------------------
    // MutableComboBoxModel contract (add/remove not used — persistence is external)
    // -------------------------------------------------------------------------

    /** Not used — templates are persisted via {@link DddTemplateSettings}. */
    @Override
    public void addElement(String item) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.saveTemplate() to add templates.");
    }

    /** Not used — templates are removed via {@link DddTemplateSettings}. */
    @Override
    public void removeElement(Object obj) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.deleteTemplate() to remove templates.");
    }

    /** Not used directly. */
    @Override
    public void insertElementAt(String item, int index) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.saveTemplate() to add templates.");
    }

    /** Not used directly. */
    @Override
    public void removeElementAt(int index) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.deleteTemplate() to remove templates.");
    }

    // -------------------------------------------------------------------------
    // Extended API
    // -------------------------------------------------------------------------

    /**
     * Returns the full {@link DddTemplateDto} for the currently selected template name,
     * or {@link Optional#empty()} if nothing is selected or the name no longer exists
     * in the store.
     *
     * <p>Called by {@link DddWizardDialog} to overwrite the tree model when the user
     * picks a template from the combo.
     */
    public Optional<DddTemplateDto> getSelectedTemplate() {
        if (selectedItem == null) return Optional.empty();
        return settings.findByName(selectedItem.toString());
    }

    /**
     * Re-queries {@link DddTemplateSettings} and fires a full {@code contentsChanged}
     * event so the combo repaints with the latest template list.
     *
     * <p>Call this after {@link DddTemplateSettings#saveTemplate} or
     * {@link DddTemplateSettings#deleteTemplate}.
     */
    public void reload() {
        // Clear selection if the previously selected item no longer exists.
        if (selectedItem != null && settings.findByName(selectedItem.toString()).isEmpty()) {
            selectedItem = null;
        }
        fireContentsChanged(this, 0, getSize() - 1);
    }
}
