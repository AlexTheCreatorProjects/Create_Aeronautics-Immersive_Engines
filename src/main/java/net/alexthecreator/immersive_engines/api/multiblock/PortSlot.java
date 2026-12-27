package net.alexthecreator.immersive_engines.api.multiblock;

import net.minecraft.core.Vec3i;

/**
 * A position in an engine structure where an Engine Port may replace the structure's block.
 *
 * @param offset  controller-local offset {@code (right, up, back)} of the slot
 * @param outward the port's connection face (away from the engine), relative to the engine
 */
public record PortSlot(Vec3i offset, RelativeFacing outward) {
}
