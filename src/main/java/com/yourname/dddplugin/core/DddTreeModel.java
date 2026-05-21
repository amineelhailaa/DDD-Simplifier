package com.yourname.dddplugin.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java model of the DDD scaffold hierarchy.
 *
 * <p>The four top-level layers are modelled as {@link Layer}. Each layer owns a fixed set of
 * {@link Node} entries (sub-packages / archetypes). The checked/unchecked state of every node is
 * held in {@code selectedNodes}; the UI widget reads and writes through this object so the
 * selection can be validated and serialised without any Swing dependency.
 */
public final class DddTreeModel {

    // -------------------------------------------------------------------------
    // Enumeration of DDD layers
    // -------------------------------------------------------------------------

    public enum Layer {
        DOMAIN,
        APPLICATION,
        INFRASTRUCTURE,
        PRESENTATION
    }

    // -------------------------------------------------------------------------
    // Enumeration of all scaffold nodes, grouped by layer
    // -------------------------------------------------------------------------

    public enum Node {
        // Domain layer
        DOMAIN_ENTITIES(Layer.DOMAIN, "entities"),
        DOMAIN_VALUE_OBJECTS(Layer.DOMAIN, "valueobjects"),
        DOMAIN_AGGREGATES(Layer.DOMAIN, "aggregates"),
        DOMAIN_REPOSITORIES(Layer.DOMAIN, "repositories"),
        DOMAIN_EVENTS(Layer.DOMAIN, "events"),
        DOMAIN_SERVICES(Layer.DOMAIN, "services"),

        // Application layer
        APPLICATION_USE_CASES(Layer.APPLICATION, "usecases"),
        APPLICATION_SERVICES(Layer.APPLICATION, "services"),
        APPLICATION_DTOS(Layer.APPLICATION, "dtos"),
        APPLICATION_PORTS(Layer.APPLICATION, "ports"),

        // Infrastructure layer
        INFRASTRUCTURE_PERSISTENCE(Layer.INFRASTRUCTURE, "persistence"),
        INFRASTRUCTURE_MESSAGING(Layer.INFRASTRUCTURE, "messaging"),
        INFRASTRUCTURE_CONFIG(Layer.INFRASTRUCTURE, "config"),
        INFRASTRUCTURE_ADAPTERS(Layer.INFRASTRUCTURE, "adapters"),

        // Presentation layer
        PRESENTATION_CONTROLLERS(Layer.PRESENTATION, "controllers"),
        PRESENTATION_VIEWS(Layer.PRESENTATION, "views"),
        PRESENTATION_PRESENTERS(Layer.PRESENTATION, "presenters");

        private final Layer layer;
        private final String directoryName;

        Node(Layer layer, String directoryName) {
            this.layer = layer;
            this.directoryName = directoryName;
        }

        public Layer layer() {
            return layer;
        }

        /** The sub-package directory name this node generates, e.g. {@code "entities"}. */
        public String directoryName() {
            return directoryName;
        }
    }

    // -------------------------------------------------------------------------
    // State
    // -------------------------------------------------------------------------

    private final Set<Node> selectedNodes;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /** Creates a model with every node selected (the default "full scaffold" state). */
    public DddTreeModel() {
        this.selectedNodes = EnumSet.allOf(Node.class);
    }

    /** Creates a model with only the explicitly provided nodes selected. */
    public DddTreeModel(Set<Node> selectedNodes) {
        this.selectedNodes = selectedNodes.isEmpty()
                ? EnumSet.noneOf(Node.class)
                : EnumSet.copyOf(selectedNodes);
    }

    // -------------------------------------------------------------------------
    // Selection mutators (used by the UI layer)
    // -------------------------------------------------------------------------

    public void select(Node node) {
        selectedNodes.add(node);
    }

    public void deselect(Node node) {
        selectedNodes.remove(node);
    }

    public void setSelected(Node node, boolean selected) {
        if (selected) {
            select(node);
        } else {
            deselect(node);
        }
    }

    // -------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------

    public boolean isSelected(Node node) {
        return selectedNodes.contains(node);
    }

    public boolean isLayerFullySelected(Layer layer) {
        return nodesForLayer(layer).stream().allMatch(selectedNodes::contains);
    }

    public boolean isLayerPartiallySelected(Layer layer) {
        Set<Node> layerNodes = nodesForLayer(layer);
        long selectedCount = layerNodes.stream().filter(selectedNodes::contains).count();
        return selectedCount > 0 && selectedCount < layerNodes.size();
    }

    /** Returns an unmodifiable snapshot of currently selected nodes. */
    public Set<Node> selectedNodes() {
        return Collections.unmodifiableSet(selectedNodes);
    }

    /**
     * Returns the selected nodes grouped by layer, preserving insertion order within each group.
     * Layers with no selected nodes are omitted from the map.
     */
    public Map<Layer, Set<Node>> selectedNodesByLayer() {
        Map<Layer, Set<Node>> result = new EnumMap<>(Layer.class);
        for (Node node : selectedNodes) {
            result.computeIfAbsent(node.layer(), l -> EnumSet.noneOf(Node.class)).add(node);
        }
        return Collections.unmodifiableMap(result);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Returns all nodes belonging to the given layer. */
    public static Set<Node> nodesForLayer(Layer layer) {
        Set<Node> result = EnumSet.noneOf(Node.class);
        for (Node node : Node.values()) {
            if (node.layer() == layer) {
                result.add(node);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    @Override
    public String toString() {
        return "DddTreeModel{selectedNodes=" + selectedNodes + "}";
    }
}
