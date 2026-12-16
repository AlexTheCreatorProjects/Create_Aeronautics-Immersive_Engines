package net.alexthecreator.immersive_engines.api.engine;

import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of {@link EngineType}s (Prerelease11). The mod's own types are registered by
 * {@code IEEngineTypes.init()} from its constructor; addons register theirs from their own mod constructor. Lookups by
 * controller block resolve the block lazily (blocks are registered after construction).
 */
public final class EngineTypes {
    private static final Map<ResourceLocation, EngineType> BY_ID = new LinkedHashMap<>();

    private EngineTypes() {
    }

    /**
     * Registers a type and its structure. Call from a mod constructor (the controller block entity type, built when
     * registries fire, accepts the controllers registered until then).
     *
     * @throws IllegalArgumentException for a duplicate id
     */
    public static synchronized EngineType register(EngineType type) {
        if (BY_ID.containsKey(type.id())) {
            throw new IllegalArgumentException("Engine type registered twice: " + type.id());
        }
        BY_ID.put(type.id(), type);
        IEMultiblocks.register(type.structure(), type.portSlots());
        return type;
    }

    public static synchronized Collection<EngineType> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static synchronized Optional<EngineType> byId(ResourceLocation id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static synchronized Optional<EngineType> byController(Block block) {
        for (EngineType type : BY_ID.values()) {
            if (type.controller().get() == block) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /** The controller blocks of every registered type (for the controller block entity type). */
    public static synchronized Block[] controllerBlocks() {
        return BY_ID.values().stream().map(type -> type.controller().get()).toArray(Block[]::new);
    }
}
