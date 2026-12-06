package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * Value of the {@code formed} blockstate property: either not formed, or formed as part of a multiblock whose
 * controller faces the given direction. Carrying the engine facing lets each block pick its rotated piece of the
 * formed model straight from its blockstate, so the formed engine is part of normal chunk rendering
 * (smooth lighting, ambient occlusion, block-breaking cracks) with no block entity renderer.
 */
public enum FormedState implements StringRepresentable {
    NONE("none", null),
    NORTH("north", Direction.NORTH),
    EAST("east", Direction.EAST),
    SOUTH("south", Direction.SOUTH),
    WEST("west", Direction.WEST),
    /** Only for definitions with {@link MultiblockDefinition#allowsVertical()} (gigantic propeller). */
    UP("up", Direction.UP),
    DOWN("down", Direction.DOWN);

    private final String name;
    @Nullable
    private final Direction facing;

    FormedState(String name, @Nullable Direction facing) {
        this.name = name;
        this.facing = facing;
    }

    public boolean isFormed() {
        return this != NONE;
    }

    /** Controller facing of the structure this block is formed into, or null when not formed. */
    @Nullable
    public Direction facing() {
        return facing;
    }

    public static FormedState of(Direction controllerFacing) {
        return switch (controllerFacing) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
