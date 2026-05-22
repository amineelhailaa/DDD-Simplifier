package com.yourname.dddplugin.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TemplateRenderer {

    private TemplateRenderer() {}

    public static TemplateRenderResult render(DddTreeModel model, String contextName, boolean createJavaFiles) {
        if (model == null) throw new IllegalArgumentException("model must not be null");
        if (contextName == null || contextName.isBlank()) throw new IllegalArgumentException("contextName must not be blank");
        if (!model.hasSelectedDirectories()) throw new IllegalArgumentException("model must have at least one selected folder");

        String root = DddTreeModel.sanitizePathSegment(contextName);
        List<String> innerDirectories = model.selectedDirectoryPaths(contextName);
        List<String> directories = new java.util.ArrayList<>();
        directories.add(root);
        for (String path : innerDirectories) {
            directories.add(root + "/" + path);
        }

        Map<String, String> files = createJavaFiles ? renderFiles(root, innerDirectories, contextName) : Map.of();
        return new TemplateRenderResult(directories, files);
    }

    private static Map<String, String> renderFiles(String root, List<String> directories, String contextName) {
        String pascal = toPascalCase(contextName);
        String basePackage = DddTreeModel.sanitizePathSegment(contextName).replace('-', '_');
        Map<String, String> files = new LinkedHashMap<>();

        putIfDirectory(files, directories, root, "domain/aggregates/" + root + "/entities", pascal + "Entity.java",
                """
                package %s.domain.aggregates.%s.entities;

                public class %sEntity {
                }
                """.formatted(basePackage, root.replace('-', '_'), pascal));

        putIfDirectory(files, directories, root, "domain/aggregates/" + root + "/valueobjects", pascal + "Id.java",
                """
                package %s.domain.aggregates.%s.valueobjects;

                import java.util.Objects;
                import java.util.UUID;

                public record %sId(UUID value) {
                    public %sId {
                        Objects.requireNonNull(value, "value must not be null");
                    }

                    public static %sId generate() {
                        return new %sId(UUID.randomUUID());
                    }
                }
                """.formatted(basePackage, root.replace('-', '_'), pascal, pascal, pascal, pascal));

        putIfDirectory(files, directories, root, "domain/aggregates/" + root + "/events", pascal + "CreatedEvent.java",
                """
                package %s.domain.aggregates.%s.events;

                import %s.domain.aggregates.%s.valueobjects.%sId;
                import java.time.Instant;

                public record %sCreatedEvent(%sId aggregateId, Instant occurredOn) {
                    public %sCreatedEvent(%sId aggregateId) {
                        this(aggregateId, Instant.now());
                    }
                }
                """.formatted(basePackage, root.replace('-', '_'), basePackage, root.replace('-', '_'), pascal, pascal, pascal, pascal, pascal));

        putIfDirectory(files, directories, root, "domain/aggregates/" + root + "/services", pascal + "DomainService.java",
                """
                package %s.domain.aggregates.%s.services;

                public class %sDomainService {
                }
                """.formatted(basePackage, root.replace('-', '_'), pascal));

        putIfDirectory(files, directories, root, "domain/aggregates/" + root, pascal + "Aggregate.java",
                """
                package %s.domain.aggregates.%s;

                import %s.domain.aggregates.%s.valueobjects.%sId;

                public class %sAggregate {
                    private final %sId id;

                    public %sAggregate(%sId id) {
                        this.id = id;
                    }

                    public %sId id() {
                        return id;
                    }
                }
                """.formatted(basePackage, root.replace('-', '_'), basePackage, root.replace('-', '_'), pascal, pascal, pascal, pascal, pascal, pascal));

        putIfDirectory(files, directories, root, "domain/repositories", pascal + "Repository.java",
                """
                package %s.domain.repositories;

                import %s.domain.aggregates.%s.%sAggregate;
                import %s.domain.aggregates.%s.valueobjects.%sId;
                import java.util.Optional;

                public interface %sRepository {
                    void save(%sAggregate aggregate);
                    Optional<%sAggregate> findById(%sId id);
                    void delete(%sId id);
                }
                """.formatted(basePackage, basePackage, root.replace('-', '_'), pascal, basePackage, root.replace('-', '_'), pascal, pascal, pascal, pascal, pascal, pascal));

        putIfDirectory(files, directories, root, "application/usecases", "Create" + pascal + "UseCase.java",
                """
                package %s.application.usecases;

                public class Create%sUseCase {
                    public void execute() {
                    }
                }
                """.formatted(basePackage, pascal));

        putIfDirectory(files, directories, root, "application/services", pascal + "ApplicationService.java",
                """
                package %s.application.services;

                public class %sApplicationService {
                }
                """.formatted(basePackage, pascal));

        putIfDirectory(files, directories, root, "application/dtos", pascal + "Dto.java",
                """
                package %s.application.dtos;

                public record %sDto(String id) {
                }
                """.formatted(basePackage, pascal));

        putIfDirectory(files, directories, root, "application/ports", pascal + "EventPublisher.java",
                """
                package %s.application.ports;

                import %s.domain.aggregates.%s.events.%sCreatedEvent;

                public interface %sEventPublisher {
                    void publish(%sCreatedEvent event);
                }
                """.formatted(basePackage, basePackage, root.replace('-', '_'), pascal, pascal, pascal));

        putIfDirectory(files, directories, root, "infrastructure/persistence", "InMemory" + pascal + "Repository.java",
                """
                package %s.infrastructure.persistence;

                import %s.domain.aggregates.%s.%sAggregate;
                import %s.domain.aggregates.%s.valueobjects.%sId;
                import %s.domain.repositories.%sRepository;
                import java.util.HashMap;
                import java.util.Map;
                import java.util.Optional;

                public class InMemory%sRepository implements %sRepository {
                    private final Map<%sId, %sAggregate> store = new HashMap<>();

                    @Override
                    public void save(%sAggregate aggregate) {
                        store.put(aggregate.id(), aggregate);
                    }

                    @Override
                    public Optional<%sAggregate> findById(%sId id) {
                        return Optional.ofNullable(store.get(id));
                    }

                    @Override
                    public void delete(%sId id) {
                        store.remove(id);
                    }
                }
                """.formatted(basePackage, basePackage, root.replace('-', '_'), pascal, basePackage, root.replace('-', '_'), pascal, basePackage, pascal, pascal, pascal, pascal, pascal, pascal, pascal, pascal, pascal));

        putIfDirectory(files, directories, root, "api/controllers", pascal + "ApiController.java",
                """
                package %s.api.controllers;

                public class %sApiController {
                }
                """.formatted(basePackage, pascal));

        putIfDirectory(files, directories, root, "api/requests", "Create" + pascal + "Request.java",
                """
                package %s.api.requests;

                public record Create%sRequest() {
                }
                """.formatted(basePackage, pascal));

        putIfDirectory(files, directories, root, "api/responses", pascal + "Response.java",
                """
                package %s.api.responses;

                public record %sResponse(String id) {
                }
                """.formatted(basePackage, pascal));

        return files;
    }

    private static void putIfDirectory(Map<String, String> files, List<String> directories, String root, String directory, String fileName, String content) {
        if (directories.contains(directory)) {
            files.put(root + "/" + directory + "/" + fileName, content);
        }
    }

    static String toPascalCase(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String[] parts = raw.strip().split("[_\\-\\s]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                sb.append(Character.toUpperCase(part.charAt(0)));
                sb.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return sb.toString();
    }
}
