package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.ModMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockController;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureValidator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of an engine controller. Stage 2 scope: hosts the multiblock structure lifecycle only.
 * Engine simulation (Stage 3) will live alongside, and must be stopped in {@link #onUnformed()}.
 *
 * <p>Nothing is persisted here: "formed" is the controller's FORMED blockstate (saved with the chunk and synced by
 * vanilla), and structure availability is recomputed after every load.
 */
public class EngineControllerBlockEntity extends BlockEntity implements MultiblockController {
    private static final String MSG = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".multiblock.";
    public static final String MSG_FORMED = MSG + "formed";
    public static final String MSG_ALREADY_FORMED = MSG + "already_formed";
    public static final String MSG_STATUS_UNAVAILABLE = MSG + "status_unavailable";
    public static final String MSG_MISMATCH = MSG + "mismatch";
    public static final String MSG_UNLOADED = MSG + "unloaded";
    public static final String MSG_IN_USE = MSG + "in_use";
    public static final String MSG_BROKEN = MSG + "broken";
    public static final String MSG_WRONG_ORIENTATION = MSG + "wrong_orientation";
    /** Prefix for "north", "east", ... */
    public static final String MSG_DIRECTION = MSG + "direction.";
    /** Prefix for MultiblockMember.RelativeFacing names in lower case ("front", "back", "left", "right"). */
    public static final String MSG_RELATIVE = MSG + "relative.";

    /** Periodic integrity re-check while formed: a backstop for any change that bypassed {@code onRemove}. */
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final double BROKEN_MESSAGE_RANGE = 16.0;

    /** 0 = check on the first server tick after load/placement. */
    private int checkCooldown = 0;
    /** True when the structure is formed AND every member chunk is loaded. Not persisted. */
    private boolean structureAvailable = false;

    public EngineControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENGINE_CONTROLLER.get(), pos, state);
    }

    public MultiblockDefinition definition() {
        return ModMultiblocks.forController(getBlockState().getBlock())
                .orElseThrow(() -> new IllegalStateException("No multiblock definition for " + getBlockState().getBlock()));
    }

    public boolean isFormed() {
        return getBlockState().getValue(MultiblockFormation.FORMED);
    }

    /** Whether the formed structure is currently complete and fully loaded. Stage 3 should only run the engine when true. */
    public boolean isStructureAvailable() {
        return structureAvailable;
    }

    private Direction facing() {
        return getBlockState().getValue(HorizontalDirectionalBlock.FACING);
    }

    // ---------------------------------------------------------------- ticking / checks (server only)

    public void serverTick() {
        if (!isFormed()) {
            structureAvailable = false;
            return;
        }
        if (checkCooldown-- > 0) {
            return;
        }
        checkCooldown = CHECK_INTERVAL_TICKS;
        recheck();
    }

    @Override
    public void onMemberChanged(BlockPos memberPos) {
        if (level != null && !level.isClientSide && isFormed()) {
            recheck();
        }
    }

    private void recheck() {
        StructureValidator.Result result = MultiblockFormation.validate(level, worldPosition, facing(), definition());
        switch (result.outcome()) {
            case VALID -> structureAvailable = true;
            case UNKNOWN -> structureAvailable = false; // unloaded member: pause, never destroy
            case INVALID -> invalidate();
        }
    }

    private void invalidate() {
        onUnformed();
        MultiblockFormation.release(level, worldPosition, facing(), definition());
        Component message = Component.translatable(MSG_BROKEN);
        for (Player player : level.players()) {
            if (player.distanceToSqr(worldPosition.getCenter()) <= BROKEN_MESSAGE_RANGE * BROKEN_MESSAGE_RANGE) {
                player.displayClientMessage(message, true);
            }
        }
    }

    @Override
    public void onUnformed() {
        structureAvailable = false;
        checkCooldown = 0;
        // Stage 3: stop the engine and clear its runtime state here.
    }

    // ---------------------------------------------------------------- interaction (server only)

    public void onUse(Player player) {
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, definition());
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checkCooldown = 0;
                structureAvailable = true;
                yield Component.translatable(MSG_FORMED);
            }
            case MultiblockFormation.FormResult.AlreadyFormed already ->
                    Component.translatable(structureAvailable ? MSG_ALREADY_FORMED : MSG_STATUS_UNAVAILABLE);
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG_MISMATCH,
                    m.expected().block().get().getName(), m.pos().getX(), m.pos().getY(), m.pos().getZ(),
                    m.found().getBlock().getName());
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG_WRONG_ORIENTATION,
                    w.member().block().get().getName(), w.pos().getX(), w.pos().getY(), w.pos().getZ(),
                    directionName(w.actual()), directionName(w.required()),
                    Component.translatable(MSG_RELATIVE + w.member().requiredFacing().name().toLowerCase(java.util.Locale.ROOT)));
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG_UNLOADED,
                    u.pos().getX(), u.pos().getY(), u.pos().getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG_IN_USE,
                    u.pos().getX(), u.pos().getY(), u.pos().getZ(),
                    u.otherController().getX(), u.otherController().getY(), u.otherController().getZ());
        };
        player.displayClientMessage(message, false);
    }

    private static Component directionName(Direction direction) {
        return Component.translatable(MSG_DIRECTION + direction.getSerializedName());
    }
}
