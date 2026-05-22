package com.yourname.dddplugin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class DddTreeModel {

    public static final String ROOT_ID = "root";
    public static final String CONTEXT_PLACEHOLDER = "${context}";

    private final DddTreeNode root;

    public DddTreeModel() {
        this(defaultRoot());
    }

    public DddTreeModel(DddTreeNode root) {
        this.root = Objects.requireNonNull(root, "root must not be null");
    }

    public DddTreeNode root() {
        return root;
    }

    public List<String> selectedDirectoryPaths(String contextName) {
        List<String> paths = new ArrayList<>();
        collectSelectedPaths(root, "", sanitizePathSegment(contextName), paths);
        return Collections.unmodifiableList(paths);
    }

    public boolean hasSelectedDirectories() {
        return root.children.stream().anyMatch(DddTreeNode::hasSelectedDescendantOrSelf);
    }

    public Optional<DddTreeNode> findById(String id) {
        return findById(root, id);
    }

    public DddTreeNode addChild(DddTreeNode parent, String name) {
        String segment = sanitizePathSegment(name);
        DddTreeNode child = DddTreeNode.custom(name.strip(), segment);
        parent.addChild(child);
        return child;
    }

    public boolean remove(DddTreeNode node) {
        if (node == null || node == root) return false;
        return remove(root, node);
    }

    public boolean moveUp(DddTreeNode node) {
        return move(node, -1);
    }

    public boolean moveDown(DddTreeNode node) {
        return move(node, 1);
    }

    public static DddTreeModel defaultModel() {
        return new DddTreeModel();
    }

    public static String sanitizePathSegment(String raw) {
        if (raw == null || raw.isBlank()) return "folder";
        String cleaned = raw.strip()
                .replaceAll("([a-z])([A-Z])", "$1-$2")
                .replaceAll("[^A-Za-z0-9_-]+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "")
                .toLowerCase();
        return cleaned.isBlank() ? "folder" : cleaned;
    }

    private static DddTreeNode defaultRoot() {
        DddTreeNode root = DddTreeNode.system(ROOT_ID, "DDD Structure", "");

        DddTreeNode domain = DddTreeNode.system("domain", "Domain", "domain");
        DddTreeNode aggregates = DddTreeNode.system("domain.aggregates", "Aggregates", "aggregates");
        DddTreeNode aggregateRoot = DddTreeNode.system("domain.aggregates.context", "Bounded Context Aggregate", CONTEXT_PLACEHOLDER);
        aggregateRoot.addChild(DddTreeNode.system("domain.aggregates.context.entities", "Entities", "entities"));
        aggregateRoot.addChild(DddTreeNode.system("domain.aggregates.context.valueobjects", "Value Objects", "valueobjects"));
        aggregateRoot.addChild(DddTreeNode.system("domain.aggregates.context.events", "Events", "events"));
        aggregateRoot.addChild(DddTreeNode.system("domain.aggregates.context.services", "Services", "services"));
        aggregates.addChild(aggregateRoot);
        domain.addChild(aggregates);
        domain.addChild(DddTreeNode.system("domain.repositories", "Repositories", "repositories"));

        DddTreeNode application = DddTreeNode.system("application", "Application", "application");
        application.addChild(DddTreeNode.system("application.usecases", "Use Cases", "usecases"));
        application.addChild(DddTreeNode.system("application.services", "Services", "services"));
        application.addChild(DddTreeNode.system("application.dtos", "DTOs", "dtos"));
        application.addChild(DddTreeNode.system("application.ports", "Ports", "ports"));

        DddTreeNode infrastructure = DddTreeNode.system("infrastructure", "Infrastructure", "infrastructure");
        infrastructure.addChild(DddTreeNode.system("infrastructure.persistence", "Persistence", "persistence"));
        infrastructure.addChild(DddTreeNode.system("infrastructure.messaging", "Messaging", "messaging"));
        infrastructure.addChild(DddTreeNode.system("infrastructure.config", "Config", "config"));
        infrastructure.addChild(DddTreeNode.system("infrastructure.adapters", "Adapters", "adapters"));

        DddTreeNode presentation = DddTreeNode.system("presentation", "Presentation", "presentation");
        presentation.addChild(DddTreeNode.system("presentation.controllers", "Controllers", "controllers"));
        presentation.addChild(DddTreeNode.system("presentation.views", "Views", "views"));
        presentation.addChild(DddTreeNode.system("presentation.presenters", "Presenters", "presenters"));

        DddTreeNode api = DddTreeNode.system("api", "API", "api");
        api.addChild(DddTreeNode.system("api.controllers", "Controllers", "controllers"));
        api.addChild(DddTreeNode.system("api.requests", "Requests", "requests"));
        api.addChild(DddTreeNode.system("api.responses", "Responses", "responses"));

        root.addChild(domain);
        root.addChild(application);
        root.addChild(infrastructure);
        root.addChild(presentation);
        root.addChild(api);

        return root;
    }

    private void collectSelectedPaths(DddTreeNode node, String parentPath, String contextSegment, List<String> paths) {
        String currentPath = parentPath;
        if (node != root) {
            String segment = CONTEXT_PLACEHOLDER.equals(node.pathSegment) ? contextSegment : node.pathSegment;
            currentPath = parentPath.isBlank() ? segment : parentPath + "/" + segment;
            if (node.selected) {
                paths.add(currentPath);
            }
        }
        for (DddTreeNode child : node.children) {
            collectSelectedPaths(child, currentPath, contextSegment, paths);
        }
    }

    private Optional<DddTreeNode> findById(DddTreeNode node, String id) {
        if (node.id.equals(id)) return Optional.of(node);
        for (DddTreeNode child : node.children) {
            Optional<DddTreeNode> found = findById(child, id);
            if (found.isPresent()) return found;
        }
        return Optional.empty();
    }

    private boolean remove(DddTreeNode parent, DddTreeNode target) {
        if (parent.children.remove(target)) return true;
        for (DddTreeNode child : parent.children) {
            if (remove(child, target)) return true;
        }
        return false;
    }

    private boolean move(DddTreeNode target, int delta) {
        if (target == null || target == root) return false;
        return move(root, target, delta);
    }

    private boolean move(DddTreeNode parent, DddTreeNode target, int delta) {
        int index = parent.children.indexOf(target);
        if (index >= 0) {
            int newIndex = index + delta;
            if (newIndex < 0 || newIndex >= parent.children.size()) return false;
            Collections.swap(parent.children, index, newIndex);
            return true;
        }
        for (DddTreeNode child : parent.children) {
            if (move(child, target, delta)) return true;
        }
        return false;
    }

    public static final class DddTreeNode {
        private final String id;
        private String name;
        private String pathSegment;
        private boolean selected;
        private final boolean custom;
        private final List<DddTreeNode> children;

        public DddTreeNode(String id, String name, String pathSegment, boolean selected, boolean custom, List<DddTreeNode> children) {
            this.id = Objects.requireNonNull(id, "id must not be null");
            this.name = Objects.requireNonNull(name, "name must not be null");
            this.pathSegment = Objects.requireNonNull(pathSegment, "pathSegment must not be null");
            this.selected = selected;
            this.custom = custom;
            this.children = new ArrayList<>(Objects.requireNonNull(children, "children must not be null"));
        }

        public static DddTreeNode system(String id, String name, String pathSegment) {
            return new DddTreeNode(id, name, pathSegment, true, false, List.of());
        }

        public static DddTreeNode custom(String name, String pathSegment) {
            return new DddTreeNode("custom." + UUID.randomUUID(), name, pathSegment, true, true, List.of());
        }

        public String id() { return id; }
        public String name() { return name; }
        public String pathSegment() { return pathSegment; }
        public boolean selected() { return selected; }
        public boolean custom() { return custom; }
        public List<DddTreeNode> children() { return Collections.unmodifiableList(children); }

        public void rename(String name) {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("Folder name must not be blank.");
            this.name = name.strip();
            this.pathSegment = sanitizePathSegment(name);
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
        }

        public void addChild(DddTreeNode child) {
            children.add(Objects.requireNonNull(child, "child must not be null"));
        }

        public boolean hasSelectedDescendantOrSelf() {
            if (selected) return true;
            return children.stream().anyMatch(DddTreeNode::hasSelectedDescendantOrSelf);
        }

        public DddTreeNode copy() {
            List<DddTreeNode> copiedChildren = children.stream().map(DddTreeNode::copy).toList();
            return new DddTreeNode(id, name, pathSegment, selected, custom, copiedChildren);
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
