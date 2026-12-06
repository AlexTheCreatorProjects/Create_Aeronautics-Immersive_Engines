package net.alexthecreator.create_aeronautics_immersive_engines.compat.sable;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by propeller block entities whose rotor is drawn by the client ({@code client/render/RotorVisual},
 * fallback {@code RotorRenderer}). Common code: only plain data, no client classes. The client maps
 * {@link #rotorKind()} to models and geometry ({@code client/render/RotorModels}).
 */
public interface PropellerRotorHost {
    /** Which rotor to draw ({@code "large"}, {@code "radius_16"}, …), or null for none. Client side. */
    @Nullable
    String rotorKind();

    /** Rotor axis, pointing to the air side (the block's FACING). */
    Direction rotorFacing();

    /** Displayed blade angle, degrees, interpolated. Client side. */
    float rotorAngle(float partialTick);
}
