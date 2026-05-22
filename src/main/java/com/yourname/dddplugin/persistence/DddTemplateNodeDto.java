package com.yourname.dddplugin.persistence;

import com.yourname.dddplugin.core.DddTreeModel.DddTreeNode;

import java.util.ArrayList;
import java.util.List;

public class DddTemplateNodeDto {
    public String id = "";
    public String name = "";
    public String pathSegment = "";
    public boolean selected = true;
    public boolean custom = false;
    public List<DddTemplateNodeDto> children = new ArrayList<>();

    public DddTemplateNodeDto() {}

    public static DddTemplateNodeDto fromNode(DddTreeNode node) {
        DddTemplateNodeDto dto = new DddTemplateNodeDto();
        dto.id = node.id();
        dto.name = node.name();
        dto.pathSegment = node.pathSegment();
        dto.selected = node.selected();
        dto.custom = node.custom();
        for (DddTreeNode child : node.children()) {
            dto.children.add(fromNode(child));
        }
        return dto;
    }

    public DddTreeNode toNode() {
        List<DddTreeNode> converted = new ArrayList<>();
        for (DddTemplateNodeDto child : children) {
            converted.add(child.toNode());
        }
        return new DddTreeNode(id, name, pathSegment, selected, custom, converted);
    }
}
