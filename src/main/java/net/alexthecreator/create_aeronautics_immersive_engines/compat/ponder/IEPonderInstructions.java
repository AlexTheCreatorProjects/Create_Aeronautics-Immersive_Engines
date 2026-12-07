package net.alexthecreator.create_aeronautics_immersive_engines.compat.ponder;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.ConverterMath;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.HighSpeedConverterBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DisplayedSpeed;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * CLIENT ONLY. Ponder instructions for the high-speed drivetrain, the counterpart of Create's
 * {@code CreateSceneBuilder.WorldInstructions#setKineticSpeed}.
 *
 * <p>Ponder levels are client-side and run no drivetrain simulation, so these instructions set the <b>shown</b> speed
 * directly ({@link DisplayedSpeed}): no torque, inertia or load is involved — the "network" effectively has unlimited
 * torque and reaches the speed at once. Like Create, the speed is not propagated through the blocks: select every
 * block that should turn at this speed (the engine, propellers on this shaft, converters). Blocks without an animation
 * (shafts, gearboxes, clutches) are static models and ignore it.
 *
 * <pre>{@code
 * IEPonderInstructions.setDrivetrainSpeed(scene, util.select().fromTo(4, 1, 1, 4, 1, 8), 3000);
 * scene.idle(40);
 * IEPonderInstructions.setDrivetrainSpeed(scene, util.select().fromTo(4, 1, 1, 4, 1, 8), 0); // stop
 * }</pre>
 */
public final class IEPonderInstructions {
    /** Create's default {@code maxRotationSpeed}; the Ponder world has no server config to read. */
    private static final int PONDER_MAX_CREATE_RPM = 256;

    private IEPonderInstructions() {
    }

    /**
     * Shows every drivetrain block in {@code selection} turning at {@code rpm} (high-speed RPM of its input shaft).
     * Engines also switch to RUNNING (or STOPPED at 0 RPM) so state-dependent animations and particles follow;
     * use {@link #setEngineState} afterwards for another state (e.g. CRANKING). High-Speed Converters get the Create
     * speed their real reduction gives ({@link ConverterMath#createRpm}, at Create's default speed limit).
     */
    public static void setDrivetrainSpeed(SceneBuilder scene, Selection selection, double rpm) {
        double shown = Math.max(0, rpm);
        scene.addInstruction(ponderScene -> {
            PonderLevel level = ponderScene.getWorld();
            for (BlockPos pos : selection) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity instanceof EngineControllerBlockEntity engine) {
                    engine.setDisplayedState(shown > 0 ? EngineState.RUNNING : EngineState.STOPPED);
                }
                if (blockEntity instanceof DisplayedSpeed display) {
                    display.setDisplayedRpm(shown);
                } else if (blockEntity instanceof HighSpeedConverterBlockEntity converter) {
                    setConverterSpeed(converter, shown);
                }
            }
        });
    }

    /** Shows the engine controller at {@code controller} in {@code state} (speed unchanged). */
    public static void setEngineState(SceneBuilder scene, BlockPos controller, EngineState state) {
        scene.addInstruction(ponderScene -> {
            if (ponderScene.getWorld().getBlockEntity(controller) instanceof EngineControllerBlockEntity engine) {
                engine.setDisplayedState(state);
            }
        });
    }

    /** Create-side speed via the same NBT key Create's own {@code setKineticSpeed} writes. */
    private static void setConverterSpeed(HighSpeedConverterBlockEntity converter, double ieRpm) {
        BlockState state = converter.getBlockState();
        if (!state.hasProperty(DirectionalKineticBlock.FACING)) {
            return;
        }
        float createSpeed = KineticBlockEntity.convertToDirection(ConverterMath.createRpm(ieRpm, PONDER_MAX_CREATE_RPM),
                state.getValue(DirectionalKineticBlock.FACING));
        var registries = converter.getLevel().registryAccess();
        var tag = converter.saveWithFullMetadata(registries);
        tag.putFloat("Speed", createSpeed);
        converter.loadWithComponents(tag, registries);
    }
}
