package com.yourname.dddplugin.ui;

import com.yourname.dddplugin.core.BuiltInTemplates;
import com.yourname.dddplugin.persistence.DddTemplateDto;
import com.yourname.dddplugin.persistence.DddTemplateSettings;

import javax.swing.AbstractListModel;
import javax.swing.MutableComboBoxModel;
import java.util.List;
import java.util.Optional;

public class TemplateComboModel extends AbstractListModel<String> implements MutableComboBoxModel<String> {

    public static final String ADVANCED_DDD = "Advanced DDD";
    public static final String BASIC_DDD = "Basic DDD";

    private static final List<String> BUILT_IN_NAMES = List.of(ADVANCED_DDD, BASIC_DDD);

    private final DddTemplateSettings settings;
    private Object selectedItem = null;

    public TemplateComboModel(DddTemplateSettings settings) {
        if (settings == null) throw new IllegalArgumentException("settings must not be null");
        this.settings = settings;
    }

    @Override
    public int getSize() {
        return BUILT_IN_NAMES.size() + settings.getAllTemplates().size();
    }

    @Override
    public String getElementAt(int index) {
        if (index < 0 || index >= getSize()) return null;
        if (index < BUILT_IN_NAMES.size()) return BUILT_IN_NAMES.get(index);
        return settings.getAllTemplates().get(index - BUILT_IN_NAMES.size()).name;
    }

    @Override
    public Object getSelectedItem() {
        return selectedItem;
    }

    @Override
    public void setSelectedItem(Object anItem) {
        if ((selectedItem != null && !selectedItem.equals(anItem)) || (selectedItem == null && anItem != null)) {
            selectedItem = anItem;
            fireContentsChanged(this, -1, -1);
        }
    }

    @Override
    public void addElement(String item) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.saveTemplate() to add templates.");
    }

    @Override
    public void removeElement(Object obj) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.deleteTemplate() to remove templates.");
    }

    @Override
    public void insertElementAt(String item, int index) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.saveTemplate() to add templates.");
    }

    @Override
    public void removeElementAt(int index) {
        throw new UnsupportedOperationException("Use DddTemplateSettings.deleteTemplate() to remove templates.");
    }

    public Optional<DddTemplateDto> getSelectedTemplate() {
        if (selectedItem == null) return Optional.empty();
        String name = selectedItem.toString();
        if (ADVANCED_DDD.equals(name)) {
            return Optional.of(DddTemplateDto.fromModel(ADVANCED_DDD, BuiltInTemplates.advancedDdd(), true));
        }
        if (BASIC_DDD.equals(name)) {
            return Optional.of(DddTemplateDto.fromModel(BASIC_DDD, BuiltInTemplates.basicDdd(), true));
        }
        return settings.findByName(name);
    }

    public void reload() {
        if (selectedItem != null && !BUILT_IN_NAMES.contains(selectedItem.toString()) && settings.findByName(selectedItem.toString()).isEmpty()) {
            selectedItem = null;
        }
        fireContentsChanged(this, 0, getSize() - 1);
    }
}
