package com.yourname.dddplugin.core;

import com.yourname.dddplugin.core.DddTreeModel.Layer;
import com.yourname.dddplugin.core.DddTreeModel.Node;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java file content renderer — no PSI, no VFS, no Swing.
 *
 * <p>Given a validated {@link DddTreeModel} and a Bounded Context name, produces a
 * {@code Map<String, String>} where:
 * <ul>
 *   <li><b>Key</b> — relative file path from the target directory root, e.g.
 *       {@code "domain/entities/OrderEntity.java"}</li>
 *   <li><b>Value</b> — complete Java source code for that file, generated with Java text blocks.</li>
 * </ul>
 *
 * <p>The {@link ScaffoldingService} (Phase 2) will hand each entry to the VFS/PSI layer.
 * Because this class is pure Java, its output is trivially assertable in unit tests.
 */
public final class TemplateRenderer {

    // Utility class — no instances.
    private TemplateRenderer() {}

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Renders scaffold files for every selected node in the model.
     *
     * @param model       the DDD tree model; must have at least one selected node.
     * @param contextName the Bounded Context name (e.g. "Order") — used as a class-name prefix.
     * @return ordered map of relative-path → Java source. Insertion order follows the canonical
     *         DDD layer order (Domain → Application → Infrastructure → Presentation).
     * @throws IllegalArgumentException if contextName is blank or model has no selected nodes.
     */
    public static Map<String, String> render(DddTreeModel model, String contextName) {
        if (model == null) throw new IllegalArgumentException("model must not be null");
        if (contextName == null || contextName.isBlank()) {
            throw new IllegalArgumentException("contextName must not be blank");
        }
        if (model.selectedNodes().isEmpty()) {
            throw new IllegalArgumentException("model must have at least one selected node");
        }

        String pascal = toPascalCase(contextName);
        Map<String, String> output = new LinkedHashMap<>();

        // Iterate in canonical layer order so the map is deterministic.
        for (Layer layer : Layer.values()) {
            Set<Node> selected = model.selectedNodesByLayer().get(layer);
            if (selected == null) continue;
            for (Node node : DddTreeModel.nodesForLayer(layer)) {
                if (!selected.contains(node)) continue;
                renderNode(node, pascal, contextName, output);
            }
        }

        return output;
    }

    // -------------------------------------------------------------------------
    // Per-node rendering
    // -------------------------------------------------------------------------

    private static void renderNode(Node node, String pascal, String raw, Map<String, String> out) {
        String layerDir = node.layer().name().toLowerCase();
        String nodeDir  = node.directoryName();

        switch (node) {
            // ---- DOMAIN --------------------------------------------------------
            case DOMAIN_ENTITIES -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Entity.java",
                    """
                    package %s.domain.entities;

                    /**
                     * Root entity for the %s Bounded Context.
                     *
                     * <p>Entities are defined by their identity, not their attributes.
                     * Add your domain fields, invariants, and behaviour here.
                     */
                    public class %sEntity {

                        // TODO: Add entity identity (e.g. %sId id;)
                        // TODO: Add domain fields
                        // TODO: Enforce invariants in the constructor / mutators

                    }
                    """.formatted(raw.toLowerCase(), raw, pascal, pascal));

            case DOMAIN_VALUE_OBJECTS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Id.java",
                    """
                    package %s.domain.valueobjects;

                    import java.util.Objects;
                    import java.util.UUID;

                    /**
                     * Strongly-typed identity value object for the %s Bounded Context.
                     *
                     * <p>Value objects are immutable and compared by their attributes, not by reference.
                     */
                    public record %sId(UUID value) {

                        public %sId {
                            Objects.requireNonNull(value, "value must not be null");
                        }

                        public static %sId generate() {
                            return new %sId(UUID.randomUUID());
                        }

                        public static %sId of(String raw) {
                            return new %sId(UUID.fromString(raw));
                        }
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal, pascal, pascal, pascal, pascal, pascal));

            case DOMAIN_AGGREGATES -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Aggregate.java",
                    """
                    package %s.domain.aggregates;

                    import %s.domain.valueobjects.%sId;
                    import java.util.ArrayList;
                    import java.util.Collections;
                    import java.util.List;

                    /**
                     * Aggregate root for the %s Bounded Context.
                     *
                     * <p>The aggregate root is the single entry point for all mutations.
                     * Domain events raised during operations are collected here and dispatched
                     * by the Application layer after persistence.
                     */
                    public class %sAggregate {

                        private final %sId id;
                        // TODO: Add aggregate state fields

                        public %sAggregate(%sId id) {
                            this.id = id;
                        }

                        public %sId id() {
                            return id;
                        }

                        // TODO: Add command methods (raise domain events, enforce invariants)
                    }
                    """.formatted(raw.toLowerCase(), raw.toLowerCase(), pascal,
                            raw, pascal, pascal, pascal, pascal, pascal));

            case DOMAIN_REPOSITORIES -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Repository.java",
                    """
                    package %s.domain.repositories;

                    import %s.domain.aggregates.%sAggregate;
                    import %s.domain.valueobjects.%sId;
                    import java.util.Optional;

                    /**
                     * Repository port (interface) for the %s aggregate.
                     *
                     * <p>Lives in the Domain layer — Infrastructure implements it. This inversion
                     * keeps the domain free of persistence technology choices.
                     */
                    public interface %sRepository {

                        void save(%sAggregate aggregate);

                        Optional<%sAggregate> findById(%sId id);

                        void delete(%sId id);
                    }
                    """.formatted(raw.toLowerCase(), raw.toLowerCase(), pascal,
                            raw.toLowerCase(), pascal, raw, pascal, pascal, pascal, pascal, pascal));

            case DOMAIN_EVENTS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "CreatedEvent.java",
                    """
                    package %s.domain.events;

                    import %s.domain.valueobjects.%sId;
                    import java.time.Instant;

                    /**
                     * Domain event raised when a new %s is created.
                     *
                     * <p>Records are ideal for domain events: they are immutable by default
                     * and their equals/hashCode are value-based.
                     */
                    public record %sCreatedEvent(%sId aggregateId, Instant occurredOn) {

                        public %sCreatedEvent(%sId aggregateId) {
                            this(aggregateId, Instant.now());
                        }
                    }
                    """.formatted(raw.toLowerCase(), raw.toLowerCase(), pascal,
                            raw, pascal, pascal, pascal, pascal));

            case DOMAIN_SERVICES -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "DomainService.java",
                    """
                    package %s.domain.services;

                    /**
                     * Domain service for operations in the %s Bounded Context that do not
                     * naturally belong to a single aggregate.
                     *
                     * <p>Domain services are stateless and contain pure domain logic only —
                     * no infrastructure, no application concerns.
                     */
                    public class %sDomainService {

                        // TODO: Inject any domain-layer dependencies (other repositories, etc.)

                        // TODO: Add domain operations
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal));

            // ---- APPLICATION ---------------------------------------------------
            case APPLICATION_USE_CASES -> out.put(
                    layerDir + "/" + nodeDir + "/Create" + pascal + "UseCase.java",
                    """
                    package %s.application.usecases;

                    /**
                     * Use case: Create a new %s.
                     *
                     * <p>Each use case class owns a single business operation. It orchestrates
                     * domain objects and calls exactly one repository write, then dispatches events.
                     */
                    public class Create%sUseCase {

                        // TODO: Inject %sRepository and any domain services

                        /**
                         * @param command the validated input command object
                         */
                        public void execute(Create%sCommand command) {
                            // TODO: Implement use case steps:
                            // 1. Load / construct aggregate
                            // 2. Call aggregate command method
                            // 3. Persist via repository
                            // 4. Dispatch domain events
                        }
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal, pascal, pascal));

            case APPLICATION_SERVICES -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "ApplicationService.java",
                    """
                    package %s.application.services;

                    /**
                     * Application service coordinating %s use cases.
                     *
                     * <p>Application services are the public façade for the domain — they receive
                     * DTOs from the Presentation layer, delegate to use-case objects, and return
                     * read-model DTOs.  They must NOT contain domain logic.
                     */
                    public class %sApplicationService {

                        // TODO: Inject use-case objects

                        // TODO: Expose methods that map to user-facing operations
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal));

            case APPLICATION_DTOS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Dto.java",
                    """
                    package %s.application.dtos;

                    /**
                     * Read-model DTO for the %s Bounded Context.
                     *
                     * <p>DTOs cross the Application → Presentation boundary. They carry no
                     * behaviour — only data. Use records to keep them immutable.
                     */
                    public record %sDto(
                            String id
                            // TODO: Add fields that the Presentation layer needs
                    ) {}
                    """.formatted(raw.toLowerCase(), raw, pascal));

            case APPLICATION_PORTS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "EventPublisher.java",
                    """
                    package %s.application.ports;

                    import %s.domain.events.%sCreatedEvent;

                    /**
                     * Outbound port (interface) for publishing %s domain events.
                     *
                     * <p>Ports keep the Application layer decoupled from messaging infrastructure.
                     * An adapter in the Infrastructure layer implements this interface.
                     */
                    public interface %sEventPublisher {

                        void publish(%sCreatedEvent event);

                        // TODO: Add publish overloads for each domain event type
                    }
                    """.formatted(raw.toLowerCase(), raw.toLowerCase(), pascal, raw, pascal, pascal));

            // ---- INFRASTRUCTURE ------------------------------------------------
            case INFRASTRUCTURE_PERSISTENCE -> out.put(
                    layerDir + "/" + nodeDir + "/InMemory" + pascal + "Repository.java",
                    """
                    package %s.infrastructure.persistence;

                    import %s.domain.aggregates.%sAggregate;
                    import %s.domain.repositories.%sRepository;
                    import %s.domain.valueobjects.%sId;
                    import java.util.HashMap;
                    import java.util.Map;
                    import java.util.Optional;

                    /**
                     * In-memory implementation of {@link %sRepository}.
                     *
                     * <p>Useful for tests and early development. Replace with a JPA / JDBC
                     * adapter when connecting to a real database.
                     */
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
                    """.formatted(raw.toLowerCase(),
                            raw.toLowerCase(), pascal,
                            raw.toLowerCase(), pascal,
                            raw.toLowerCase(), pascal,
                            pascal, pascal, pascal,
                            pascal, pascal,
                            pascal, pascal, pascal, pascal));

            case INFRASTRUCTURE_MESSAGING -> out.put(
                    layerDir + "/" + nodeDir + "/Logging" + pascal + "EventPublisher.java",
                    """
                    package %s.infrastructure.messaging;

                    import %s.application.ports.%sEventPublisher;
                    import %s.domain.events.%sCreatedEvent;

                    /**
                     * Stub messaging adapter that logs events to stdout.
                     *
                     * <p>Replace with a real message broker adapter (Kafka, RabbitMQ, etc.)
                     * when the system is ready for event-driven integration.
                     */
                    public class Logging%sEventPublisher implements %sEventPublisher {

                        @Override
                        public void publish(%sCreatedEvent event) {
                            System.out.printf("[%s] %sCreatedEvent: aggregateId=%%s occurredOn=%%s%n",
                                    event.aggregateId(), event.occurredOn());
                        }
                    }
                    """.formatted(raw.toLowerCase(),
                            raw.toLowerCase(), pascal,
                            raw.toLowerCase(), pascal,
                            pascal, pascal, pascal,
                            raw.toUpperCase(), pascal));

            case INFRASTRUCTURE_CONFIG -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "ModuleConfig.java",
                    """
                    package %s.infrastructure.config;

                    /**
                     * Wiring configuration for the %s Bounded Context.
                     *
                     * <p>If you are using a DI container (Spring, Guice, etc.), replace this
                     * class with the appropriate configuration annotation / module class.
                     * For manual wiring, expose factory methods here.
                     */
                    public class %sModuleConfig {

                        // TODO: Wire repositories, use cases, services, and event publishers
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal));

            case INFRASTRUCTURE_ADAPTERS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "ExternalAdapter.java",
                    """
                    package %s.infrastructure.adapters;

                    /**
                     * Adapter for integrating the %s Bounded Context with an external system.
                     *
                     * <p>Anti-Corruption Layer (ACL) logic — mapping external models to domain
                     * concepts — belongs here. Keep the domain model free of external schema
                     * leakage.
                     */
                    public class %sExternalAdapter {

                        // TODO: Inject HTTP client / gRPC stub / legacy client

                        // TODO: Implement inbound / outbound translation methods
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal));

            // ---- PRESENTATION --------------------------------------------------
            case PRESENTATION_CONTROLLERS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Controller.java",
                    """
                    package %s.presentation.controllers;

                    import %s.application.services.%sApplicationService;

                    /**
                     * Entry-point controller for the %s Bounded Context.
                     *
                     * <p>Controllers are thin: validate input, delegate to the Application
                     * layer, and map the result to a response format. No domain logic here.
                     */
                    public class %sController {

                        private final %sApplicationService applicationService;

                        public %sController(%sApplicationService applicationService) {
                            this.applicationService = applicationService;
                        }

                        // TODO: Add request-handler methods
                    }
                    """.formatted(raw.toLowerCase(),
                            raw.toLowerCase(), pascal, raw,
                            pascal, pascal, pascal, pascal));

            case PRESENTATION_VIEWS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "View.java",
                    """
                    package %s.presentation.views;

                    /**
                     * View model / screen definition for the %s Bounded Context.
                     *
                     * <p>Replace with your UI framework's view class (JavaFX FXML controller,
                     * Vaadin component, Thymeleaf template holder, etc.).
                     */
                    public class %sView {

                        // TODO: Add view fields and rendering logic
                    }
                    """.formatted(raw.toLowerCase(), raw, pascal));

            case PRESENTATION_PRESENTERS -> out.put(
                    layerDir + "/" + nodeDir + "/" + pascal + "Presenter.java",
                    """
                    package %s.presentation.presenters;

                    import %s.application.dtos.%sDto;

                    /**
                     * Presenter for the %s Bounded Context — maps Application DTOs to view models.
                     *
                     * <p>Keeps view-specific formatting (date patterns, currency symbols, i18n)
                     * out of both the Application layer and the View.
                     */
                    public class %sPresenter {

                        /**
                         * Transforms a %sDto into a string suitable for display.
                         * Replace the return type with your view-model record.
                         */
                        public String present(%sDto dto) {
                            // TODO: Map dto fields to a view-model object
                            return dto.toString();
                        }
                    }
                    """.formatted(raw.toLowerCase(),
                            raw.toLowerCase(), pascal, raw,
                            pascal, pascal, pascal));
        }
    }

    // -------------------------------------------------------------------------
    // String utilities
    // -------------------------------------------------------------------------

    /**
     * Converts a raw context name (e.g. "order-management") to PascalCase ("OrderManagement").
     * Handles hyphens and underscores as word separators.
     */
    static String toPascalCase(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String[] parts = raw.strip().split("[_\\-\\s]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                sb.append(Character.toUpperCase(part.charAt(0)));
                sb.append(part.substring(1).toLowerCase());
            }
        }
        return sb.toString();
    }
}
