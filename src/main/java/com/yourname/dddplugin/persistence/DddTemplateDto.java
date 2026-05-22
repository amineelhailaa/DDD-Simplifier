package com.yourname.dddplugin.persistence;

import com.yourname.dddplugin.core.DddTreeModel;

import java.util.ArrayList;
import java.util.List;

public class DddTemplateDto {

    public String name = "";
    public boolean createJavaFiles = true;
    public DddTemplateNodeDto root = null;

    /** Legacy v1.0 field. Kept so old templates can still load. */
    public List<String> selectedNodeNames = new ArrayList<>();

    public DddTemplateDto() {}

    public static DddTemplateDto fromModel(String name, DddTreeModel model, boolean createJavaFiles) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Template name must not be blank.");
        if (model == null) throw new IllegalArgumentException("DddTreeModel must not be null.");
        DddTemplateDto dto = new DddTemplateDto();
        dto.name = name.strip();
        dto.createJavaFiles = createJavaFiles;
        dto.root = DddTemplateNodeDto.fromNode(model.root());
        return dto;
    }

    public DddTreeModel toModel() {
        if (root != null) {
            return new DddTreeModel(root.toNode());
        }
        return DddTreeModel.defaultModel();
    }

    @Override
    public String toString() {
        return "DddTemplateDto{name='" + name + "', createJavaFiles=" + createJavaFiles + "}";
    }
}
