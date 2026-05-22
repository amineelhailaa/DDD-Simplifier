package com.yourname.dddplugin.core;

import com.yourname.dddplugin.core.DddTreeModel.DddTreeNode;

import java.util.List;

public final class BuiltInTemplates {

    private BuiltInTemplates() {}

    public static DddTreeModel advancedDdd() {
        DddTreeNode root = root();

        root.addChild(node("domain", "Domain", "domain", List.of(
                node("domain.aggregate", "Aggregate", "aggregate"),
                node("domain.entity", "Entity", "entity"),
                node("domain.vo", "Value Objects", "vo"),
                node("domain.event", "Event", "event"),
                node("domain.exception", "Exception", "exception"),
                node("domain.factory", "Factory", "factory"),
                node("domain.policy", "Policy", "policy"),
                node("domain.repository", "Repository", "repository"),
                node("domain.service", "Service", "service"),
                node("domain.specification", "Specification", "specification")
        )));

        root.addChild(node("application", "Application", "application", List.of(
                node("application.command", "Command", "command"),
                node("application.query", "Query", "query"),
                node("application.dto", "DTO", "dto"),
                node("application.mapper", "Mapper", "mapper"),
                node("application.port", "Port", "port", List.of(
                        node("application.port.in", "In", "in"),
                        node("application.port.out", "Out", "out")
                )),
                node("application.saga", "Saga", "saga"),
                node("application.service", "Service", "service")
        )));

        root.addChild(node("infrastructure", "Infrastructure", "infrastructure", List.of(
                node("infrastructure.adapter", "Adapter", "adapter"),
                node("infrastructure.config", "Config", "config"),
                node("infrastructure.messaging", "Messaging", "messaging"),
                node("infrastructure.outbox", "Outbox", "outbox"),
                node("infrastructure.persistence", "Persistence", "persistence", List.of(
                        node("infrastructure.persistence.entity", "Entity", "entity"),
                        node("infrastructure.persistence.mapper", "Mapper", "mapper"),
                        node("infrastructure.persistence.repository", "Repository", "repository")
                )),
                node("infrastructure.scheduler", "Scheduler", "scheduler"),
                node("infrastructure.security", "Security", "security"),
                node("infrastructure.seeder", "Seeder", "seeder")
        )));

        root.addChild(node("presentation", "Presentation", "presentation", List.of(
                node("presentation.api", "API", "api", List.of(
                        node("presentation.api.v1", "V1", "v1")
                )),
                node("presentation.controller", "Controller", "controller"),
                node("presentation.dto", "DTO", "dto", List.of(
                        node("presentation.dto.request", "Request", "request"),
                        node("presentation.dto.response", "Response", "response")
                )),
                node("presentation.exception", "Exception", "exception"),
                node("presentation.filter", "Filter", "filter"),
                node("presentation.mapper", "Mapper", "mapper")
        )));

        return new DddTreeModel(root);
    }

    public static DddTreeModel basicDdd() {
        DddTreeNode root = root();

        root.addChild(node("domain", "Domain", "domain", List.of(
                node("domain.model", "Model", "model", List.of(
                        node("domain.model.course", "Course", "course"),
                        node("domain.model.session", "Session", "session")
                )),
                node("domain.repository", "Repository", "repository"),
                node("domain.event", "Event", "event"),
                node("domain.exception", "Exception", "exception"),
                node("domain.service", "Service", "service")
        )));

        root.addChild(node("application", "Application", "application", List.of(
                node("application.port", "Port", "port", List.of(
                        node("application.port.in", "In", "in"),
                        node("application.port.out", "Out", "out")
                )),
                node("application.usecase", "Use Case", "usecase", List.of(
                        node("application.usecase.command", "Command", "command"),
                        node("application.usecase.query", "Query", "query")
                )),
                node("application.dto", "DTO", "dto"),
                node("application.mapper", "Mapper", "mapper")
        )));

        root.addChild(node("infrastructure", "Infrastructure", "infrastructure", List.of(
                node("infrastructure.in", "In", "in", List.of(
                        node("infrastructure.in.web", "Web", "web", List.of(
                                node("infrastructure.in.web.dto", "DTO", "dto"),
                                node("infrastructure.in.web.exception", "Exception", "exception")
                        )),
                        node("infrastructure.in.messaging", "Messaging", "messaging")
                )),
                node("infrastructure.out", "Out", "out", List.of(
                        node("infrastructure.out.persistence", "Persistence", "persistence", List.of(
                                node("infrastructure.out.persistence.jpa", "JPA", "jpa"),
                                node("infrastructure.out.persistence.adapter", "Adapter", "adapter"),
                                node("infrastructure.out.persistence.mapper", "Mapper", "mapper")
                        )),
                        node("infrastructure.out.ai", "AI", "ai"),
                        node("infrastructure.out.messaging", "Messaging", "messaging")
                )),
                node("infrastructure.config", "Config", "config")
        )));

        root.addChild(node("shared", "Shared", "shared", List.of(
                node("shared.common", "Common", "common"),
                node("shared.utils", "Utils", "utils")
        )));

        return new DddTreeModel(root);
    }

    private static DddTreeNode root() {
        return DddTreeNode.system(DddTreeModel.ROOT_ID, "DDD Structure", "");
    }

    private static DddTreeNode node(String id, String name, String pathSegment) {
        return node(id, name, pathSegment, List.of());
    }

    private static DddTreeNode node(String id, String name, String pathSegment, List<DddTreeNode> children) {
        return new DddTreeNode(id, name, pathSegment, true, false, children);
    }
}
