package net.alexthecreator.immersive_engines.api.drivetrain;

import net.minecraft.core.Direction;

/**
 * A connectable face of a drivetrain block. Two blocks connect when each has a port on the shared face.
 *
 * @param side        the face
 * @param group       which rigid part of the block this face belongs to
 * @param speedFactor face speed / node speed (1 for straight-through parts; 0.5 for a gearbox's secondary faces)
 */
public record DrivetrainPort(Direction side, int group, double speedFactor) {
}
