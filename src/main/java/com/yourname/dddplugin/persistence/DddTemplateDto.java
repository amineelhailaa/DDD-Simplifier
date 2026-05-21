package com.yourname.dddplugin.persistence;

import com.yourname.dddplugin.core.DddTreeModel;
import com.yourname.dddplugin.core.DddTreeModel.Node;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Serialisation-friendly representation of a saved DDD scaffold template.
 *
 * <p>IntelliJ's {@code XmlSerializerUtil} requires public mutable fields and a no-arg
 * constructor to round-trip objects through XML. {@link DddTreeModel} intentionally has
 * neither (private final fields, no setters) so it can remain a pure-Java value object.
 * This DTO bridges that gap: it is the form stored on disk; callers convert to/from
 * {@link DddTreeModel} via {@link #fromModel} and {@link #toModel}.
 *
 * <p>No IntelliJ SDK imports — this class compiles without the platform SDK on the classpath.
 */
public class DddTemplateDto {

    // -------------------------------------------------------------------------
    // Public mutable fields — required by XmlSerializerUtil
    // -------------------------------------------------------------------------

    /** Human-readable template name (e.g. "Full DDD", "CQRS Lite"). */
    public String name = "";

    /**
     * Ordered list of {@link Node#name()} values representing the selected scaffold nodes.
     * Stored as strings so the XML file remains human-readable and forward-compatible
     * if enum entries are added in a later version.
     */
    public List<String> selectedNodeNames = new ArrayList<>();

    // -------------------------------------------------------------------------
    // No-arg constructor (explicit for clarity; required by XmlSerializerUtil)
    // -------------------------------------------------------------------------

    public DddTemplateDto() {}

    // -------------------------------------------------------------------------
    // Factory — DddTreeModel → DddTemplateDto
    // -------------------------------------------------------------------------

    /**
     * Creates a {@code DddTemplateDto} from a live {@link DddTreeModel}.
     *
     * @param name  the template name; must not be blank.
     * @param model the model whose selected nodes to persist.
     * @return a new DTO ready for serialisation.
     */
    public static DddTemplateDto fromModel(String name, DddTreeModel model) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Template name must not be blank.");
        }
        if (model == null) {
            throw new IllegalArgumentException("DddTreeModel must not be null.");
        }

        DddTemplateDto dto = new DddTemplateDto();
        dto.name = name.strip();
        for (Node node : model.selectedNodes()) {
            dto.selectedNodeNames.add(node.name());
        }
        return dto;
    }

    // -------------------------------------------------------------------------
    // Converter — DddTemplateDto → DddTreeModel
    // -------------------------------------------------------------------------

    /**
     * Reconstructs a {@link DddTreeModel} from this DTO.
     *
     * <p>Node names that no longer exist in the {@link Node} enum (e.g. removed in a plugin
     * update) are silently skipped, keeping the model valid even after schema evolution.
     *
     * @return a new {@link DddTreeModel} reflecting the stored selection.
     */
    public DddTreeModel toModel() {
        Set<Node> selected = EnumSet.noneOf(Node.class);
        for (String nodeName : selectedNodeNames) {
            try {
                selected.add(Node.valueOf(nodeName));
            } catch (IllegalArgumentException ignored) {
                // Unknown node name — plugin was downgraded or enum was renamed; skip safely.
            }
        }
        return new DddTreeModel(selected);
    }

    // -------------------------------------------------------------------------
    // Object overrides
    // -------------------------------------------------------------------------

    @Override
    public String toString() {
        return "DddTemplateDto{name='" + name + "', selectedNodeNames=" + selectedNodeNames + "}";
    }
}
