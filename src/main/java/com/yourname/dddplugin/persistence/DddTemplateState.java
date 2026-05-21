package com.yourname.dddplugin.persistence;

import java.util.ArrayList;
import java.util.List;

/**
 * The persistent state bag held by {@link DddTemplateSettings}.
 *
 * <p>IntelliJ's {@code XmlSerializerUtil} serialises and deserialises this object automatically.
 * Rules it enforces:
 * <ul>
 *   <li>All fields to be persisted must be {@code public} and non-{@code final}.</li>
 *   <li>The class must have a public no-arg constructor.</li>
 *   <li>Collection fields must be initialised to a non-null default so the serialiser
 *       can call {@code add()} on them during deserialisation.</li>
 * </ul>
 *
 * <p>No IntelliJ SDK imports — this class compiles without the platform SDK on the classpath.
 */
public class DddTemplateState {

    /**
     * All user-saved DDD scaffold templates.
     *
     * <p>Each entry is a {@link DddTemplateDto} — a serialisation-friendly representation
     * that stores node selections as a {@code List<String>} rather than an {@code EnumSet},
     * keeping the XML human-readable and resilient to future enum additions.
     */
    public List<DddTemplateDto> templates = new ArrayList<>();

    /** No-arg constructor required by {@code XmlSerializerUtil}. */
    public DddTemplateState() {}

    @Override
    public String toString() {
        return "DddTemplateState{templates=" + templates + "}";
    }
}
